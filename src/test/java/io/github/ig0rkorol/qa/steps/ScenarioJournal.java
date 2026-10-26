package io.github.ig0rkorol.qa.steps;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import io.cucumber.plugin.ConcurrentEventListener;
import io.cucumber.plugin.event.EventPublisher;
import io.cucumber.plugin.event.PickleStepTestStep;
import io.cucumber.plugin.event.Status;
import io.cucumber.plugin.event.TestCaseFinished;
import io.cucumber.plugin.event.TestStepFinished;

/**
 * Cucumber plugin that records the Gherkin steps of each scenario and the failure, which
 * the {@code Scenario} object in hooks does not expose. Read by {@link Hooks} for the
 * failure artifacts and the AI bug-report draft.
 */
public class ScenarioJournal implements ConcurrentEventListener {

    private static final Map<String, StringBuilder> STEPS = new ConcurrentHashMap<>();
    private static final Map<String, String> ERRORS = new ConcurrentHashMap<>();

    @Override
    public void setEventPublisher(EventPublisher publisher) {
        publisher.registerHandlerFor(TestStepFinished.class, this::onStep);
        publisher.registerHandlerFor(TestCaseFinished.class, e -> {
            STEPS.remove(e.getTestCase().getId().toString());
            ERRORS.remove(e.getTestCase().getId().toString());
        });
    }

    private void onStep(TestStepFinished event) {
        String id = event.getTestCase().getId().toString();
        Status status = event.getResult().getStatus();
        if (event.getTestStep() instanceof PickleStepTestStep step) {
            STEPS.computeIfAbsent(id, k -> new StringBuilder())
                    .append(step.getStep().getKeyword()).append(step.getStep().getText())
                    .append(status == Status.PASSED ? "" : "    <-- " + status)
                    .append('\n');
        }
        if (status == Status.FAILED && event.getResult().getError() != null) {
            StringWriter trace = new StringWriter();
            event.getResult().getError().printStackTrace(new PrintWriter(trace));
            ERRORS.merge(id, trace.toString(), (a, b) -> a + "\n" + b);
        }
    }

    public static String steps(String scenarioId) {
        return STEPS.getOrDefault(scenarioId, new StringBuilder()).toString();
    }

    public static String error(String scenarioId) {
        return ERRORS.getOrDefault(scenarioId, "");
    }
}
