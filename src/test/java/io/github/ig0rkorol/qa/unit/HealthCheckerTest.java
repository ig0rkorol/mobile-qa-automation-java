package io.github.ig0rkorol.qa.unit;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import io.github.ig0rkorol.qa.health.HealthChecker;
import io.github.ig0rkorol.qa.health.HealthChecker.Kind;

/** Device-free tests for the crash/ANR detector. */
class HealthCheckerTest {

    private static final String PKG = "com.zipo.interviewproject";

    private static final String JAVA_CRASH = """
            10-26 02:13:58.930 18592 18592 E AndroidRuntime: FATAL EXCEPTION: main
            10-26 02:13:58.930 18592 18592 E AndroidRuntime: Process: com.zipo.interviewproject, PID: 18592
            10-26 02:13:58.930 18592 18592 E AndroidRuntime: java.lang.IllegalStateException: boom
            10-26 02:13:58.930 18592 18592 E AndroidRuntime: \tat com.zipo.interviewproject.MainActivity.onCreate(MainActivity.kt:42)
            """;

    private static final String ANR = """
            10-26 02:20:01.100   533   590 E ActivityManager: ANR in com.zipo.interviewproject (com.zipo.interviewproject/.MainActivity)
            10-26 02:20:01.100   533   590 E ActivityManager: PID: 18592
            10-26 02:20:01.100   533   590 E ActivityManager: Reason: Input dispatching timed out
            """;

    private static final String NATIVE_CRASH = """
            10-26 02:30:00.000 19000 19000 F DEBUG   : *** *** *** *** *** *** *** *** *** *** *** *** *** *** *** ***
            10-26 02:30:00.000 19000 19000 F DEBUG   : Build fingerprint: 'google/sdk_gphone_x86/generic_x86_arm:11'
            10-26 02:30:00.000 19000 19000 F DEBUG   : pid: 18592, tid: 18592, name: zipo  >>> com.zipo.interviewproject <<<
            10-26 02:30:00.000 19000 19000 F DEBUG   : signal 11 (SIGSEGV), code 1 (SEGV_MAPERR)
            """;

    @Test
    void detectsJavaCrashOfAppUnderTest() {
        var issues = HealthChecker.findIssues(JAVA_CRASH, PKG);
        assertThat(issues).extracting(HealthChecker.Issue::kind).containsExactly(Kind.CRASH);
        assertThat(issues.get(0).summary()).contains("IllegalStateException: boom");
    }

    @Test
    void ignoresCrashOfAnotherApp() {
        assertThat(HealthChecker.findIssues(JAVA_CRASH.replace(PKG, "com.example.other"), PKG)).isEmpty();
    }

    @Test
    void detectsAnr() {
        var issues = HealthChecker.findIssues(ANR, PKG);
        assertThat(issues).extracting(HealthChecker.Issue::kind).containsExactly(Kind.ANR);
        assertThat(issues.get(0).summary()).contains("Input dispatching timed out");
    }

    @Test
    void ignoresAnrOfSystemUi() {
        // Seen during exploration: monkey caused an ANR in SystemUI — not our app's fault.
        assertThat(HealthChecker.findIssues(ANR.replace("ANR in " + PKG, "ANR in com.android.systemui"), PKG)).isEmpty();
    }

    @Test
    void detectsNativeCrash() {
        assertThat(HealthChecker.findIssues(NATIVE_CRASH, PKG))
                .extracting(HealthChecker.Issue::kind).containsExactly(Kind.NATIVE_CRASH);
    }

    @Test
    void cleanLogHasNoIssues() {
        assertThat(HealthChecker.findIssues("10-26 02:00:00.000 1 1 I Choreographer: Skipped 37 frames!", PKG)).isEmpty();
    }
}
