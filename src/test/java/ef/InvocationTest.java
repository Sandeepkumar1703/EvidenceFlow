package ef;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class InvocationTest {
    private static final String FIRST = "ef.Example#check(String)[1]";
    private static final String SECOND = "ef.Example#check(String)[2]";

    private static Policy policy(String... ids) {
        return new Policy("app", "1", "suite", List.of(ids), List.of(), "none");
    }

    private static byte[] xml(String method, String result) {
        String tag = result.isEmpty() ? "" : "<" + result + "/>";
        return ("<testsuite tests='1' skipped='" + (result.equals("skipped") ? 1 : 0)
                + "' errors='0' failures='" + (result.equals("failure") ? 1 : 0)
                + "'><testcase classname='ef.Example' name='" + method + "'>"
                + tag + "</testcase></testsuite>").getBytes(UTF_8);
    }

    @Test void distinctInvocationsAndLegacyMethods() throws Exception {
        var cases = Reports.parse(List.of(xml("check(String)[2]", ""), xml("check(String)[1]", ""), xml("old()", "")));
        assertEquals(List.of(FIRST, SECOND, "ef.Example#old"), cases.passed());
        assertEquals(cases.passed(), policy(FIRST, SECOND, "ef.Example#old").required());
    }

    @Test void rejectMalformedOrAmbiguousInvocations() {
        for (String name : List.of("check(String)", "check[1]", "check(String)[0]", "check(String)[01]",
                "check(String)[-1]", "check(String)[10001]", "check(String)[1]()",
                "check(String)[1] ", "check(String)[1][2]", "check(int)[1]", "check(String)[a]")) {
            assertThrows(IllegalArgumentException.class, () -> policy("ef.Example#" + name));
            assertThrows(IllegalArgumentException.class, () -> Reports.parse(List.of(xml(name, ""))));
        }
        assertThrows(IllegalArgumentException.class, () -> policy("ef.Example#check", FIRST));
        assertThrows(IllegalArgumentException.class, () -> policy(FIRST, FIRST));
        assertThrows(IllegalArgumentException.class, () -> new Policy("app", "1", "suite",
                List.of(FIRST), List.of(FIRST), "allow-absent-or-skipped"));
    }

    @Test void rejectAliasedAndConflictingReportsAcrossFiles() {
        var first = xml("check(String)[1]", "");
        for (byte[] other : List.of(first, xml("check(String)[1]", "failure"), xml("check", ""))) {
            assertThrows(IllegalArgumentException.class, () -> Reports.parse(List.of(first, other)));
        }
        assertThrows(IllegalArgumentException.class, () -> Reports.parse(List.of(xml("old", ""), xml("old()", ""))));
    }

    @Test void missingWrongSkippedAndFailedInvocationsBlock() throws Exception {
        var first = xml("check(String)[1]", "");
        for (var files : List.of(List.of(first), List.of(first, xml("check(String)[3]", "")),
                List.of(first, xml("check(String)[2]", "skipped")))) {
            var d = new Decision();
            d.outcomes(policy(FIRST, SECOND), Reports.parse(files), 0);
            assertEquals(Decision.Verdict.INCOMPLETE, d.primary());
        }
        var failed = new Decision();
        failed.outcomes(policy(FIRST, SECOND), Reports.parse(List.of(first, xml("check(String)[2]", "failure"))), 1);
        assertEquals(Decision.Verdict.FAILED, failed.primary());
    }

    @TempDir Path root;

    @Test void onlyPinnedWrapperMetadataAllowed() throws Exception {
        var mvn = root.resolve(".mvn");
        var wrapper = Files.createDirectories(mvn.resolve("wrapper"));
        var file = wrapper.resolve("maven-wrapper.properties");
        Files.copy(Path.of(".mvn/wrapper/maven-wrapper.properties"), file);
        Git.checkWrapper(root, true);
        assertThrows(IllegalArgumentException.class, () -> Git.checkWrapper(root, false));
        Files.writeString(file, "changed");
        assertThrows(IllegalArgumentException.class, () -> Git.checkWrapper(root, true));
        Files.copy(Path.of(".mvn/wrapper/maven-wrapper.properties"), file, StandardCopyOption.REPLACE_EXISTING);
        Files.writeString(mvn.resolve("extensions.xml"), "<extensions/>");
        assertThrows(IllegalArgumentException.class, () -> Git.checkWrapper(root, true));
    }
}
