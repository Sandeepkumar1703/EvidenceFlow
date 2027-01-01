FROM node:24-bookworm-slim@sha256:57701ab7c5e907b8a28c043c4ae5dad66156fc2016bc05602f07d688cf2c0202 AS node
FROM eclipse-temurin:21-jdk-jammy@sha256:22f88be5b263ffcbe2e2d70eeea13478a6010736146194f0bfb7f68d91d5bbf1 AS base
COPY --from=node /usr/local/bin/node /usr/local/bin/node
RUN apt-get update && apt-get install -y --no-install-recommends git libstdc++6 && rm -rf /var/lib/apt/lists/* && node --version
ENV EF_MAVEN_HOME=/opt/maven MAVEN_USER_HOME=/opt/cache GIT_CONFIG_NOSYSTEM=1 GIT_CONFIG_GLOBAL=/dev/null
WORKDIR /app

FROM base AS build
RUN apt-get update && apt-get install -y --no-install-recommends curl unzip
COPY .mvn .mvn
COPY mvnw pom.xml NOTICE LICENSE ef-suite.json ./
COPY third-party third-party
COPY src src
COPY docs/02-plan/manifest.schema.json docs/02-plan/

RUN set -eu; \
    url="$(sed -n 's/^distributionUrl=//p' .mvn/wrapper/maven-wrapper.properties | tr -d '\r')"; \
    checksum="$(sed -n 's/^distributionSha256Sum=//p' .mvn/wrapper/maven-wrapper.properties | tr -d '\r')"; \
    test -n "$url"; \
    test -n "$checksum"; \
    curl --fail --show-error --silent --location \
      --retry 5 --retry-all-errors \
      --connect-timeout 30 --max-time 180 \
      "$url" -o /tmp/maven.zip; \
    printf '%s  /tmp/maven.zip\n' "$checksum" | sha256sum -c -; \
    unzip -q /tmp/maven.zip -d /opt; \
    mv /opt/apache-maven-3.10.3 /opt/maven; \
    rm /tmp/maven.zip; \
    /opt/maven/bin/mvn --version

RUN --mount=type=cache,target=/opt/cache/repository \
    /opt/maven/bin/mvn -B -ntp \
    -Dmaven.repo.local=/opt/cache/repository verify

COPY live/template live/template
COPY live/fixture.mjs live/
COPY demo/seed.mjs demo/scenarios.mjs demo/
RUN --mount=type=cache,target=/opt/cache/repository mkdir -p live/template/src/test/java/parcel && \
    node --input-type=module -e "import {source} from './live/fixture.mjs';process.stdout.write(source('pass'))" >live/template/src/test/java/parcel/FeeTest.java && \
    /opt/maven/bin/mvn -B -ntp -Dmaven.repo.local=/opt/cache/repository -f live/template/pom.xml test
RUN --mount=type=cache,target=/opt/cache/repository --network=none node demo/seed.mjs /app/fixtures /app/target/verigate.jar

FROM base AS runtime
COPY --from=build /opt/maven/lib/maven-core-3.10.3.jar /opt/maven/lib/
COPY --from=build /opt/maven/boot/plexus-classworlds-*.jar /opt/maven/boot/
COPY --from=build /opt/maven/bin/m2.conf /opt/maven/bin/
COPY --from=build /app/target/verigate.jar ./
COPY --from=build /app/fixtures fixtures
COPY demo/server.mjs demo/scenarios.mjs demo/index.html demo/app.js demo/demo.css demo/
COPY demo/project.html demo/project.js demo/project.css demo/generate.mjs demo/
COPY frontend/mark.svg frontend/style.css frontend/
COPY LICENSE NOTICE ./
RUN mkdir -p /opt/cache/repository && \
    chown -R root:0 fixtures && \
    chmod -R g+rX,a-w fixtures && \
    for lock in fixtures/*/.evidenceflow/lock; do \
        chown 10001:0 "$lock" && chmod 600 "$lock"; \
    done
USER 10001:0
ENV PORT=10000 CONTAINER=1
EXPOSE 10000
# A second Node runtime for each probe contends with verification on 0.1 CPU.
HEALTHCHECK --interval=30s --timeout=5s CMD ["bash","-ec","exec 3<>/dev/tcp/127.0.0.1/$PORT; printf 'GET /ready HTTP/1.1\\r\\nHost: 127.0.0.1\\r\\nConnection: close\\r\\n\\r\\n' >&3; read -r proto status rest <&3; test \"$status\" = 200"]
CMD ["node","--max-old-space-size=64","demo/server.mjs"]
