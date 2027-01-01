# syntax=docker/dockerfile:1
FROM --platform=$BUILDPLATFORM eclipse-temurin:21-jdk-noble AS build
WORKDIR /build
COPY --chmod=755 mvnw ./
COPY .mvn/wrapper/maven-wrapper.properties .mvn/wrapper/
COPY pom.xml ./
COPY src/main/ src/main/
RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -ntp -Dmaven.test.skip=true package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S -g 10001 menusafe \
    && adduser -S -D -H -u 10001 -G menusafe menusafe \
    && mkdir /app/data \
    && chown menusafe:menusafe /app/data
COPY --from=build /build/target/menusafe-*.jar /app/menusafe.jar
USER 10001:10001
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --start-period=45s --retries=3 \
    CMD ["wget", "-q", "-T", "4", "-O", "/dev/null", "http://127.0.0.1:8080/api/meals"]
ENTRYPOINT ["java", "-jar", "/app/menusafe.jar"]
