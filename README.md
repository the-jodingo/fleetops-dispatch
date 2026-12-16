# FleetOps Dispatch — Java 21, Maven, Jenkins, SonarQube, Nexus, Tomcat & Docker Hub

A **Logistics and Fleet Dispatch SLA Tracker** built with **Java 21**, **Spring Boot 3.3.5 (WAR)**, and **Maven**, wired to Jenkins, SonarQube, Sonatype Nexus, Apache Tomcat, and Docker Hub.

![Animated architecture diagram: FleetOps Dispatch: Full Delivery Pipeline](docs/images/architecture.svg)

---

## 1. CI/CD Architecture & Project Structure

```mermaid
flowchart LR
    Git["Git Repo<br/>Java 21 + WAR"] --> J["Jenkins<br/>JDK-21 + Maven-3.9"]
    J --> T["JUnit 5 + JaCoCo<br/>Package WAR"]
    T --> SQ["SonarQube<br/>Scan & Quality Gate"]
    SQ --> NX["Sonatype Nexus<br/>Versioned WAR + SHA-256"]
    NX --> TC["Apache Tomcat 10.1<br/>Deploy & Health Check"]
    TC --> DH["Docker Hub<br/>Multi-stage Tomcat Image"]
```

| Path | Purpose |
|------|---------|
| `pom.xml` | Maven WAR build for Java 21 (`maven.compiler.release=21`), Spring Boot 3.3.5, JaCoCo, Sonar, and Nexus |
| `src/main/java/...` | Application entry (`SpringBootServletInitializer`), REST controllers, service layer, and validation |
| `src/main/resources/static/index.html` | Interactive zero-dependency web UI wired to the REST API |
| `src/test/java/...` | JUnit 5 + MockMvc tests for health, core calculations, and API validation |
| `sonar-project.properties` | SonarQube scanner configuration with JaCoCo XML coverage path |
| `Jenkinsfile` | 8-stage declarative pipeline: Build/Test → SonarQube Gate → Nexus → Tomcat → Docker Hub |
| `Dockerfile` | Multi-stage `maven:3.9-eclipse-temurin-21` → `tomcat:10.1-jdk21-temurin` non-root container |

---

## 2. Local Build & Verification

```bash
java -version              # Confirm JDK 21
mvn -B clean verify        # Compile, run JUnit 5 tests, generate JaCoCo report, build WAR
mvn spring-boot:run        # Run embedded Tomcat on http://localhost:8080
```

Test with Docker locally:

```bash
docker build -t fleetops-dispatch:local .
docker run -p 8080:8080 fleetops-dispatch:local
# Open http://localhost:8080/api/health
```

---

## 3. Jenkins Tools & Credentials Setup

Configure the following in **Manage Jenkins → Tools** and **Manage Jenkins → Credentials**:

| Jenkins Setting | Exact Name / ID | Configuration |
|-----------------|-----------------|---------------|
| Global Tool: JDK | `JDK-21` | Temurin / OpenJDK 21 `JAVA_HOME` |
| Global Tool: Maven | `Maven-3.9` | Maven 3.9.x |
| System: SonarQube | `SonarQube-Server` | SonarQube URL + Secret Text token (`sonarqube-token`) |
| Credential (Username/Password) | `nexus-credentials` | Nexus deployer username & password |
| Credential (Username/Password) | `tomcat-manager-credentials` | Tomcat user with `manager-script` role |
| Credential (Username/Password) | `dockerhub-credentials` | Docker Hub username & Access Token |

### Tomcat `tomcat-users.xml` Requirement
Ensure your target Apache Tomcat 10.1 server has a user with `manager-script` role in `conf/tomcat-users.xml`:

```xml
<role rolename="manager-script"/>
<user username="deployer" password="STRONG_PASSWORD" roles="manager-script"/>
```

When deployed to Tomcat via Jenkins, the app is served at `http://<tomcat-host>:8080/fleetops-dispatch/`. When run via Docker (`ROOT.war`), it is served at `http://localhost:8080/`.

---

## 4. API Endpoints

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/api/health` | Application health check |
| `GET` | `/api/dispatches` | List active vehicle dispatches and ETA/SLA status |
| `POST` | `/api/dispatches` | Create a new dispatch route and calculate estimated transit hours |
| `POST` | `/api/dispatches/{dispatchId}/deliver` | Mark a dispatch as delivered |
