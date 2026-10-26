package io.github.ig0rkorol.qa.health;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Finds crashes and ANRs of the app under test in a logcat window, so a scenario fails
 * even when every assertion passed (e.g. a crash on a background thread).
 */
public final class HealthChecker {

    public enum Kind { CRASH, ANR, NATIVE_CRASH }

    public record Issue(Kind kind, String summary) {
        @Override
        public String toString() {
            return "[" + kind + "]\n" + summary;
        }
    }

    // "MM-DD hh:mm:ss.mmm  pid  tid L Tag: " prefix of `logcat -v threadtime`
    private static final Pattern PREFIX = Pattern.compile("^\\S+ \\S+\\s+\\d+\\s+\\d+ \\w ");

    private HealthChecker() {
    }

    public static List<Issue> findIssues(String logcat, String pkg) {
        List<String> lines = logcat.lines().toList();
        String p = Pattern.quote(pkg);
        Pattern processLine = Pattern.compile("Process: " + p + "\\b");
        Pattern anr = Pattern.compile("ANR in " + p + "\\b");
        Pattern nativeCrash = Pattern.compile(">>> " + p + " <<<");

        List<Issue> issues = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.contains("AndroidRuntime") && line.contains("FATAL EXCEPTION")) {
                List<String> block = slice(lines, i, i + 12);
                if (block.stream().anyMatch(b -> processLine.matcher(b).find())) {
                    issues.add(new Issue(Kind.CRASH, strip(block)));
                }
            } else if (anr.matcher(line).find()) {
                issues.add(new Issue(Kind.ANR, strip(slice(lines, i, i + 6))));
            } else if (line.contains("DEBUG") && nativeCrash.matcher(line).find()) {
                issues.add(new Issue(Kind.NATIVE_CRASH, strip(slice(lines, i - 2, i + 6))));
            }
        }
        return issues;
    }

    private static List<String> slice(List<String> lines, int from, int to) {
        return lines.subList(Math.max(0, from), Math.min(lines.size(), to));
    }

    private static String strip(List<String> block) {
        return block.stream().map(b -> PREFIX.matcher(b).replaceFirst("")).collect(Collectors.joining("\n"));
    }
}
