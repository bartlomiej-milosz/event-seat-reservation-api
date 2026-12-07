# Build stage: compile the application and create the executable Spring Boot JAR.
FROM eclipse-temurin:25-jdk-noble AS build
# Maven Wrapper needs curl and unzip to download Maven when it is not cached.
RUN apt-get update && apt-get install -y --no-install-recommends curl unzip && rm -rf /var/lib/apt/lists/*
WORKDIR /workspace
# Copy only the files required to build the application.
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY src/main src/main
# Reuse Maven dependencies between builds; tests run earlier in CI.
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp -Dmaven.test.skip=true package

# Runtime stage: keep only the JRE and the already-built application JAR.
FROM eclipse-temurin:25-jre-noble
# Apply available Ubuntu fixes to packages inherited from the runtime base.
RUN apt-get update \
    && apt-get upgrade -y --no-install-recommends \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /app
# Copy the JAR from the build stage; Maven, the JDK and source code stay out of the final image.
COPY --from=build /workspace/target/*.jar app.jar
# Run the application as a non-root user.
USER 10001:10001
ENTRYPOINT ["java", "-jar", "app.jar"]
