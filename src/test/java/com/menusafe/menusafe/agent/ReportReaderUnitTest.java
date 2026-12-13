package com.menusafe.menusafe.agent;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class ReportReaderUnitTest {
    @TempDir
    Path target;

    private Path suite(String folder, String name, String cases, int total, int failures, int errors, int skipped)
            throws IOException {
        Path path = Files.createDirectories(target.resolve(folder)).resolve("TEST-" + name + ".xml");
        return Files.writeString(path, """
                <testsuite name="%s" tests="%d" failures="%d" errors="%d" skipped="%d">
                %s
                </testsuite>
                """.formatted(name, total, failures, errors, skipped, cases));
    }

    @Test
    void separatesGroupsAndIncludesFailuresErrorsAndSkippedOnlyOnce() throws IOException {
        suite("surefire-reports", "MenuUnitTest", """
                <testcase name="valid"/>
                <testcase classname="Menu" name="invalid"><failure message="wrong">at Menu.invalid</failure></testcase>
                <testcase name="broken"><error message="timeout"/></testcase>
                <testcase name="disabled"><skipped/></testcase>
                """, 4, 1, 1, 1);
        suite("surefire-reports", "MenusafeApplicationTests", "<testcase/>", 1, 0, 0, 0);
        suite("failsafe-reports", "MealApiIT", "<testcase/>", 1, 0, 0, 0);
        suite("failsafe-reports", "MenuSafeE2EIT", "<testcase/>", 1, 0, 0, 0);

        var results = new ReportReader(target).read();

        assertThat(results.groups()).hasSize(4);
        assertThat(results.total()).isEqualTo(new ReportReader.Counts(4, 1, 1, 1));
        assertThat(results.total().total()).isEqualTo(7);
        assertThat(results.failures()).hasSize(2);
        assertThat(results.failures().getFirst().trace()).isEqualTo("at Menu.invalid");
        assertThat(results.failures().getFirst().message()).contains("wrong");
    }

    @Test
    void usesOnlyRootCountersAndIdentifiesLowCoverageClasses() throws IOException {
        Path dir = Files.createDirectories(target.resolve("site/jacoco"));
        Files.writeString(dir.resolve("jacoco.xml"), """
                <!DOCTYPE report PUBLIC "-//JACOCO//DTD Report 1.1//EN" "report.dtd">
                <report><package><class name="pkg/Example">
                  <method><counter type="LINE" covered="1" missed="0"/></method>
                  <counter type="LINE" covered="2" missed="8"/>
                </class></package>
                <counter type="LINE" covered="75" missed="25"/>
                <counter type="BRANCH" covered="18" missed="2"/></report>
                """);

        var results = new ReportReader(target).read();

        assertThat(results.coverage().get("LINE").percent()).isEqualTo(75);
        assertThat(results.coverage().get("BRANCH").percent()).isEqualTo(90);
        assertThat(results.lowLines().get("pkg.Example").percent()).isEqualTo(20);
    }

    @Test
    void rejectsExternalEntitiesAndInconsistentTotalsWithoutInventingPasses() throws IOException {
        Path report = suite("surefire-reports", "Unsafe", "", 1, 0, 0, 0);
        Files.writeString(report, """
                <!DOCTYPE testsuite [<!ENTITY attack SYSTEM "file:///not-readable">]>
                <testsuite name="Unsafe" tests="1" failures="0" errors="0" skipped="0">
                <testcase>&attack;</testcase></testsuite>
                """);
        suite("surefire-reports", "Mismatch", "<testcase/>", 2, 1, 0, 0);

        var results = new ReportReader(target).read();

        assertThat(results.total().total()).isZero();
        assertThat(results.warnings()).anyMatch(text -> text.contains("Unsafe.xml"))
                .anyMatch(text -> text.contains("Mismatch.xml"));
    }

    @Test
    void flagsOldReportsAndMissingSources() throws IOException {
        Path file = suite("surefire-reports", "Old", "<testcase/>", 1, 0, 0, 0);
        Files.setLastModifiedTime(file, FileTime.from(Instant.EPOCH));

        var results = new ReportReader(target).read();

        assertThat(results.warnings()).anyMatch(text -> text.contains("eski olabilir"))
                .anyMatch(text -> text.contains("failsafe-reports"))
                .anyMatch(text -> text.contains("jacoco.xml"));
    }
}
