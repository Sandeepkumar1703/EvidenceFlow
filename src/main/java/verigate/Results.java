package verigate;

import java.util.*;

record Results(List<String> executed, List<String> passed, List<String> failed,
               List<String> errors, List<String> skipped) {
    Results {
        Set<String> all = new TreeSet<>();
        for (var group : List.of(passed, failed, errors)) {
            IO.require(group.equals(group.stream().sorted().toList()));
            for (var id : group) IO.require(all.add(id));
        }
        IO.require(executed.equals(List.copyOf(all)));
        for (var id : skipped) IO.require(all.add(id));
        IO.require(skipped.equals(skipped.stream().sorted().toList()) && all.size() <= 10000);
    }
}
