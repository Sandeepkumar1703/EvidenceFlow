
package verigate;

import java.util.*;
import java.util.regex.Pattern;

import static verigate.IO.require;

final class UploadIdentity {

    private static final String NAME =
            "[A-Za-z_$][A-Za-z0-9_$]*";

    private static final Pattern CASE = Pattern.compile(
            "(" + NAME + "(?:\\." + NAME + ")*#" + NAME + ")"
            + "(?:\\((String|int)\\)"
            + "(?:\\[([1-9][0-9]{0,3}|10000)\\])?)?"
    );

    private UploadIdentity() {
    }

    static void validateCase(
            String id,
            Map<String, String> kinds
    ) {
        require(id != null && id.length() <= 256);

        var match = CASE.matcher(id);

        require(match.matches());

        String base = match.group(1);
        String signature = match.group(2);
        String index = match.group(3);

        String kind;

        if (signature == null) {
            kind = "plain";
        } else if (index == null) {
            kind = signature + ":aggregate";
        } else {
            kind = signature + ":indexed";
        }

        String previous = kinds.putIfAbsent(base, kind);

        require(previous == null || previous.equals(kind));
    }

    static boolean isAggregate(String id) {
        var match = CASE.matcher(id);

        return match.matches()
                && match.group(2) != null
                && match.group(3) == null;
    }

    static List<String> validateRequired(List<String> ids) {

        require(ids != null
                && !ids.isEmpty()
                && ids.size() <= 100);

        var kinds = new HashMap<String, String>();
        var seen = new TreeSet<String>();

        for (String id : ids) {
            validateCase(id, kinds);
            require(seen.add(id));
        }

        return List.copyOf(seen);
    }
}
