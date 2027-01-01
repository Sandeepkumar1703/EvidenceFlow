package verigate;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class MainTest {
    @ParameterizedTest
    @ValueSource(strings = {"", "other", "run --shell", "verify --json extra", "gate --sha deadbeef", "--json"})
    void rejectsUnexpectedArguments(String line) {
        var out = new ByteArrayOutputStream();
        var err = new ByteArrayOutputStream();
        String[] args = line.isEmpty() ? new String[0] : line.split(" ");
        assertEquals(2, Main.execute(args, new PrintStream(out), new PrintStream(err)));
        assertEquals(0, out.size());
        assertTrue(err.toString().contains("ef init"));
        assertFalse(err.toString().contains("deadbeef"));
    }

    @Test void helpIsSuccessful() {
        var output = new ByteArrayOutputStream();
        assertEquals(0, Main.execute(new String[]{"--help"}, new PrintStream(output), System.err));
        assertTrue(output.toString().contains("verify"));
    }
}
