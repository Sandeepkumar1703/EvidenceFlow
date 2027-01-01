package verigate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class PolicyTest {
    @TempDir Path root;

    @Test void syntheticPolicyRejectsAmbiguity() {
        var ids = List.of("FeeTest#boundary");
        assertThrows(IllegalArgumentException.class, () -> new Policy("r","1","s",ids,ids,"allow-absent-or-skipped"));
        assertThrows(IllegalArgumentException.class, () -> new Policy("r","1","s",ids,List.of("X#x"),"none"));
        assertThrows(IllegalArgumentException.class, () -> new Policy("r","1","s",List.of("X#x(int)"),List.of(),"none"));
        assertThrows(IllegalArgumentException.class, () -> new Policy("r","1","s",List.of("X#x","X#x"),List.of(),"none"));
    }

    @Test void failedFixtureCheckCannotOpenStore() throws Exception {
        var git = new Git(root);
        git.git("init", "-b", "main");
        Files.writeString(root.resolve(".gitignore"), ".evidenceflow/\n");
        git.git("add", ".gitignore");
        git.git("-c","user.name=Codex","-c","user.email=codex@localhost.invalid","commit","-m","fixture");
        var engine = new Engine();
        assertEquals(1, engine.execute(root, "verify", null, 20));
        assertEquals(git.state().head(), engine.output.get("target"));
        assertEquals("BLOCK", engine.output.get("gate"));
        assertEquals(Decision.Verdict.INVALID_EVIDENCE, engine.decision.primary());
        assertFalse(Files.exists(root.resolve(".evidenceflow")));
    }

    @Test void actualGitStatusInTemporaryFixture() throws Exception {
        var dir = Files.createDirectory(root.resolve("test repo"));
        var git = new Git(dir);
        assertThrows(IOException.class, git::state);
        assertThrows(IOException.class, () -> ProcessRun.execute(dir, List.of("missing-ef-test-git"), 1));
        git.git("init","-b","main");
        var f = Files.writeString(dir.resolve("file"),"one");
        git.git("add","file");
        git.git("-c","user.name=Codex","-c","user.email=codex@localhost.invalid","commit","-m","test fixture");
        assertTrue(git.state().clean());
        assertEquals(64, git.binding().length());
        Files.writeString(f,"two");
        assertFalse(git.state().clean());
        git.git("add","file");
        assertFalse(git.state().clean());
        git.git("restore","--staged","file");
        git.git("restore","file");
        assertTrue(git.state().clean());
        Files.writeString(dir.resolve("untracked"),"three");
        assertFalse(git.state().clean());
        assertEquals(dir.toRealPath().toString().replace('\\','/'),
                git.git("rev-parse","--show-toplevel").replace('\\','/'));
    }

    @Test void subprocessTimeoutRetainsBoundedPartialLogsWithoutInventingAnExit() throws Exception {
        // Emit both markers before the comparatively slow PowerShell startup.
        Files.writeString(root.resolve("markers.cmd"), String.join("\r\n",
                "@echo off", "echo timeout-stdout", "echo timeout-stderr 1>&2",
                "powershell.exe -NoProfile -Command Start-Sleep -Seconds 4", ""));
        var command = java.io.File.separatorChar == '\\'
                ? List.of("cmd.exe", "/d", "/c", "markers.cmd")
                : List.of("/bin/sh", "-c", "echo timeout-stdout; echo timeout-stderr >&2; exec sleep 4");
        var run = ProcessRun.execute(root, command, 1);
        assertTrue(run.timedOut());
        assertNull(run.exitCode());
        assertTrue(new String(run.out()).contains("timeout-stdout"));
        assertTrue(new String(run.err()).contains("timeout-stderr"));
    }
}
