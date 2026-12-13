package com.menusafe.menusafe.agent;

import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

final class ReportReader {
    enum Group { UNIT, CONTEXT, INTEGRATION, SELENIUM }

    record Counts(int passed, int failed, int errors, int skipped) {
        int total() {
            return passed + failed + errors + skipped;
        }

        Counts plus(Counts other) {
            return new Counts(passed + other.passed, failed + other.failed,
                    errors + other.errors, skipped + other.skipped);
        }
    }

    record Counter(long covered, long missed) {
        double percent() {
            return 100.0 * covered / (covered + missed);
        }
    }

    record Failure(String test, String message, String trace) {}

    record Results(Map<Group, Counts> groups, List<String> tests, List<Failure> failures,
                   Map<String, Counter> coverage, Map<String, Counter> lowLines, List<String> warnings) {
        Counts total() {
            return groups.values().stream().reduce(new Counts(0, 0, 0, 0), Counts::plus);
        }
    }

    private final Path target;

    ReportReader(Path target) {
        this.target = target;
    }

    Results read() {
        Results result = new Results(new EnumMap<>(Group.class), new ArrayList<>(), new ArrayList<>(),
                new LinkedHashMap<>(), new LinkedHashMap<>(), new ArrayList<>());
        List<Path> files = new ArrayList<>();
        for (String folder : List.of("surefire-reports", "failsafe-reports")) {
            try (Stream<Path> paths = Files.list(target.resolve(folder))) {
                paths.filter(path -> path.getFileName().toString().matches("TEST-.*\\.xml"))
                        .sorted().forEach(files::add);
            } catch (IOException exception) {
                result.warnings.add(folder + " eksik veya okunamıyor.");
            }
        }
        Path jacoco = target.resolve("site/jacoco/jacoco.xml");
        checkTestSources(files, result);
        files.add(jacoco);
        Instant newest = files.stream().map(path -> path.toFile().lastModified())
                .max(Long::compare).map(Instant::ofEpochMilli).orElse(Instant.EPOCH);
        for (Path file : files) {
            String name = target.relativize(file).toString();
            if (!Files.isRegularFile(file) || Files.isSymbolicLink(file)) {
                result.warnings.add(name + " eksik veya normal dosya değil.");
                continue;
            }
            try {
                Instant modified = Files.getLastModifiedTime(file).toInstant();
                if (modified.isBefore(Instant.now().minus(Duration.ofHours(24)))
                        || modified.isBefore(newest.minus(Duration.ofMinutes(10)))) {
                    result.warnings.add(name + " eski olabilir (" + modified + ").");
                }
                Element root = parse(file, file.equals(jacoco));
                if (file.equals(jacoco)) {
                    readCoverage(root, result);
                } else {
                    readSuite(root, file.getParent().endsWith("failsafe-reports"), result);
                }
            } catch (IOException | SAXException | ParserConfigurationException | IllegalArgumentException exception) {
                result.warnings.add(name + " okunamadı veya geçersiz XML/sayaç içeriyor.");
            }
        }
        for (Group group : Group.values()) {
            if (!result.groups.containsKey(group)) result.warnings.add(group + " test raporu eksik.");
        }
        return result;
    }

    private void checkTestSources(List<Path> reports, Results result) {
        Path sources = target.toAbsolutePath().resolveSibling("src/test/java");
        if (!Files.isDirectory(sources)) return;
        try (Stream<Path> paths = Files.walk(sources)) {
            paths.filter(path -> path.getFileName().toString().matches(".+(Test|Tests|IT)\\.java"))
                    .forEach(source -> {
                        String suite = sources.relativize(source).toString().replace(java.io.File.separatorChar, '.')
                                .replaceFirst("\\.java$", "");
                        var report = reports.stream().filter(path -> path.getFileName().toString()
                                .equals("TEST-" + suite + ".xml")).findFirst();
                        if (report.isEmpty()) {
                            result.warnings.add(suite + " için XML raporu eksik.");
                        } else if (source.toFile().lastModified() > report.get().toFile().lastModified()) {
                            result.warnings.add(suite + " raporu test kaynağından eski.");
                        }
                    });
        } catch (IOException exception) {
            result.warnings.add("Test kaynaklarıyla güncellik karşılaştırması yapılamadı.");
        }
    }

    private Element parse(Path file, boolean jacoco) throws IOException, SAXException, ParserConfigurationException {
        if (Files.size(file) > 16 * 1024 * 1024) throw new IOException("XML boyut sınırı aşıldı.");
        String xml = Files.readString(file);
        if (jacoco) {
            xml = xml.replace("<!DOCTYPE report PUBLIC \"-//JACOCO//DTD Report 1.1//EN\" \"report.dtd\">", "");
        }
        var factory = DocumentBuilderFactory.newDefaultInstance();
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        var builder = factory.newDocumentBuilder();
        builder.setErrorHandler(new DefaultHandler());
        return builder.parse(new InputSource(new StringReader(xml))).getDocumentElement();
    }

    private void readSuite(Element suite, boolean failsafe, Results result) {
        String name = suite.getAttribute("name");
        if (!suite.getTagName().equals("testsuite") || name.isBlank()) throw new IllegalArgumentException();
        Group group = failsafe
                ? (name.contains(".e2e.") || name.contains("E2E") ? Group.SELENIUM : Group.INTEGRATION)
                : (name.endsWith("ApplicationTests") ? Group.CONTEXT : Group.UNIT);
        List<String> tests = new ArrayList<>();
        List<Failure> failures = new ArrayList<>();
        int failed = 0;
        int errors = 0;
        int skipped = 0;
        for (Element test : children(suite, "testcase")) {
            String id = test.getAttribute("classname") + "#" + test.getAttribute("name");
            tests.add(id);
            Element issue = children(test, "failure").stream().findFirst().orElse(null);
            List<Element> executionErrors = children(test, "error");
            if (issue != null) {
                failed++;
            } else if (!executionErrors.isEmpty()) {
                issue = executionErrors.getFirst();
                errors++;
            } else if (!children(test, "skipped").isEmpty()) {
                skipped++;
            }
            if (issue != null) {
                failures.add(new Failure(id, issue.getAttribute("type") + ": " + issue.getAttribute("message"),
                        issue.getTextContent().strip()));
            }
        }
        if (tests.isEmpty() || tests.size() != number(suite, "tests") || failed != number(suite, "failures")
                || errors != number(suite, "errors") || skipped != number(suite, "skipped")) {
            throw new IllegalArgumentException();
        }
        result.tests.addAll(tests);
        result.failures.addAll(failures);
        result.groups.merge(group, new Counts(tests.size() - failed - errors - skipped, failed, errors, skipped),
                Counts::plus);
    }

    private void readCoverage(Element root, Results result) {
        if (!root.getTagName().equals("report")) throw new IllegalArgumentException();
        Map<String, Counter> totals = counters(root);
        if (!totals.containsKey("LINE")) throw new IllegalArgumentException();
        Map<String, Counter> low = new LinkedHashMap<>();
        for (Element pkg : children(root, "package")) {
            for (Element type : children(pkg, "class")) {
                Counter lines = counters(type).get("LINE");
                if (lines != null && lines.percent() < 80) {
                    low.put(type.getAttribute("name").replace('/', '.'), lines);
                }
            }
        }
        result.coverage.putAll(totals);
        result.lowLines.putAll(low);
    }

    private Map<String, Counter> counters(Element element) {
        Map<String, Counter> values = new LinkedHashMap<>();
        for (Element counter : children(element, "counter")) {
            String type = counter.getAttribute("type");
            Counter value = new Counter(number(counter, "covered"), number(counter, "missed"));
            if (!type.matches("[A-Z]+") || values.put(type, value) != null) throw new IllegalArgumentException();
        }
        return values;
    }

    private int number(Element element, String attribute) {
        int value = Integer.parseInt(element.getAttribute(attribute));
        if (value < 0) throw new IllegalArgumentException();
        return value;
    }

    private List<Element> children(Element parent, String tag) {
        List<Element> matches = new ArrayList<>();
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element child && child.getTagName().equals(tag)) matches.add(child);
        }
        return matches;
    }
}
