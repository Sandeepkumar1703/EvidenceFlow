package verigate;

import org.junit.jupiter.api.Test;
import java.util.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.*;

class RecordJsonTest {
    private final Manifest.Execution run = new Manifest.Execution(Policy.COMMAND, "start", "end",
            4500L, 0, "Java \"21\"\n", "3.10.3");

    @Test void orderedAndIndentedAgreeWithMapper() throws Exception {
        for (String json : List.of(IO.Mapper.JSON.writeValueAsString(run),
                IO.Mapper.JSON.writerWithDefaultPrettyPrinter().writeValueAsString(run))) {
            byte[] data = json.getBytes(UTF_8);
            assertEquals(run, RecordJson.ordered(data, Manifest.Execution.class).orElseThrow());
            assertEquals(IO.mapped(data, Manifest.Execution.class), IO.decode(data, Manifest.Execution.class));
        }
    }

    @Test void invalidRecordsCannotBypassMapper() throws Exception {
        String s = RecordJson.render(run);
        for (String bad : List.of(s + "{}", s.replace("4500", "null"), s.replace("4500", "\"1\""),
                s.replace("4500", "1.5"), s.replace("4500", "9223372036854775808"),
                s.replace("\"exitCode\":0", "\"exitCode\":2147483648"),
                s.replace("\"exitCode\":0", "\"exitCode\":0,\"exitCode\":1"),
                s.replace("\"exitCode\":0,", ""), s.replace("\"exitCode\"", "\"extra\""))) {
            byte[] data = bad.getBytes(UTF_8);
            assertTrue(RecordJson.ordered(data, Manifest.Execution.class).isEmpty());
            assertThrows(IllegalArgumentException.class, () -> IO.decode(data, Manifest.Execution.class));
            assertThrows(IllegalArgumentException.class, () -> IO.mapped(data, Manifest.Execution.class));
        }
        assertThrows(IllegalArgumentException.class, () -> IO.decode(new byte[]{(byte)255}, Store.Start.class));
        assertThrows(IllegalArgumentException.class, () -> IO.decode(new byte[IO.MIB+1], Store.End.class));
    }

    @Test void reorderedEvidenceKeepsCompatibilityAndCanonicalIds() throws Exception {
        var id = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb");
        String text = "{\"approvedBuild\":\"x\",\"binding\":\"y\",\"id\":\"" + id + "\"}";
        byte[] bytes = text.getBytes(UTF_8);
        assertTrue(RecordJson.ordered(bytes, Store.Registration.class).isEmpty());
        var value = IO.decode(bytes, Store.Registration.class);
        assertEquals(new Store.Registration(id,"y","x"), value);
        byte[] upper = RecordJson.render(value).replace(id.toString(), id.toString().toUpperCase(Locale.ROOT))
                .getBytes(UTF_8);
        assertThrows(IllegalArgumentException.class, () -> IO.decode(upper, Store.Registration.class));
    }

    @Test void verifyAndGateRenderLikeMapper() throws Exception {
        for (String op : List.of("verify","gate")) {
            var engine = new Engine();
            engine.output.put("operation", op);
            engine.output.put("id", UUID.randomUUID());
            engine.output.put("runnerExit", null);
            engine.output.put("findings", Map.of(Decision.Verdict.FAILED, Set.of("TEST_FAILURE")));
            engine.output.put("execution", run);
            engine.output.put("results", new Results(List.of("x"),List.of("x"),List.of(),List.of(),List.of()));
            assertEquals(IO.Mapper.JSON.writeValueAsString(engine.output), engine.render(true));
        }
    }

    @Test void quarantineClaimAgreesWithMapper() throws Exception {

        var claim = new Imports.Claim(
                UUID.randomUUID(),
                "a".repeat(40),
                1,
                "2027-01-01T00:00:00Z",
                "b".repeat(64),
                List.of(UUID.randomUUID())
        );

        for (String json : List.of(
                IO.Mapper.JSON.writeValueAsString(claim),
                IO.Mapper.JSON.writerWithDefaultPrettyPrinter()
                        .writeValueAsString(claim))) {

            byte[] bytes = json.getBytes(UTF_8);

            assertEquals(
                    claim,
                    RecordJson.ordered(
                            bytes, Imports.Claim.class
                    ).orElseThrow()
            );

            assertEquals(
                    IO.mapped(bytes, Imports.Claim.class),
                    IO.decode(bytes, Imports.Claim.class)
            );
        }
    }

    @Test void malformedQuarantineClaimsAreRejected() throws Exception {

        var claim = new Imports.Claim(
                UUID.randomUUID(),
                "a".repeat(40),
                1,
                "2027-01-01T00:00:00Z",
                "b".repeat(64),
                List.of()
        );

        String json = RecordJson.render(claim);

        for (String invalid : List.of(
                json + "{}",
                json.replace("\"sequence\":1",
                        "\"sequence\":null"),
                json.replace("\"sequence\":1",
                        "\"sequence\":\"1\""),
                json.replace("\"sequence\":1",
                        "\"sequence\":1.5"),
                json.replace("\"sequence\":1",
                        "\"sequence\":1,\"sequence\":2"),
                json.replace("\"conflicts\":[]",
                        "\"conflicts\":null"))) {

            byte[] bytes = invalid.getBytes(UTF_8);

            assertTrue(
                    RecordJson.ordered(
                            bytes, Imports.Claim.class
                    ).isEmpty()
            );

            assertThrows(
                    IllegalArgumentException.class,
                    () -> IO.decode(bytes, Imports.Claim.class)
            );

            assertThrows(
                    IllegalArgumentException.class,
                    () -> IO.mapped(bytes, Imports.Claim.class)
            );
        }
    }
}
