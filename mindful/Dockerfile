# syntax=docker/dockerfile:1
FROM eclipse-temurin:17-jdk-noble AS build
WORKDIR /build
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
COPY src/main/ src/main/
RUN --mount=type=cache,target=/root/.m2 bash ./mvnw -B -ntp -Dmaven.test.skip=true package \
    && cp target/mindful-*.jar /build/app.jar

FROM eclipse-temurin:17-jre-noble
RUN command -v curl >/dev/null \
    && groupadd --gid 10001 mindful \
    && useradd --uid 10001 --gid mindful --no-create-home --shell /usr/sbin/nologin mindful \
    && install -d -m 0750 -o mindful -g mindful /app/uploads
WORKDIR /app
COPY --from=build /build/app.jar /app/app.jar
ENV MINDFUL_UPLOAD_ROOT=/app/uploads SERVER_SHUTDOWN=graceful
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
