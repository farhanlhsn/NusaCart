FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:21-jre
ENV TZ=Asia/Jakarta \
    UPLOAD_DIR=/app/uploads
WORKDIR /app
RUN groupadd --system app && useradd --system --gid app --home /app app \
    && mkdir -p /app/uploads && chown -R app:app /app
COPY --from=build --chown=app:app /build/target/NusaCart-0.0.1-SNAPSHOT.jar app.jar
USER app
VOLUME /app/uploads
EXPOSE 6060
ENTRYPOINT ["java", "-jar", "app.jar"]
