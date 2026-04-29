# syntax=docker/dockerfile:1.7

# ----- Build stage -----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

# Cache Maven deps separately from source for faster rebuilds.
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x ./mvnw && ./mvnw -B -q dependency:go-offline

# Copy sources and package (skip tests; they run in CI / locally).
COPY src src
RUN ./mvnw -B -q -DskipTests package && \
    cp target/fraud-engine-*.jar /workspace/app.jar

# ----- Runtime stage -----
FROM eclipse-temurin:21-jre
WORKDIR /app

# Run as a non-root user.
RUN groupadd --system app && useradd --system --gid app --home /app app
COPY --from=build /workspace/app.jar /app/app.jar
USER app

EXPOSE 8080
ENV JAVA_OPTS=""
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
