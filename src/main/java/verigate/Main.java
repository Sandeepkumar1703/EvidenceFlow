package verigate;

import java.io.PrintStream;
import java.util.*;

public final class Main {
    private static final String USAGE = "ef init|run|verify|gate | history [--limit N] | import DIR | export FILE [--json]";
    private static final Set<String> COMMANDS = Set.of("init", "run", "verify", "gate", "history", "import", "export");

    public static void main(String[] args) {
        long uptime = Boolean.getBoolean("ef.profile")
                ? java.lang.management.ManagementFactory.getRuntimeMXBean().getUptime() : 0;
        int exit = execute(args, System.out, System.err);
        Profile.report(uptime);
        System.exit(exit);
    }

    static int execute(String[] args, PrintStream out, PrintStream err) {
        var words = new ArrayList<>(Arrays.asList(args));
        boolean json = words.remove("--json");
        String op = words.isEmpty() ? "" : words.removeFirst();
        if (op.equals("--help") && words.isEmpty() || COMMANDS.contains(op) && words.equals(List.of("--help"))) {
            out.println(json ? "{\"usage\":\"" + USAGE + "\"}" : USAGE);
            return 0;
        }
        int limit = 20;
        if (op.equals("history") && words.size() == 2 && words.getFirst().equals("--limit")
                && words.getLast().matches("[1-9][0-9]?|100")) {
            limit = Integer.parseInt(words.getLast());
            words.clear();
        }
        boolean parameter = op.equals("import") || op.equals("export");
        if (!COMMANDS.contains(op) || words.size() != (parameter ? 1 : 0)
                || parameter && (words.getFirst().isBlank() || words.getFirst().startsWith("-"))) {
            err.println(USAGE);
            return 2;
        }
        // Initialize the streaming factory while Git starts. JVM class initialization
        // blocks the first IO user until the same strict parser is ready.
        Thread.ofPlatform().daemon().name("ef-json").start(() -> {
            long startup = Profile.start();
            IO.factory();
            Profile.stop("cli", startup);
        });
        var engine = new Engine();
        int code = engine.execute(java.nio.file.Path.of("").toAbsolutePath(), op, parameter ? words.getFirst() : null, limit);
        try {
            long begin = Profile.start();
            out.println(engine.render(json));
            Profile.stop("serialize", begin);
            return out.checkError() ? 3 : code;
        } catch (java.io.IOException e) {
            err.println("Output unavailable");
            return 3;
        }
    }
}
