FROM eclipse-temurin:21-jdk-jammy AS build
WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw
COPY src/ src/
# Integration tests need a separate MySQL; run them before releasing this image.
RUN ./mvnw -B -ntp -DskipTests package

# Separate target for MySQL integration tests; not copied into the runtime image.
FROM build AS test
ENTRYPOINT ["./mvnw", "-B", "-ntp", "clean", "test"]

FROM eclipse-temurin:21-jre-jammy AS runtime
RUN groupadd --system --gid 10001 app && useradd --system --uid 10001 --gid app app
WORKDIR /app
COPY --from=build --chown=app:app /workspace/target/api-0.0.1-SNAPSHOT.jar /app/app.jar
USER app:app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
