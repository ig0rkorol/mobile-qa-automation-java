package io.github.ig0rkorol.qa.steps;

import org.springframework.stereotype.Component;

import io.cucumber.spring.ScenarioScope;

/** Per-scenario state shared between step classes and hooks (new instance per scenario). */
@Component
@ScenarioScope
public class ScenarioState {

    /** Device time when the scenario started: the scenario's own logcat window. */
    String logcatStart;
    /** Set by the crash-guard self-test: a crash in this scenario is intended. */
    boolean crashExpected;
    boolean networkDisabled;
    /** System theme before a step changed it; null when unchanged. */
    String originalNightMode;
}
