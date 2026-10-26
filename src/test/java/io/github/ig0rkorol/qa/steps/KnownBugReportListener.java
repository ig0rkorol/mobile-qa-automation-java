package io.github.ig0rkorol.qa.steps;

import io.qameta.allure.listener.TestLifecycleListener;
import io.qameta.allure.model.Link;
import io.qameta.allure.model.Status;
import io.qameta.allure.model.StatusDetails;
import io.qameta.allure.model.TestResult;

/**
 * A green {@code @known-bug} scenario means "the bug is still present", not "the app works".
 * Right before Allure writes the result, such scenarios get a status message (shown on the test
 * page) that the "Known bugs — still present" category in {@code allure/categories.json} matches,
 * so they are not read as ordinary passes. Registered via META-INF/services.
 *
 * <p>Done here and not in a Cucumber hook: the Allure Cucumber plugin overwrites status details
 * when the scenario finishes, after all hooks have run.
 */
public class KnownBugReportListener implements TestLifecycleListener {

    @Override
    public void beforeTestWrite(TestResult result) {
        boolean knownBug = result.getLabels().stream()
                .anyMatch(l -> "tag".equals(l.getName()) && l.getValue() != null && l.getValue().contains("known-bug"));
        if (!knownBug || result.getStatus() != Status.PASSED) {
            return; // a failing known-bug scenario means "seems fixed" — leave it as is
        }
        String bug = result.getLinks().stream()
                .filter(l -> "issue".equals(l.getType()))
                .map(Link::getName)
                .findFirst().orElse("");
        result.setStatusDetails(new StatusDetails()
                .setKnown(true)
                .setMessage("Known bug " + bug + " is still present — this green result confirms the bug, "
                        + "not correct app behaviour. See BUGS.md."));
    }
}
