# Toolchain readiness · 22 December 2026

**No usable Java or Maven installation was found.** This is negative evidence from targeted checks, not proof that no portable copy exists. There is no verified path or version to report for either tool. The machine is 64-bit Windows. Git 2.56.1.windows.2 works.

| Read-only check | Result |
| --- | --- |
| JAVA_HOME, MAVEN_HOME, M2_HOME | All unset at process, user and machine scopes. |
| Current and persisted PATH | Inspected all 15 process entries, nine machine entries and four user entries in account context. No relevant executable found. The sandbox saw only one user entry. Raw paths remain private. |
| Get-Command -All and where.exe | java, javac and mvn each unresolved. Each where.exe call returned 1. |
| Typical locations | Checked relevant names at system drive root, both Program Files trees, Java, Adoptium, Microsoft, Amazon, Oracle, Apache, JetBrains, local Programs, tools/dev roots, Chocolatey, Scoop, WinGet, .jdks, SDKMAN candidates, Maven Wrapper cache and VS Code extensions. No matching JDK or Maven executable surfaced. No recursive personal directory search. |
| Windows registry | No matching visible JavaSoft or Adoptium registration or matching installed-app display names. Account check saw 31 native and 178 alternate-view machine uninstall records and four user records. Initial sandbox view saw zero user records, prompting the account check. |
| Workspace | No mvnw, mvnw.cmd, wrapper JAR or maven-wrapper.properties found, including subdirectories. |

## Recommendation pending approval

1. Confirm Windows CPU architecture, then select the latest maintained **Eclipse Temurin JDK 21** Windows archive for that architecture, including javac. Use the [official releases](https://adoptium.net/temurin/releases/?version=21) and [archive verification guidance](https://adoptium.net/installation/archives/). Compare SHA-256 before extraction and verify the release signature against the publisher key where possible. Stop on mismatch or untrusted origin.
2. Obtain the stable Maven 3 binary ZIP from [Apache Maven](https://maven.apache.org/download.cgi). Verify its published SHA-512 and release signature using authenticated Apache keys. Prefer a versioned user-owned tools folder outside source control. Avoid administrator installs and persistent PATH edits. After approval, scope JAVA_HOME and PATH to the build process only. Verify java -version, javac -version and the fully qualified mvn.cmd -v against the intended JDK.
3. Once Build is authorized, use that verified Maven once to generate the [Apache Maven Wrapper](https://maven.apache.org/tools/wrapper/) in only-script mode with pinned plugin and Maven versions. Review scripts and HTTPS distribution URL. Pin distributionSha256Sum from the verified archive bytes. Verify checksum enforcement for the chosen scripts. If unavailable, use the verified Maven directly. The wrapper still requires the JDK and an initial distribution cache.
4. Check mvnw.cmd -v, pin plugin and JUnit versions, populate the dependency cache with an approved online build and rehearse an offline build. Record release sources, hashes and resolved versions. A cold cache cannot support an offline demonstration. Do not use a random wrapper copied from another repository.

**Tradeoff.** Direct Maven avoids the wrapper bootstrap and works as a fallback. The wrapper keeps the expected version alongside the project and avoids a global Maven prerequisite for subsequent users. Neither tool authenticates arbitrary project build scripts. Only run owner-reviewed repositories.

No installation, download of development tools, wrapper generation, environment mutation, Docker startup or PostgreSQL provisioning took place. Approval for Build and approval for setup are separate.
