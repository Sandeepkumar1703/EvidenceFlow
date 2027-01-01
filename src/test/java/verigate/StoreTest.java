package verigate;

import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import static verigate.Decision.Verdict.*;

class StoreTest {
    // Synthetic policy, outcomes and local history. Never demonstration evidence.
    @TempDir Path root;
    private final Policy p = new Policy("r","1","s",List.of("A#a"),List.of("B#b"),"allow-absent-or-skipped");
    private final List<String> none = List.of(), a = p.required(), b = p.optional();

    @Test void localSelectionAndReplay() throws Exception {
        Path dir = root.resolve("store");
        var inputs = new Policy.Inputs(p, "0".repeat(64), "build");
        String head = "a".repeat(40);
        byte[] synthetic = {1};
        try (var s = new Store(dir, "root", "build", true)) {
            var d = new Decision();
            assertNull(s.select(p,head,d));
            assertEquals(MISSING, d.primary());
            var first = s.begin(inputs,head);
            first.finish(IO.sha(synthetic), "");
            var replay = new Decision();
            assertTrue(Store.identicalReplay(first.end(), synthetic, replay));
            assertEquals(first, s.select(p, head, replay));
            assertFalse(Store.identicalReplay(first.end(), new byte[]{2}, replay));
            assertEquals(CONFLICTING_EVIDENCE, replay.primary());
            s.begin(inputs,head);
        }
        try (var s = new Store(dir, "root", "build", false)) {
            var d = new Decision();
            s.load(d);
            assertNull(s.select(p, head, d).end());
            assertEquals(2, s.select(p, "b".repeat(40), d).start().sequence());
            assertEquals(STALE, d.primary());
        }
        assertThrows(IllegalArgumentException.class, () -> new Store(dir, "other", "build", false));
    }

    @Test void verdictsAndPrecedence() {
        var both = List.of("A#a","B#b");
        for (int i = 0; i < 10; i++) {
            check(PASS, new Results(a,a,none,none,none));
            check(PASS, new Results(a,a,none,none,b));
            check(FAILED, new Results(both,a,b,none,none));
            check(FAILED, new Results(a,none,none,a,none));
            check(INCOMPLETE, new Results(none,none,none,none,none));
            check(INCOMPLETE, new Results(none,none,none,none,a));
            check(INCOMPLETE, new Results(b,b,none,none,none));
            var extra = List.of("A#a","C#c");
            check(INCOMPLETE, new Results(extra,extra,none,none,none));
        }
        var d = new Decision();
        d.outcomes(p, new Results(none,none,none,none,a), 1);
        assertEquals(FAILED, d.primary());
        assertTrue(d.findings().containsKey(INCOMPLETE));
        for (var high : Decision.Verdict.values()) for (var low : Decision.Verdict.values()) {
            if (high.ordinal() >= low.ordinal() || low == PASS) continue;
            var pair = new Decision();
            pair.add(low,"b");
            pair.add(high,"a");
            assertEquals(high, pair.primary());
            assertEquals(2,pair.findings().size());
        }
    }

    @Test void changingStartCannotHideLatestAttempt() throws Exception {
        var home = root.resolve("store");
        var inputs = new Policy.Inputs(p, "1".repeat(64), "build");
        try (var s = new Store(home, "root", "build", true)) {
            s.begin(inputs, "a".repeat(40)).finish("2".repeat(64), "");
            var latest = s.begin(inputs, "a".repeat(40));
            latest.finish("", "INCOMPLETE");
            Path file = latest.dir().resolve("start.json");
            String modified = java.nio.file.Files.readString(file).replace("a".repeat(40),"b".repeat(40));
            java.nio.file.Files.writeString(file, modified);
        }
        try (var s = new Store(home, "root", "build", false)) {
            var decision = new Decision();
            s.load(decision);
            s.select(p,"a".repeat(40),decision);
            decision.outcomes(p, new Results(a,a,none,none,none), 0);
            assertEquals(INTEGRITY_FAILURE, decision.primary());
        }
    }

    void check(Decision.Verdict v, Results r) {
        var d = new Decision();
        d.outcomes(p,r,0);
        assertEquals(v,d.primary());
    }
}
