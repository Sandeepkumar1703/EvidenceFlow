package ef;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

record Git(Path root) {
    record State(String head, boolean clean) {}

    String git(String... args) throws IOException, InterruptedException {
        var command = new ArrayList<>(List.of("git", "--no-optional-locks", "-c", "core.fsmonitor=false"));
        command.addAll(List.of(args));
        var p = ProcessRun.execute(root, command, 20);
        if (p.exitCode() != 0 || p.truncated()) throw new IOException("Git unavailable");
        return new String(p.out(), StandardCharsets.UTF_8).stripTrailing();
    }

    String binding() throws IOException, InterruptedException {
        Path top = Path.of(git("rev-parse", "--show-toplevel")).toRealPath();
        IO.require(top.equals(root.toRealPath()));
        Path common = Path.of(git("rev-parse", "--path-format=absolute", "--git-common-dir")).toRealPath();
        IO.require(common.equals(top.resolve(".git")));
        return IO.sha(common.toString().getBytes(StandardCharsets.UTF_8));
    }

    State state() throws IOException, InterruptedException {
        String head = git("rev-parse", "--verify", "HEAD^{commit}");
        IO.require(head.matches("[0-9a-f]{40}([0-9a-f]{24})?"));
        return new State(head, git("status", "--porcelain=v1", "-z", "--untracked-files=all",
                "--ignore-submodules=none").isEmpty());
    }

    void checkFixture() throws IOException, InterruptedException {
        IO.require(git("rev-parse", "--is-shallow-repository").equals("false"));
        git("ls-files", "--error-unmatch", "pom.xml", "ef-suite.json", ".gitignore");
        for (String entry : git("ls-files", "-v", "--stage", "-z").split("\0")) {
            IO.require(entry.startsWith("H 100644 ") || entry.startsWith("H 100755 "));
        }
        IO.require(git("ls-files", "target", ".mvn", ".evidenceflow").isEmpty());
        IO.require(Files.notExists(root.resolve(".mvn"), LinkOption.NOFOLLOW_LINKS));
        git("check-ignore", ".evidenceflow/probe");
    }
}
