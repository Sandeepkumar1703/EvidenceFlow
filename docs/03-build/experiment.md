# Parcel-fee experiment · 23 December 2026 IST

The CLI rejected A's pass on B, detected the intended current failure on C and required fresh evidence for D. This is a local, four-case demonstration. It does not certify production releases.

The fixture has its own Git repository under the ignored .evidenceflow/parcel-demo directory. The six tracked files contain only the fixture. The engine used here is the working source recorded in 7cc2c943b905322c40003cdc650e362aadb20b90. Its archived executable SHA-256 is 954a0f670fc36c2b7e76bf75b7c2a3402407cbe6bfd3d0efe8dbafa7ef658a7b. A subsequent check of routing metadata is separate from the original execution. No fixture results were edited.

## Observations

| Step | Commit time IST | Actual full SHA | Before run | Fresh verdict | Passed / failed / errors / skipped | Maven / CLI run / gate exits |
| --- | --- | --- | --- | --- | --- | --- |
| A | 02:11:48 | `7c6e434409c715cdb750315439130ad8642cd455` | MISSING (1) | PASS | 4 / 0 / 0 / 0 | 0 / 0 / 0 |
| B | 02:12:32 | `09cabb06aad7ebc04dea88a9c9dca3a528aa0d36` | STALE (1) | PASS | 4 / 0 / 0 / 0 | 0 / 0 / 0 |
| C | 02:12:57 | `65473c7a10a3880fba030d89b223ec67a744a9d2` | STALE (1) | FAILED | 3 / 1 / 0 / 0 | 1 / 1 / 1 |
| D | 02:13:22 | `eb32437b96087f350c153d8acbae716bf6194e85` | STALE (1) | PASS | 4 / 0 / 0 / 0 | 0 / 0 / 0 |

All four executions retained source and detached runner HEAD and clean observations before and after. Each runner used Temurin 21.0.13.1+2, Apache Maven 3.10.3, JUnit Jupiter 5.13.4 and Surefire 3.5.4. The command profile was `mvn -o -B -DfailIfNoTests=true test`. The CLI launches the Maven Classworlds main class directly with a structured vector and private local cache. The actual native argument vector is retained privately per attempt. CLI requests used the packaged Java entry point with a 256 MiB heap limit, equivalent to the ef shim. Maven offline mode was enabled. No OS-wide network change was made.

| Step | Runner start UTC | Runner end UTC | Runner elapsed ms | CLI run ms | Gate ms |
| --- | --- | --- | ---: | ---: | ---: |
| A | 2026-12-22T20:41:56.903838300Z | 2026-12-22T20:42:07.169011500Z | 10261 | 15385 | 2493 |
| B | 2026-12-22T20:42:40.043487600Z | 2026-12-22T20:42:52.513861800Z | 12456 | 18185 | 2592 |
| C | 2026-12-22T20:43:03.937686600Z | 2026-12-22T20:43:15.796458700Z | 11847 | 17209 | 3309 |
| D | 2026-12-22T20:43:28.665053500Z | 2026-12-22T20:43:39.479110100Z | 10815 | 15338 | 2338 |

After `ef init --json`, each precheck preceded the new execution. The after check was a separate CLI process. Times here include the UTC offset.

| Step | Precheck invocation | Precheck start | Post-run ef gate --json start |
| --- | --- | --- | --- |
| A | ef verify --json | 2026-12-23T02:11:52.6364822+05:30 | 2026-12-23T02:12:10.2687338+05:30 |
| B | ef gate --json | 2026-12-23T02:12:32.2353668+05:30 | 2026-12-23T02:12:54.0851146+05:30 |
| C | ef gate --json | 2026-12-23T02:12:57.6391112+05:30 | 2026-12-23T02:13:18.0214780+05:30 |
| D | ef gate --json | 2026-12-23T02:13:22.5993651+05:30 | 2026-12-23T02:13:41.1620273+05:30 |

C changed the 1,000 gram threshold from inclusive to exclusive. Surefire recorded exactly one failure in parcel.FeeTest#boundary. The assertion expected 500 and received 800. Negative, below and above passed. The source correction restored the B behavior on a new D commit. The stale check on D demonstrates that identical file content alone did not qualify the new revision.

## Independent digest check

Each private attempt includes start.json, end.json, command.json, process.json, bounded logs, manifest.json and reports/TEST-parcel.FeeTest.xml. PowerShell Get-FileHash recomputed all eight digests, matching the inventory entries and external completion records.

| Step | XML SHA-256 | Manifest SHA-256 |
| --- | --- | --- |
| A | `026b82276b506a88493af035653fc55d0c881fc756bce8734ef0e96a80ada509` | `dbea64e1cb0b1ca25e13dc47f972543be31fb2cf0097b273463b15d170b113a4` |
| B | `4a91efc61eb727f555f3f51690af946d51a4e1cffb81ecdbcb180903798129ad` | `0a4d5bf24514219bb0971ae7a2c37cdf83939de76dbafd68bf829f33ddd558af` |
| C | `b96de26221c32d79c974a9f923a6c14d921f3cd251d75f29ddfd63252ab50666` | `2cbabb6dde658b50c04617685548d86644e7e333c6dd09f8e5e40ae51e3d0c56` |
| D | `b92067a3091f4a587d5bdca18ef774f57a84adcac5afc8fbefff9d8c4f928ae7` | `1b51f2364469e6c75def96ca6e29a8be53d0b8a74fb888499a54a4751a30688c` |

Report XML can include environment properties and machine paths. Keep it private. Times, IDs and report hashes will differ across runs.

## Repeat safely

Use the [verified setup](README.md). Do not run a build from an unreviewed project. To replay locally without changing the original evidence, clone only the local fixture into a new directory, with no hardlinks. Use a dedicated Command Prompt from the project root. Review the checkout before authorizing each execution. Never push the replay clone.

```bat
call scripts\use-toolchain.cmd
git clone --no-hardlinks .evidenceflow\parcel-demo .evidenceflow\replay
cd .evidenceflow\replay
git switch --detach 7c6e434409c715cdb750315439130ad8642cd455
ef init --json
ef verify --json
ef run --json
ef gate --json
```

For each remaining full SHA above in B, C, D order, use `git switch --detach SHA`, confirm `git status --porcelain` is empty and run `ef gate --json`, then `ef run --json`, then `ef gate --json`. Expect exit 1 on stale prechecks and on C's execution and gate. Do not make the next transition until the current outcome matches the observed table or the discrepancy is documented.

## Reconstructing the fixture without the local repository

Use a new repository with a main branch. Place target/ and .evidenceflow/ on separate lines in .gitignore, and * text=auto eol=lf in .gitattributes. Create these four files for A.

### pom.xml

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <groupId>local.experiment</groupId>
  <artifactId>parcel</artifactId>
  <version>1.0.0</version>
  <properties>
    <maven.compiler.release>21</maven.compiler.release>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
  </properties>
  <dependencies>
    <dependency>
      <groupId>org.junit.jupiter</groupId>
      <artifactId>junit-jupiter</artifactId>
      <version>5.13.4</version>
      <scope>test</scope>
    </dependency>
  </dependencies>
  <build>
    <plugins>
      <plugin>
        <artifactId>maven-resources-plugin</artifactId>
        <version>3.3.1</version>
      </plugin>
      <plugin>
        <artifactId>maven-compiler-plugin</artifactId>
        <version>3.14.1</version>
      </plugin>
      <plugin>
        <artifactId>maven-surefire-plugin</artifactId>
        <version>3.5.4</version>
        <configuration><failIfNoTests>true</failIfNoTests></configuration>
      </plugin>
    </plugins>
  </build>
</project>
```

### ef-suite.json

```json
{
  "suite": {
    "requirementId": "FEE-1",
    "requirementVersion": "1",
    "suiteId": "parcel-fee",
    "required": [
      "parcel.FeeTest#above",
      "parcel.FeeTest#below",
      "parcel.FeeTest#boundary",
      "parcel.FeeTest#negative"
    ],
    "optional": [],
    "optionalPolicy": "none"
  },
  "command": [
    "mvn",
    "-o",
    "-B",
    "-DfailIfNoTests=true",
    "test"
  ]
}
```

### src/main/java/parcel/Fee.java

```java
package parcel;

final class Fee {
    static int calculate(int grams) {
        if (grams < 0) throw new IllegalArgumentException("Negative weight");
        return grams <= 1000 ? 500 : 800;
    }
}
```

### src/test/java/parcel/FeeTest.java

```java
package parcel;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FeeTest {
    @Test void negative() { assertThrows(IllegalArgumentException.class, () -> Fee.calculate(-1)); }
    @Test void below() { assertEquals(500, Fee.calculate(999)); }
    @Test void boundary() { assertEquals(500, Fee.calculate(1000)); }
    @Test void above() { assertEquals(800, Fee.calculate(1001)); }
}
```

Commit the baseline. For B extract a constant STANDARD_LIMIT = 1000 and a private static bandFee(int grams) method containing the same comparison. Keep negative validation in calculate. For C change <= to < in that method. For D restore <=. Commit each change separately and perform the checks at each step with your own SHAs. Never prepopulate successful results.

## Verification performance

For the original D run, one warm-up took 2,779 ms. Ten further serial `ef verify --json` processes returned exit 0 and identical JSON including selected run and outcome. Wall times in ms were 2,143, 2,108, 2,062, 2,390, 2,885, 3,038, 2,230, 5,220, 3,477 and 3,151. The two-second target was missed. Maximum observed JVM peak working set sampled at 50 ms was 93,507,584 bytes (89.2 MiB), excluding child Git processes. This four-case observation cannot establish the larger 100-case performance target. No runner peak or system-wide memory measurement is claimed.
