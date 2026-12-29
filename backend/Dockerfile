FROM gradle:8.14.3-jdk21 AS build
WORKDIR /app
COPY --chown=gradle:gradle settings.gradle build.gradle ./
COPY --chown=gradle:gradle src ./src
RUN gradle --no-daemon bootJar

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd --system originiq && useradd --system --gid originiq --home-dir /app originiq
COPY --from=build --chown=originiq:originiq /app/build/libs/originiq.jar /app/originiq.jar
USER originiq
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/originiq.jar"]
