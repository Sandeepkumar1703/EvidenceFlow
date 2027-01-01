package verigate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static verigate.Decision.Verdict.*;
import static org.junit.jupiter.api.Assertions.*;

class HistoryTest {
    @TempDir Path root;
    private final Policy policy = new Policy("REQ-1", "1", "suite", List.of("Fee#threshold"), List.of(), "none");
    private final Policy.Inputs inputs = new Policy.Inputs(policy, "1".repeat(64), "2".repeat(64));

    @Test void historyIsNewestFirstAcrossRestartAndHonorsLimit() throws Exception {
        Path home = root.resolve("store");
        String head = "a".repeat(40);
        try (var store = new Store(home, "binding", "2".repeat(64), true)) {
            store.begin(inputs, head).finish("", "INCOMPLETE");
            store.begin(inputs, head).finish("", "INCOMPLETE");
            store.begin(inputs, head).finish("", "INCOMPLETE");
        }
        try (var store = new Store(home, "binding", "2".repeat(64), false)) {
            var decision = new Decision();
            store.load(decision);
            var rows = History.read(store, inputs, store.newestFirst().getFirst(), head, 2);
            assertEquals(List.of(3, 2), rows.stream().map(History.Row::sequence).toList());
            assertTrue(rows.getFirst().selected());
            assertFalse(rows.getLast().selected());
            assertEquals("INTERRUPTED", rows.getFirst().status());
            var output = new HashMap<String,Object>();
            History.attach(output, rows, store, decision, 2);
            assertEquals(3, output.get("attemptCount"));
            assertEquals(2, ((List<?>) output.get("history")).size());
        }
    }

    @Test void modifiedStartIsReportedAsChangedAndNeverAsVerified() throws Exception {
        Path home = root.resolve("store");
        var attempt = storeOne(home);
        Path start = attempt.dir().resolve("start.json");
        Files.writeString(start, Files.readString(start).replace("a".repeat(40), "b".repeat(40)));
        try (var store = new Store(home, "binding", "2".repeat(64), false)) {
            var load = new Decision();
            store.load(load);
            var rows = History.read(store, inputs, store.newestFirst().getFirst(), "a".repeat(40), 20);
            assertEquals("CHANGED", rows.getFirst().integrity());
            assertEquals(INTEGRITY_FAILURE, rows.getFirst().verification());
            assertNull(rows.getFirst().recordedOutcome());
        }
    }

    private Store.Attempt storeOne(Path home) throws Exception {
        try (var store = new Store(home, "binding", "2".repeat(64), true)) {
            var attempt = store.begin(inputs, "a".repeat(40));
            attempt.finish("3".repeat(64), "INCOMPLETE");
            return attempt;
        }
    }
}
