package verigate;

import java.io.*;
import java.nio.file.*;
import java.util.*;

import static verigate.IO.*;
import static verigate.Manifest.*;

final class Runner {
    static void capture(Git source, Git.State initial, Policy.Inputs inputs, Toolchain tools,
                        Store.Attempt a) throws IOException, InterruptedException {
        Path work = Files.createTempDirectory("ef-work-").toRealPath();
        require(!work.startsWith(source.root()) && !source.root().startsWith(work));
        var runner = new Git(work);
        boolean owned = false;
        try {
            source.git("worktree", "add", "--detach", work.toString(), initial.head());
            owned = true;
            var before = Snapshot.of(source.state(), runner.state());
            if (!before.stable(initial.head())) {
                a.finish("", "DIRTY_WORKTREE");
                return;
            }
            require(Files.notExists(work.resolve("target"), LinkOption.NOFOLLOW_LINKS));
            Git.checkWrapper(work, Files.exists(source.root().resolve(".mvn"), LinkOption.NOFOLLOW_LINKS));
            require(Policy.inputs(work).equals(inputs));
            var cmd = tools.command(work);
            publish(a.dir().resolve("command.json"), encode(cmd));
            var run = ProcessRun.execute(work, cmd, 120);
            publish(a.dir().resolve("stdout.log"), run.out());
            publish(a.dir().resolve("stderr.log"), run.err());
            if (run.timedOut()) {
                a.finish("", "INCOMPLETE");
                return;
            }
            var after = Snapshot.of(source.state(), runner.state());
            var execution = new Execution(Policy.COMMAND, run.startedAt().toString(), run.endedAt().toString(),
                    run.elapsedMs(), run.exitCode(), tools.javaVersion(), tools.mavenVersion());
            publish(a.dir().resolve("process.json"), encode(execution));
            var reports = Files.createDirectory(a.dir().resolve("reports"));
            var target = work.resolve("target");
            if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) safe(target);
            var inventory = Reports.load(target.resolve("surefire-reports"), true);
            for (int i = 0; i < inventory.artifacts().size(); i++) {
                publish(reports.resolve(Path.of(inventory.artifacts().get(i).path()).getFileName()), inventory.bytes().get(i));
            }
            var results = Reports.parse(inventory.bytes());
            if (!inputs.equals(Policy.inputs(work)) || !inputs.equals(Policy.inputs(source.root()))
                    || !tools.equals(Toolchain.discover())) {
                a.finish("", "STALE");
                return;
            }
            var start = a.start();
            var m = new Manifest(1, start.evidenceId(), start.repositoryId(), start.sequence(), start.commit(),
                    before, after, execution, inputs.suite(), results, inventory.artifacts(),
                    new Configuration(inputs.policySha256(), inputs.buildSha256(), tools.digest()),
                    new Provenance("local-runner", VERSION, List.of("Trusted local host only",
                            "Pre and post observations only", run.truncated() ? "Logs truncated" : "Logs bounded")));
            byte[] data = encode(m);
            Manifest.checked(data).match(start);
            publish(a.dir().resolve("manifest.json"), data);
            a.finish(sha(data), "");
        } catch (InterruptedIOException e) {
            a.finish("", "INCOMPLETE");
        } catch (IllegalArgumentException e) {
            a.finish("", "INVALID_EVIDENCE");
        } catch (IOException e) {
            a.finish("", "UNAVAILABLE");
        } finally {
            if (owned) {
                try {
                    require(work.equals(work.toRealPath()) && runner.state().clean());
                    source.git("worktree", "remove", work.toString());
                } catch (IOException | IllegalArgumentException e) {
                    publish(a.dir().resolve("cleanup.json"), encode(work.toString()));
                }
            }
        }
    }
}
