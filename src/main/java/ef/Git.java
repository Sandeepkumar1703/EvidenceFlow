package ef;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

record Git(Path root) {
    record State(String head, boolean clean) {}
    record Observation(String binding, State state) {}

    String git(String... args) throws IOException, InterruptedException {
        var command = new ArrayList<>(List.of("git", "--no-optional-locks", "-c", "core.fsmonitor=false",
                "-c", "safe.directory=" + root));
        command.addAll(List.of(args));
        long started = Profile.start();
        var p = ProcessRun.execute(root, command, 20);
        Profile.stop("git", started);
        if (p.timedOut() || p.exitCode() == null || p.exitCode() != 0 || p.truncated())
            throw new IOException("Git unavailable");
        return new String(p.out(), StandardCharsets.UTF_8).stripTrailing();
    }

    String binding() throws IOException, InterruptedException {
        return observe().binding();
    }

    State state() throws IOException, InterruptedException {
        String[] entries = git("status", "--porcelain=v2", "--branch", "-z", "--untracked-files=all",
                "--ignore-submodules=none").split("\0");
        String head = null;
        boolean clean = true;
        for (String entry : entries) {
            if (entry.startsWith("# branch.oid ")) head = entry.substring("# branch.oid ".length());
            else if (!entry.isEmpty() && !entry.startsWith("# ")) clean = false;
        }
        IO.require(head != null && head.matches("[0-9a-f]{40}([0-9a-f]{24})?"));
        return new State(head, clean);
    }

    Observation observe() throws IOException, InterruptedException {
        var pair = parallel(
                () -> git("rev-parse", "--show-toplevel", "--path-format=absolute", "--git-common-dir",
                        "--is-shallow-repository", "--verify", "HEAD^{commit}"),
                this::state);
        String[] facts = pair.first().split("\\R");
        IO.require(facts.length == 4);
        Path top = Path.of(facts[0]).toRealPath();
        Path common = Path.of(facts[1]).toRealPath();
        IO.require(top.equals(root.toRealPath()) && common.equals(top.resolve(".git"))
                && facts[2].equals("false") && facts[3].matches("[0-9a-f]{40}([0-9a-f]{24})?"));
        State status = pair.second();
        return new Observation(IO.sha(common.toString().getBytes(StandardCharsets.UTF_8)),
                new State(facts[3], status.clean() && status.head().equals(facts[3])));
    }

    // Both probes are read-only. Join before opening policy files or the store.
    Observation observeFixture(java.util.function.Consumer<Observation> recordState)
            throws IOException, InterruptedException {
        var fixture = new FutureTask<Void>(() -> {
            checkFixture();
            return null;
        });
        Thread.startVirtualThread(fixture);
        try {
            var observed = observe();
            recordState.accept(observed);
            fixture.get();
            return observed;
        } catch (ExecutionException e) {
            throw failure(e);
        } finally {
            fixture.cancel(true);
        }
    }

    private void checkFixture() throws IOException, InterruptedException {
        Set<String> required = new HashSet<>();
        var pair = parallel(() -> git("ls-files", "-v", "--stage", "-z"),
                () -> git("check-ignore", ".evidenceflow/probe"));
        String tracked = pair.first();
        for (String entry : tracked.split("\0")) {
            int tab = entry.indexOf('\t');
            IO.require(tab > 0);
            String metadata = entry.substring(0, tab);
            String path = entry.substring(tab + 1);
            IO.require(metadata.matches("H 100(644|755) [0-9a-f]+ 0"));
            IO.require(!path.equals("target") && !path.startsWith("target/")
                    && !path.equals(".mvn") && !path.startsWith(".mvn/")
                    && !path.equals(".evidenceflow") && !path.startsWith(".evidenceflow/"));
            if (Set.of("pom.xml", "ef-suite.json", ".gitignore").contains(path)) required.add(path);
        }
        IO.require(required.size() == 3);
        IO.require(Files.notExists(root.resolve(".mvn"), LinkOption.NOFOLLOW_LINKS));
        IO.require(!pair.second().isBlank());
    }

    private record Pair<A,B>(A first, B second) {}

    private static <A,B> Pair<A,B> parallel(Callable<A> first, Callable<B> second)
            throws IOException, InterruptedException {
        var a = new FutureTask<>(first);
        var b = new FutureTask<>(second);
        Thread.startVirtualThread(a);
        Thread.startVirtualThread(b);
        try {
            return new Pair<>(a.get(), b.get());
        } catch (ExecutionException e) {
            a.cancel(true);
            b.cancel(true);
            throw failure(e);
        }
    }

    private static IOException failure(ExecutionException e) throws InterruptedException {
        Throwable cause = e.getCause();
        if (cause instanceof IOException io) return io;
        if (cause instanceof InterruptedException interrupted) throw interrupted;
        if (cause instanceof RuntimeException runtime) throw runtime;
        return new IOException("Git observation failed", cause);
    }
}
