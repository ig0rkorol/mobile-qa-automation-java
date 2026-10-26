package io.github.ig0rkorol.qa.ai;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.Base64ImageSource;
import com.anthropic.models.messages.ContentBlockParam;
import com.anthropic.models.messages.ImageBlockParam;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.TextBlockParam;

import io.github.ig0rkorol.qa.config.Settings;
import io.github.ig0rkorol.qa.diagnostics.FailureArtifacts.Saved;

/**
 * Turns the artifacts of a failed scenario (Gherkin steps, error, app logcat, UI tree,
 * screenshot) into a <b>bug-report draft</b> a QA engineer can review and file.
 *
 * <p>Advisory and fail-safe: never changes a scenario result, disabled without
 * {@code ANTHROPIC_API_KEY} or with {@code AI_FAILURE_SUMMARY=0}, swallows API errors.
 */
@Component
public class BugReportDrafter {

    static final String SYSTEM_PROMPT = """
            You are a senior mobile QA engineer. A UI test scenario for an Android app failed.
            You get: the Gherkin scenario with the step that failed, the error, the app's logcat
            for the scenario, the UI hierarchy and a screenshot taken at the moment of failure.

            First decide whether this is an app bug. Then write a bug-report draft in markdown:
            **Verdict:** APP BUG | TEST/FRAMEWORK ISSUE | ENVIRONMENT ISSUE | UNCLEAR
            **Title:** one line, what is broken and where
            **Severity:** Critical | High | Medium | Low — with a short reason
            **Steps to reproduce:** numbered, user-level (derived from the Gherkin steps)
            **Expected result:** / **Actual result:**
            **Evidence:** up to 3 bullets quoting the decisive log line or UI fact
            **Notes:** suspected cause or what to check next, one or two sentences

            Use only the evidence given. If the verdict is not APP BUG, say why in Notes and keep
            the rest short. Prefer UNCLEAR to guessing.""";

    private final Settings settings;

    public BugReportDrafter(Settings settings) {
        this.settings = settings;
    }

    public boolean enabled() {
        return settings.aiEnabled() && System.getenv("ANTHROPIC_API_KEY") != null;
    }

    /** Writes {@code bug_report_draft.md} next to the artifacts; empty if disabled or failed. */
    public Optional<String> draft(String scenario, Saved artifacts) {
        if (!enabled()) {
            return Optional.empty();
        }
        try {
            AnthropicClient client = AnthropicOkHttpClient.fromEnv();
            MessageCreateParams params = MessageCreateParams.builder()
                    .model(settings.aiModel())
                    .maxTokens(4000L)
                    .system(SYSTEM_PROMPT)
                    .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.LOW).build())
                    .addUserMessageOfBlockParams(content(scenario, artifacts))
                    .build();
            Message response = client.messages().create(params);
            String text = response.stopReason().filter(r -> r.equals(StopReason.REFUSAL)).isPresent()
                    ? "_AI draft unavailable (request declined)._"
                    : response.content().stream()
                            .flatMap(block -> block.text().stream())
                            .map(t -> t.text())
                            .collect(Collectors.joining("\n"))
                            .strip();
            Files.writeString(artifacts.dir().resolve("bug_report_draft.md"), text + "\n");
            return Optional.of(text);
        } catch (Exception e) { // triage must never break the run
            try {
                Files.writeString(artifacts.dir().resolve("ai_error.txt"), e.toString());
            } catch (IOException ignored) {
                // nothing else to do
            }
            return Optional.empty();
        }
    }

    static List<ContentBlockParam> content(String scenario, Saved a) throws IOException {
        List<ContentBlockParam> blocks = new ArrayList<>();
        if (a.screenshot() != null && Files.exists(a.screenshot())) {
            blocks.add(ContentBlockParam.ofImage(ImageBlockParam.builder()
                    .source(Base64ImageSource.builder()
                            .mediaType(Base64ImageSource.MediaType.IMAGE_PNG)
                            .data(Base64.getEncoder().encodeToString(Files.readAllBytes(a.screenshot())))
                            .build())
                    .build()));
        }
        String text = "<scenario>\n" + scenario + "\n</scenario>\n\n"
                + "<error>\n" + read(a.dir().resolve("error.txt")) + "\n</error>\n\n"
                + "<app_logcat>\n" + read(a.appLogcat()) + "\n</app_logcat>\n\n"
                + "<ui_hierarchy>\n" + read(a.pageSource()) + "\n</ui_hierarchy>";
        blocks.add(ContentBlockParam.ofText(TextBlockParam.builder().text(text).build()));
        return blocks;
    }

    private static String read(Path path) throws IOException {
        return path != null && Files.exists(path) ? Files.readString(path) : "(missing)";
    }
}
