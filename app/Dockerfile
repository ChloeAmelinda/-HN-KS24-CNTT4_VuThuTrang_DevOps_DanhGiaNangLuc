FROM gradle:8.10.2-jdk17 AS build
WORKDIR /home/gradle
COPY --chown=gradle:gradle build.gradle settings.gradle ./
COPY --chown=gradle:gradle src ./src
RUN gradle --no-daemon bootJar

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY --from=build /home/gradle/build/libs/shoplite.jar ./shoplite.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "shoplite.jar"]
