FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn -B -ntp package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
ENV APP_ENV=production
RUN addgroup -S app && adduser -S -G app -H app
COPY --from=build --chown=app:app /build/target/rickmorty-api-0.0.1-SNAPSHOT.jar /app/app.jar
USER app
EXPOSE 3001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
