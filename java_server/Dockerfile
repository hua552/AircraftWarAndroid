FROM gradle:8.12.1-jdk17 AS build
WORKDIR /src
COPY settings.gradle build.gradle ./
COPY src ./src
RUN gradle --no-daemon installDist

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /src/build/install/aircraft-war-server/ /app/
RUN mkdir -p /app/data && chown 10001:10001 /app/data
USER 10001:10001
EXPOSE 8888 8080
ENTRYPOINT ["/app/bin/aircraft-war-server"]
