FROM maven:3.9.9-eclipse-temurin-21 AS tools
FROM debian:bookworm-slim
COPY --from=tools /opt/java/openjdk /opt/java/openjdk
COPY --from=tools /usr/share/maven /usr/share/maven
ENV JAVA_HOME=/opt/java/openjdk PATH=/opt/java/openjdk/bin:/usr/share/maven/bin:$PATH
RUN apt-get update && apt-get install -y --no-install-recommends chromium chromium-driver curl jq ca-certificates fonts-liberation fonts-dejavu-core && rm -rf /var/lib/apt/lists/*
ARG QA_UID=1000
ARG QA_GID=1000
RUN groupadd --gid "$QA_GID" qa && useradd --create-home --uid "$QA_UID" --gid "$QA_GID" qa && mkdir -p /work /home/qa/.m2/repository && chown -R qa:qa /work /home/qa
COPY run-tests.sh /usr/local/bin/g17-run-tests
COPY wait-health.sh /usr/local/bin/g17-wait-health
RUN chmod +x /usr/local/bin/g17-run-tests /usr/local/bin/g17-wait-health
ENV QA_CHROMEDRIVER=/usr/bin/chromedriver QA_BROWSER=chrome QA_HEADLESS=true HOME=/home/qa MAVEN_OPTS="-Xmx384m"
USER qa
WORKDIR /work
CMD ["/usr/local/bin/g17-run-tests"]
