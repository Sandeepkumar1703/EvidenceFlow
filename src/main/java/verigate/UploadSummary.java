
package verigate;

import java.util.*;

record UploadSummary(
        int required,
        Integer observed,
        Integer executed,
        Integer passed,
        Integer failed,
        Integer errors,
        Integer skipped,
        Integer missing,
        Integer undeclared,
        Integer requiredExecuted,
        Integer requiredSkipped,
        Integer coverageBasisPoints
) {

    static UploadSummary unavailable(
            List<String> required
    ) {

        return new UploadSummary(
                required.size(),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }

    static UploadSummary from(
            List<String> required,
            Results results
    ) {

        Objects.requireNonNull(required);
        Objects.requireNonNull(results);

        IO.require(!required.isEmpty());

        var requiredIds = new HashSet<>(required);

        IO.require(
                requiredIds.size() == required.size()
        );

        var executedIds = new HashSet<>(
                results.executed()
        );

        var skippedIds = new HashSet<>(
                results.skipped()
        );

        var observedIds = new HashSet<>(executedIds);

        observedIds.addAll(skippedIds);

        int missing = 0;

        int undeclared = 0;

        int requiredExecuted = 0;

        int requiredSkipped = 0;

        for (String id : requiredIds) {

            if (!observedIds.contains(id)) {
                missing++;
            }

            if (executedIds.contains(id)) {
                requiredExecuted++;
            }

            if (skippedIds.contains(id)) {
                requiredSkipped++;
            }
        }

        for (String id : observedIds) {

            if (!requiredIds.contains(id)) {
                undeclared++;
            }
        }

        // 10000 basis points represents 100.00%.
        // Integer arithmetic keeps the JSON format deterministic.
        int coverageBasisPoints = (int) (
                (requiredExecuted * 10000L
                        + requiredIds.size() / 2L)
                        / requiredIds.size()
        );

        return new UploadSummary(
                requiredIds.size(),
                observedIds.size(),
                results.executed().size(),
                results.passed().size(),
                results.failed().size(),
                results.errors().size(),
                results.skipped().size(),
                missing,
                undeclared,
                requiredExecuted,
                requiredSkipped,
                coverageBasisPoints
        );
    }
}
