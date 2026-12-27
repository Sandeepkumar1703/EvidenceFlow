# Candidate dependencies and license evidence

**Basis:** the local `pom.xml`, candidate JAR contents, and Maven POMs already present in the approved offline cache. This is an inventory of available metadata, not a legal conclusion or complete license audit.

## Runtime artifacts in the shaded JAR

| Artifact | Version | Local license evidence |
|---|---:|---|
| `com.fasterxml.jackson.core:jackson-databind` | 2.19.4 | Cached POM declares Apache License 2.0. |
| `com.fasterxml.jackson.core:jackson-annotations` | 2.19.4 | Cached POM declares Apache License 2.0. |
| `com.fasterxml.jackson.core:jackson-core` | 2.19.4 | Cached POM declares Apache License 2.0. |
| `com.fasterxml.jackson.dataformat:jackson-dataformat-yaml` | 2.19.4 | Cached POM has no explicit license element; candidate contains an Apache 2.0 `META-INF/LICENSE` and Jackson `META-INF/NOTICE`. Verify the module-specific notice before redistribution. |
| `com.networknt:json-schema-validator` | 1.5.9 | Cached POM declares Apache License 2.0. |
| `com.ethlo.time:itu` | 1.14.0 | Cached POM declares Apache License 2.0. |
| `org.yaml:snakeyaml` | 2.4 | Cached POM declares Apache License 2.0. |
| `org.slf4j:slf4j-api` | 2.0.17 | Cached POM omits a license element; candidate `META-INF/LICENSE.txt` contains the QoS.ch permission notice associated with the SLF4J artifacts. |
| `org.slf4j:slf4j-nop` | 2.0.17 | Runtime no-op provider; same embedded QoS.ch notice and POM license-field limitation as SLF4J API. |

The test-scope `org.junit.jupiter:junit-jupiter:5.13.4` is not in the runtime JAR; its cached POM declares Eclipse Public License 2.0. The project does not contain a `LICENSE` file and has not selected a license for its own source. Do not infer one from dependency licenses.

Maven Shade reports overlapping `META-INF/LICENSE.txt`, `META-INF/LICENSE`, `META-INF/NOTICE`, manifests and module metadata. The current JAR has one entry for each overlapping path. Before any external distribution, reconcile all required third-party notices and determine the project's own licensing with the owner. No license grant is made here.

## Build/plugin pins and security review

Direct dependency versions and Maven plugin versions are pinned in the POM; Maven Wrapper 3.3.4 selects Maven 3.10.3 and distribution SHA-256 `2de8fb0ea3128cf57d070602a2aa05821647943e1e09bd36f29eb1f7b2bd935d`. The final shaded JAR contains the nine runtime artifacts above. JUnit is test-only.

The local environment did not provide an approved offline CVE scanner or a complete current advisory database. No network dependency scan, SBOM license plugin run or current vulnerability claim is made. A fresh online advisory scan and full license/notice review require separate authorized tooling and review. The N4/N6/N7 and race limitations remain unchanged by dependency inventory.
