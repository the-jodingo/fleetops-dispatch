# syntax=docker/dockerfile:1
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B clean package -DskipTests

FROM tomcat:10.1-jdk21-temurin
LABEL maintainer="DevOps Platform Team" \
      app="fleetops-dispatch" \
      java.version="21"

RUN rm -rf /usr/local/tomcat/webapps/* && \
    groupadd -r appgroup && useradd -r -g appgroup appuser && \
    chown -R appuser:appgroup /usr/local/tomcat

COPY --from=build --chown=appuser:appgroup /workspace/target/fleetops-dispatch-1.0.0.war /usr/local/tomcat/webapps/ROOT.war

USER appuser
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=25s --retries=3 \
  CMD curl -fsS http://localhost:8080/api/health || exit 1

CMD ["catalina.sh", "run"]
