package verigate;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;

import static verigate.IO.*;

record Policy(String requirementId, String requirementVersion, String suiteId,
              List<String> required, List<String> optional, String optionalPolicy) {
    static final String ID = "[A-Za-z0-9][A-Za-z0-9_.-]{0,79}";
    // Surefire's indexed String invocations are distinct from ordinary methods.
    private static final String NAME = "[A-Za-z_$][A-Za-z0-9_$]*";
    private static final Pattern CASE = Pattern.compile(
            "(" + NAME + "(?:\\." + NAME + ")*#" + NAME + ")(?:\\(String\\)\\[([1-9][0-9]{0,3}|10000)\\])?");

    static void validateCase(String id, Map<String,Boolean> kinds) {
        require(id.length() <= 256);
        var match = CASE.matcher(id);
        require(match.matches());
        boolean indexed = match.group(2) != null;
        Boolean previous = kinds.putIfAbsent(match.group(1), indexed);
        require(previous == null || previous == indexed);
    }

    Policy {
        for (String id : List.of(requirementId, requirementVersion, suiteId)) require(id.matches(ID));
        require(!required.isEmpty() && required.size() + optional.size() <= 10000);
        var seen = new HashSet<String>();
        var kinds = new HashMap<String,Boolean>();
        for (var group : List.of(required, optional)) {
            require(group.equals(group.stream().sorted().toList()));
            for (String id : group) {
                validateCase(id, kinds);
                require(seen.add(id));
            }
        }
        require(optionalPolicy.equals("allow-absent-or-skipped")
                || optionalPolicy.equals("none") && optional.isEmpty());
        required = List.copyOf(required);
        optional = List.copyOf(optional);
    }

    record Declaration(Policy suite, List<String> command) {}
    record Inputs(Policy suite, String policySha256, String buildSha256) {}

    static Inputs inputs(Path root) throws IOException {
        byte[] bytes = read(root.resolve("ef-suite.json"), MIB);
        Declaration d = decode(bytes, Declaration.class);
        require(d.command.equals(COMMAND));
        var pom = read(root.resolve("pom.xml"), MIB);
        return new Inputs(d.suite, sha(bytes), fingerprint(Map.of("pom.xml", pom)));
    }

    static final List<String> COMMAND = List.of("mvn", "-o", "-B", "-DfailIfNoTests=true", "test");
}
