package ef;

import java.io.*;
import java.nio.file.*;
import java.util.*;

import static ef.IO.*;

record Policy(String requirementId, String requirementVersion, String suiteId,
              List<String> required, List<String> optional, String optionalPolicy) {
    static final String ID = "[A-Za-z0-9][A-Za-z0-9_.-]{0,79}";
    static final String CASE = "[A-Za-z_$][A-Za-z0-9_$]*(\\.[A-Za-z_$][A-Za-z0-9_$]*)*#[A-Za-z_$][A-Za-z0-9_$]*";

    Policy {
        for (String id : List.of(requirementId, requirementVersion, suiteId)) require(id.matches(ID));
        require(!required.isEmpty() && required.size() + optional.size() <= 10000);
        var seen = new HashSet<String>();
        for (var group : List.of(required, optional)) {
            require(group.equals(group.stream().sorted().toList()));
            for (String id : group) require(id.length() <= 256 && id.matches(CASE) && seen.add(id));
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
