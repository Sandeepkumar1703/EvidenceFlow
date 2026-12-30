# Stage 03 · implementation notes

## Toolchain

Provisioning target is Windows x64. Download archives over HTTPS and verify before extraction. No global PATH or installed service is required. The working directory below is the repository root.

| Tool | Official source | Verification |
| --- | --- | --- |
| Temurin JDK 21.0.13.1+2 | [OpenJDK x64 ZIP](https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/OpenJDK21U-jdk_x64_windows_hotspot_21.0.13.1_2.zip) from the [Adoptium API](https://api.adoptium.net/v3/assets/latest/21/hotspot?architecture=x64&image_type=jdk&os=windows&vendor=eclipse) | Compare .sha256.txt and API checksum. Verify .sig using the [Adoptium key](https://packages.adoptium.net/artifactory/api/gpg/key/public) and [published fingerprint](https://adoptium.net/en-GB/installation/gpg-verification). |
| Maven 3.10.3 | [Apache binary ZIP](https://dlcdn.apache.org/maven/maven-3/3.10.3/binaries/apache-maven-3.10.3-bin.zip) | Check [SHA-512](https://downloads.apache.org/maven/maven-3/3.10.3/binaries/apache-maven-3.10.3-bin.zip.sha512) and [signature](https://downloads.apache.org/maven/maven-3/3.10.3/binaries/apache-maven-3.10.3-bin.zip.asc) using [Maven KEYS](https://downloads.apache.org/maven/KEYS). |

Extract the two verified ZIPs into .evidenceflow/tools under the checkout, preserving their top-level folders. Call the initializer in a dedicated Windows Command Prompt. The changes last until that shell exits.

```bat
call scripts\use-toolchain.cmd
java -version
javac -version
mvn -version
git --version
.\mvnw.cmd -v
.\mvnw.cmd -B verify
.\mvnw.cmd -o -B verify
ef --help
```

The first online invocation populates the pinned wrapper and a dedicated local repository. The wrapper is generated with the [Apache Wrapper plugin](https://maven.apache.org/tools/wrapper/maven-wrapper-plugin/wrapper-mojo.html) in only-script mode. The distribution SHA-256 pin is computed from the signature-verified Maven ZIP. Use a trusted project directory. A cached distribution is not continuously authenticated.

The Maven project targets Java 21 with JUnit Jupiter, Surefire zero-test failure and JaCoCo. Jackson provides strict JSON parsing and networknt supplies draft-07 validation. SLF4J's no-op provider keeps library diagnostics off the CLI output. Packaging uses a single executable JAR.

## Foundation

Run ef --help for accepted commands. Invalid arguments return 2. Gate exit 0 means policy satisfied, 1 means blocked, 3 means operational failure. The CLI implements the [ten planned verdicts](../02-plan/decisions.md). Use --json after any of the four commands for structured results.

Verified Temurin SHA-256 bbebea1469996b276683c9299c227b294f85c847039c82633218186a4ad4fbf2 and valid signature with published fingerprint 3B04D753C9050D9A5D343F39843C48A565F8F04B. Verified Maven SHA-512 008350813d96c3c8acfb9aab794f4ee6604d6834a48b313201a4dbd37836b65b1a116dd1f70a6352155fd9cde0296574beb00ee74e9d3484ecd233932d298fe9 and valid signature with fingerprint 88BE34F94BDB2B5357044E2E3A387D43964143E3. Keys came from the publishers over HTTPS. GPG reported no personal trust certification. No owner trust was assigned.

## Operating the CLI

Work in the root of a dedicated, reviewed Git fixture. For native application verification use a dedicated clean checkout of the exact application revision, separate from development and tool storage. The [experiment](experiment.md) includes the required pom.xml, ef-suite.json, source, tests and ignore conventions. Use a single module with simple JUnit methods or the exact indexed single-String form described in the [native validation](../07-ship/native-validation.md). Sort IDs by exact case. Keep the store and target output ignored. Commit the declaration and all inputs before initializing.

| Command | Behavior |
| --- | --- |
| ef init | Bind the clean root to a local UUID and the reviewed build fingerprint. Existing registration must match. Supply the declaration yourself. |
| ef run | Authorize execution of the current trusted project. Persist START, use a detached checkout, run tests offline, preserve observations and decide. |
| ef import DIR | Check an imported manifest and reports. Identical local replay is unchanged; external claims remain quarantined. |
| ef verify | Recompute eligibility against the present checkout and retained bytes, without Maven execution. |
| ef history | List newest attempts first with verification and integrity labels. Imported claims have no execution authority. |
| ef gate | Same verification semantics for a candidate. Exit 0 is only a passing test gate. |
| ef export FILE | Write an allowlisted redacted summary under the ignored export directory. It contains a revision-bound manual-review template and never approves release. |

Inspect .evidenceflow/attempts locally for numbered history. Do not publish this directory. A changed build fingerprint blocks use of this registration. Review and use a fresh clone and registration for a different build profile. Preserve old history. A cleanup note indicates a retained worktree needing manual inspection. No force removal or automatic history repair. Export is test-gate evidence only; the owner must complete and review the exact requirement version, candidate SHA, run ID and policy digest tuple before release readiness.

## Build decision records

- **ADR 07 · trusted runner.** The project itself uses Wrapper 3.3.4. The fixture uses the approved direct Maven profile to avoid executing project-supplied batch files. Launch the verified Maven distribution via its Classworlds entry point with separate Java arguments. The manifest records logical Maven arguments. The private command.json contains the exact native vector. Check the toolchain files with a composite digest and the reviewed POM with a length-prefixed build digest. The versioned policy pins the logical command. A fresh worktree must agree with the source declaration and POM. The CLI expects a dedicated, reviewed POM and rejects .mvn configuration except the exact pinned, tracked wrapper metadata. It does not statically analyze every Maven profile or guarantee immutable transitive dependencies.
- **ADR 08 · event layout.** Each attempt has an exclusive numbered directory, immutable START and one terminal record, or a blocking unfinished START. The store uses a single writer lock and same-directory atomic moves. Check sealed START digests before revision selection. Compare the execution receipt to manifest facts, recompute the inventory before parsing XML and derive results again. Optional session aliases are not emitted by the local collector. External imports are quarantined and deeply revalidated on restart; exact local replay does not allocate another attempt. Exported manual review remains separate from test eligibility.
- **ADR 09 · boundaries.** A local store is trusted against accidental drift, not an adversarial administrator. No signatures protect run records. Local Git configuration, project plugins and test code must be trusted. Offline Maven cannot prevent arbitrary test code from using the network. Pre/post snapshots miss transient edits. Filesystem checks cannot exclude every concurrent replacement or Windows reparse-point race. An interrupted write may require manual inspection. The runner timeout is 120 seconds, Git operations 20 seconds each, with bounded streams. Treat process-tree cleanup as best effort.

## Current limitations

The tested platform is Windows x64 with the portable versions above. Use the same account for setup, cache population and execution. Prefer a new shell for the initializer. The development machine's PowerShell execution policy was left unchanged. The CLI does not create policy templates. External evidence is never execution authority; local history and claims are not signed against a privileged local administrator. The 100-case verification measurement is close to the 2-second ceiling and depends on a warm local cache and filesystem. See the [experiment report](experiment.md) for measured samples and remaining acceptance gaps.
