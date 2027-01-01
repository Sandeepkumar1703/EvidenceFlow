
package verigate;

import java.io.IOException;
import java.util.*;

import static verigate.IO.*;
import static verigate.Decision.Verdict.*;

// Separate stdin-only entry point.
// No checkout, filesystem store, tools or network.
public final class Upload {

    record FilePart(
            String name,
            String base64
    ) {}

    record Request(
            String project,
            String repository,
            String branch,
            String target,
            List<String> required,
            String manifest,
            List<FilePart> files
    ) {}

    record Claim(
            int version,
            String repository,
            String branch,
            String commit,
            int exit,
            List<Reports.Artifact> reports
    ) {}

    record Result(
            String project,
            String repository,
            String branch,
            String target,
            String tested,
            String manifestSha256,
            List<String> required,
            List<String> observed,
            String verdict,
            String gate,
            String provenance,
            String action,
            Map<Decision.Verdict, SortedSet<String>> findings,
            UploadSummary summary
    ) {}

    static Result review(byte[] input) throws IOException {

        var q = mapped(input, Request.class);

        // Validate project name.
        require(q.project.matches(
                "[A-Za-z0-9][A-Za-z0-9 ._-]{0,79}"
        ));

        // Accept only supported GitHub repository URLs.
        require(
                q.repository.matches(
                        "https://github\\.com/"
                        + "[A-Za-z0-9][A-Za-z0-9-]{0,38}/"
                        + "[A-Za-z0-9_-][A-Za-z0-9._-]{0,99}"
                )
                && !q.repository.endsWith(".git")
        );

        // Validate branch name.
        require(
                q.branch.matches(
                        "[A-Za-z0-9_][A-Za-z0-9._/-]{0,127}"
                )
                && !q.branch.contains("..")
        );

        for (String segment : q.branch.split("/", -1)) {

            require(
                    !segment.isEmpty()
                    && !segment.startsWith(".")
                    && !segment.endsWith(".lock")
                    && !segment.endsWith(".")
            );
        }

        // Require an exact Git revision.
        require(q.target.matches("[0-9a-f]{40}"));

        // Upload-specific test identity validation.
        var required =
                UploadIdentity.validateRequired(q.required);

        // Counts remain unavailable until evidence
        // integrity and report parsing succeed.
        var summary = UploadSummary.unavailable(required);
        List<String> observed = null;

        // Decode and validate the evidence manifest.
        byte[] manifest =
                Base64.getDecoder().decode(q.manifest);

        require(manifest.length <= 16384);

        var claim = mapped(manifest, Claim.class);

        require(
                claim.version == 1
                && claim.commit.matches("[0-9a-f]{40}")
                && claim.exit >= 0
                && claim.exit <= 255
        );

        // Enforce report inventory limits.
        require(
                !claim.reports.isEmpty()
                && claim.reports.size() <= 16
                && q.files.size() <= 16
        );

        var expected =
                new HashMap<String, Reports.Artifact>();

        var names =
                new TreeSet<String>(
                        String.CASE_INSENSITIVE_ORDER
                );

        for (var a : claim.reports) {

            Reports.validatePath(a.path());

            require(
                    names.add(a.path())
                    && a.bytes() > 0
                    && a.bytes() <= 262144
                    && a.sha256().matches("[a-f0-9]{64}")
            );

            expected.put(a.path(), a);
        }

        var d = new Decision();

        // Verify repository and branch consistency.
        if (!q.repository.equals(claim.repository)
                || !q.branch.equals(claim.branch)) {

            d.add(
                    CONFLICTING_EVIDENCE,
                    "REPOSITORY_OR_BRANCH_MISMATCH"
            );
        }

        // Verify exact revision consistency.
        if (!q.target.equals(claim.commit)) {

            d.add(STALE, "REVISION_MISMATCH");
        }

        var content = new ArrayList<byte[]>();

        var seen = new HashMap<String, String>();

        int total = 0;

        // Verify uploaded report inventory and hashes.
        for (var file : q.files) {

            String path = "reports/" + file.name;

            Reports.validatePath(path);

            byte[] xml =
                    Base64.getDecoder().decode(file.base64);

            total += xml.length;

            require(
                    xml.length > 0
                    && xml.length <= 262144
                    && total <= 524288
            );

            String digest = sha(xml);

            String prior =
                    seen.putIfAbsent(path, digest);

            if (prior != null) {

                if (prior.equals(digest)) {

                    d.add(
                            INVALID_EVIDENCE,
                            "DUPLICATE_FILE"
                    );

                } else {

                    d.add(
                            CONFLICTING_EVIDENCE,
                            "CONFLICTING_FILE"
                    );
                }

            } else if (
                    !new Reports.Artifact(
                            path,
                            xml.length,
                            digest
                    ).equals(expected.remove(path))
            ) {

                d.add(
                        INTEGRITY_FAILURE,
                        "UNLISTED_OR_CHANGED_FILE"
                );
            }

            content.add(xml);
        }

        // Missing reports must block verification.
        if (!expected.isEmpty()) {

            d.add(INTEGRITY_FAILURE, "MISSING_FILE");
        }

        // Parse reports only after integrity checks.
        if (d.findings().isEmpty()) {

            var results = Reports.parseUpload(content);

            require(
                    results.executed().size()
                    + results.skipped().size()
                    <= 100
            );

            // Calculate actual observed outcomes.
            summary = UploadSummary.from(
                    required,
                    results
            );
            observed = java.util.stream.Stream.concat(
                    results.executed().stream(), results.skipped().stream()
            ).sorted().toList();

            // Uploaded evidence has no optional test policy.
            d.outcomes(
                    required,
                    List.of(),
                    results,
                    claim.exit
            );
        }

        // Provide a verdict-specific next action.
        String action = switch (d.primary()) {

            case PASS ->
                    "Files agree. Obtain independent proof "
                    + "of CI execution before release.";

            case STALE ->
                    "Generate reports from the requested commit.";

            case FAILED ->
                    "Fix the failing tests or runner "
                    + "and rerun the suite.";

            case INCOMPLETE ->
                    "Check the complete test list and run "
                    + "every required test without skips.";

            default ->
                    "Select the complete, unchanged bundle "
                    + "from one run of this repository and branch.";
        };

        // Uploaded reports cannot independently establish
        // trusted execution. The gate always remains BLOCK.
        return new Result(
                q.project,
                q.repository,
                q.branch,
                q.target,
                claim.commit,
                sha(manifest),
                required,
                observed,
                d.primary() == PASS
                        ? "CONSISTENT"
                        : d.primary().name(),
                "BLOCK",
                "UNAUTHENTICATED_UPLOAD",
                action,
                d.findings(),
                summary
        );
    }

    public static void main(String[] args) throws IOException {

        try {

            System.out.write(
                    encode(
                            review(
                                    System.in.readNBytes(MIB + 1)
                            )
                    )
            );

            System.out.flush();

        } catch (
                IllegalArgumentException
                | NullPointerException ex
        ) {

            System.exit(2);
        }
    }
}
