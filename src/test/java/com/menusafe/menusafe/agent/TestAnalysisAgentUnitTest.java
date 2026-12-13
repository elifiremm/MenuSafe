package com.menusafe.menusafe.agent;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentMatchers;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class TestAnalysisAgentUnitTest {
    @TempDir
    Path target;

    private final HttpClient http = mock(HttpClient.class);
    private final OllamaClient.Config config = new OllamaClient.Config(URI.create("http://localhost:11434/api/chat"),
            "qwen2.5-coder:3b", Duration.ofSeconds(1), Duration.ofSeconds(2));
    private final OllamaClient client = new OllamaClient(config, http);

    private void failureReport() throws IOException {
        Path folder = Files.createDirectories(target.resolve("surefire-reports"));
        Files.writeString(folder.resolve("TEST-MealUnitTest.xml"), """
                <testsuite name="MealUnitTest" tests="1" failures="1" skipped="0" errors="0">
                  <testcase name="unknown" classname="MealUnitTest">
                    <failure message="Unknown">at Meal.unknown()</failure>
                  </testcase>
                </testsuite>
                """);
    }

    private String report() throws IOException {
        return Files.readString(target.resolve("ai-reports/analysis.md"));
    }

    private HttpResponse<String> exchange() throws IOException, InterruptedException {
        return http.send(any(HttpRequest.class), ArgumentMatchers.<HttpResponse.BodyHandler<String>>any());
    }

    @Test
    void missingReportsDoNotTriggerInference() throws IOException {
        assertThatThrownBy(() -> TestAnalysisAgent.run(target, config, client)).hasMessageContaining("Okunabilir rapor yok");

        verifyNoInteractions(http);
        assertThat(report()).contains("eksik", "analizi üretilemedi");
    }

    @Test
    void unavailableOllamaPreservesXmlFailureWithoutFakeAnalysis() throws Exception {
        failureReport();
        when(exchange()).thenThrow(new ConnectException());

        assertThatThrownBy(() -> TestAnalysisAgent.run(target, config, client)).hasMessageContaining("ollama serve");

        assertThat(report()).contains("BAŞARISIZ", "MealUnitTest#unknown", "analizi üretilemedi")
                .doesNotContain("## Model önerileri");
    }

    @Test
    void timeoutProvidesConfigurationHint() throws Exception {
        when(exchange()).thenThrow(new HttpTimeoutException("timeout"));

        assertThatThrownBy(() -> client.analyze(new ReportReader(target).read()))
                .isInstanceOf(IOException.class).hasMessageContaining("OLLAMA_TIMEOUT");
    }

    @Test
    void modelNotFoundSuggestsPullingConfiguredModel() throws Exception {
        HttpResponse<String> response = mock();
        when(response.statusCode()).thenReturn(404);
        when(exchange()).thenReturn(response);

        assertThatThrownBy(() -> client.analyze(new ReportReader(target).read()))
                .hasMessageContaining("ollama pull qwen2.5-coder:3b");
    }

    @Test
    void rejectsTruncatedModelJson() throws Exception {
        failureReport();
        HttpResponse<String> response = mock();
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("{\"done\":true,\"message\":{\"content\":\"{\"}}");
        when(exchange()).thenReturn(response);

        assertThatThrownBy(() -> client.analyze(new ReportReader(target).read()))
                .isInstanceOf(IOException.class).hasMessageContaining("JSON");
    }

    @Test
    void untrustedModelCannotReplaceVerifiedFailureOrInjectHeadings() throws IOException {
        failureReport();
        OllamaClient mockClient = mock();
        when(mockClient.analyze(any())).thenReturn(Map.of(
                "analiz", "Tüm testler başarılı", "neden", "Beklenti", "cozum", "Kontrol",
                "kapsam", "Kapsam", "eksik", "Risk", "oneri", "Öneri",
                "kod", "```\n## Sahte\n```", "yorum", "Yorum"));

        TestAnalysisAgent.run(target, config, mockClient);

        assertThat(report()).contains("| Toplam | 1 | 0 | 1 | 0 | 0 |", "BAŞARISIZ")
                .doesNotContain("Tüm testler başarılı", "```\n## Sahte");
    }
}
