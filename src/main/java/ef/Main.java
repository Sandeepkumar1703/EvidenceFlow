package ef;

import java.io.PrintStream;
import java.util.Set;

public final class Main {
    private static final String USAGE = "ef init|run|verify|gate [--json]";
    private static final Set<String> COMMANDS = Set.of("init", "run", "verify", "gate");

    public static void main(String[] args) {
        System.exit(execute(args, System.out, System.err));
    }

    static int execute(String[] args, PrintStream out, PrintStream err) {
        if (args.length == 1 && args[0].equals("--help")) {
            out.println(USAGE);
            return 0;
        }
        if (args.length < 1 || args.length > 2 || !COMMANDS.contains(args[0])
                || args.length == 2 && !args[1].equals("--json")) {
            err.println(USAGE);
            return 2;
        }
        boolean json = args.length == 2;
        out.println(json ? "{\"verdict\":\"UNAVAILABLE\",\"gate\":\"BLOCK\"}" : "UNAVAILABLE BLOCK");
        return 3;
    }
}
