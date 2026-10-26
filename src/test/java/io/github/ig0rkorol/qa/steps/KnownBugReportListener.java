package io.github.ig0rkorol.qa.steps;

import java.util.Optional;

import io.qameta.allure.listener.TestLifecycleListener;
import io.qameta.allure.model.Link;
import io.qameta.allure.model.Status;
import io.qameta.allure.model.StatusDetails;
import io.qameta.allure.model.TestResult;

/**
 * {@code @known-bug} scenarios assert the correct behaviour, so they are red while the bug is
 * present. Right before Allure writes such a result, its message is prefixed with the bug id so
 * that {@code allure/categories.json} files it under "Known bugs — still present" (or, if it
 * passed, "Known bug seems fixed"). {@code scripts/known_bug_gate.py} uses the same tag to decide
 * whether CI fails. Registered via META-INF/services.
 *
 * <p>Done here and not in a Cucumber hook: the Allure Cucumber plugin overwrites status details
 * when the scenario finishes, after all hooks have run.
 */
public class KnownBugReportListener implements TestLifecycleListener {

    @Override
    public void beforeTestWrite(TestResult result) {
        boolean knownBug = result.getLabels().stream()
                .anyMatch(l -> "tag".equals(l.getName()) && l.getValue() != null && l.getValue().contains("known-bug"));
        if (!knownBug) {
            return;
        }
        String bug = result.getLinks().stream()
                .filter(l -> "issue".equals(l.getType()))
                .map(Link::getName)
                .findFirst().orElse("(no @issue tag)");
        StatusDetails details = Optional.ofNullable(result.getStatusDetails()).orElseGet(StatusDetails::new);

        if (result.getStatus() == Status.PASSED) {
            result.setStatusDetails(details.setMessage("Known bug " + bug
                    + " seems fixed — verify, then remove the @known-bug tag so it becomes a regular regression check."));
        } else if (result.getStatus() == Status.FAILED || result.getStatus() == Status.BROKEN) {
            String original = Optional.ofNullable(details.getMessage()).orElse("");
            result.setStatusDetails(details.setKnown(true)
                    .setMessage("Known bug " + bug + " is still present (see BUGS.md): " + original));
        }
    }
}
