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

Run ef --help for the accepted command names. Invalid arguments return 2. Gate exit 0 means policy satisfied, 1 means blocked, 3 means operational failure. The foundation alone returns 3 until the engine is connected.

Verified Temurin SHA-256 bbebea1469996b276683c9299c227b294f85c847039c82633218186a4ad4fbf2 and valid signature with published fingerprint 3B04D753C9050D9A5D343F39843C48A565F8F04B. Verified Maven SHA-512 008350813d96c3c8acfb9aab794f4ee6604d6834a48b313201a4dbd37836b65b1a116dd1f70a6352155fd9cde0296574beb00ee74e9d3484ecd233932d298fe9 and valid signature with fingerprint 88BE34F94BDB2B5357044E2E3A387D43964143E3. Keys came from the publishers over HTTPS. GPG reported no personal trust certification. No owner trust was assigned.
