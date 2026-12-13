package com.menusafe.menusafe.agent;

import java.io.IOException;
import java.net.http.HttpClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import static com.menusafe.menusafe.agent.OllamaClient.limit;

public final class TestAnalysisAgent {
    private static final Pattern STATUS_CLAIM = Pattern.compile(
            "(?iU)\\b(başarılı\\w*|geçti\\w*|passed|success\\w*|başarıyla)\\b|%\\s*\\d|\\d\\s*%");

    private TestAnalysisAgent() {}

    public static void main(String[] args) throws IOException {
        var config = OllamaClient.Config.load();
        try (var http = HttpClient.newBuilder().connectTimeout(config.connectTimeout()).build()) {
            run(Path.of("target"), config, new OllamaClient(config, http));
        }
    }

    static void run(Path target, OllamaClient.Config config, OllamaClient client) throws IOException {
        long start = System.nanoTime();
        var results = new ReportReader(target).read();
        StringBuilder report = new StringBuilder("# MenuSafe test analizi\n\n");
        report.append("Analiz tarihi: ").append(OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME))
                .append("  \nYapılandırılan Ollama modeli: `").append(config.model()).append("`\n\n");
        summarize(report, results);
        Path output = Files.createDirectories(target.resolve("ai-reports")).resolve("analysis.md");
        IOException problem = null;
        try {
            if (results.tests().isEmpty() && results.coverage().isEmpty()) {
                throw new IOException("Okunabilir rapor yok. Önce ./mvnw clean verify çalıştırın.");
            }
            Map<String, String> sections = client.analyze(results);
            report.append("\n## Model önerileri — doğrulanmamış\n\n")
                    .append("Aşağıdaki yorumlar olasılıktır. Kod çalıştırılmadı. Yalnız üstteki XML özeti geçerlidir.\n\n");
            if (results.failures().size() > 8 || results.tests().size() > 150) {
                report.append("Modele ilk 8 hata ve ilk 150 test adıyla sınırlı veri gönderildi.\n\n");
            }
            OllamaClient.SECTIONS.forEach((key, title) -> {
                report.append("### ").append(title).append("\n\n");
                if (key.equals("kod")) {
                    report.append("Varsayımsal örnek veriler: Humus (susam), Su (bilinen boş küme), Karışım (bilinmiyor).\n\n");
                }
                if ("kapsam".equals(key) && results.lowLines().isEmpty()) {
                    report.append("Raporlanan düşük kapsamlı sınıf yok.\n\n");
                } else if (results.failures().isEmpty() && ("analiz".equals(key) || "neden".equals(key) || "cozum".equals(key))) {
                    report.append("Okunan kayıtlarda hata yok.\n\n");
                } else if (STATUS_CLAIM.matcher(sections.get(key)).find()) {
                    report.append("Modelin sonuç veya oran beyanı yayımlanmadı. XML özetini esas alın.\n\n");
                } else {
                    block(report, sections.get(key));
                }
            });
        } catch (IOException exception) {
            problem = exception;
            report.append("\n## Yapay zekâ analizi üretilemedi\n\n").append(exception.getMessage()).append("\n");
        }
        report.append("\nAnaliz süresi: ").append(Duration.ofNanos(System.nanoTime() - start).toMillis()).append(" ms\n");
        Files.writeString(output, report);
        System.out.println("Rapor: " + output.toAbsolutePath());
        results.warnings().forEach(System.err::println);
        if (problem != null) throw problem;
    }

    private static void summarize(StringBuilder report, ReportReader.Results results) {
        report.append("## Test sonuçlarının özeti — XML verileri\n\n");
        if (!results.failures().isEmpty()) report.append("**BAŞARISIZ TEST VEYA HATA VAR.**\n\n");
        if (!results.warnings().isEmpty()) {
            report.append("**Eksik veya güncelliği şüpheli veri. Toplamlar yalnız okunabilen kayıtları içerir.**\n\n");
            results.warnings().forEach(warning -> block(report, warning));
        }
        report.append("| Grup | Toplam | Başarılı | Başarısız | Hata | Atlanan |\n|---|---:|---:|---:|---:|---:|\n");
        results.groups().forEach((group, counts) -> row(report, switch (group) {
            case UNIT -> "Birim (Unit)";
            case CONTEXT -> "Spring Context";
            case INTEGRATION -> "Entegrasyon (Integration)";
            case SELENIUM -> "Selenium E2E";
        }, counts));
        row(report, "Toplam", results.total());
        report.append("\n## Code Coverage — JaCoCo\n\n");
        if (results.coverage().isEmpty()) report.append("Kapsam verisi alınamadı.\n");
        results.coverage().forEach((type, counter) -> metric(report, type, counter));
        if (!results.lowLines().isEmpty()) {
            report.append("\n### Satır kapsamı %80 altında kalan sınıflar\n\n");
            results.lowLines().forEach((type, counter) -> metric(report, type, counter));
        }
        report.append("\n## Başarısız testler ve hata izleri\n\n");
        if (results.failures().isEmpty()) report.append("Okunan XML dosyalarında hata kaydı bulunmadı.\n");
        for (var failure : results.failures()) {
            block(report, failure.test() + "\n" + limit(failure.message(), 1500) + "\n" + limit(failure.trace(), 5000));
        }
    }

    private static void row(StringBuilder report, String group, ReportReader.Counts counts) {
        report.append("| %s | %d | %d | %d | %d | %d |\n".formatted(group, counts.total(), counts.passed(),
                counts.failed(), counts.errors(), counts.skipped()));
    }

    private static void metric(StringBuilder report, String name, ReportReader.Counter counter) {
        long total = counter.covered() + counter.missed();
        String ratio = total == 0 ? "uygulanamaz" : String.format(Locale.forLanguageTag("tr"), "%%%1.2f", counter.percent());
        report.append("- ").append(name.replaceAll("[^a-zA-Z0-9_.$]", "?")).append(": ")
                .append(counter.covered()).append("/").append(total).append(" (").append(ratio).append(")\n");
    }

    private static void block(StringBuilder report, String text) {
        String safe = text.replace("`", "'").replaceAll("[\\p{Cf}\\p{Cc}&&[^\\n\\t]]", "");
        report.append("```\n").append(safe).append("\n```\n\n");
    }
}
