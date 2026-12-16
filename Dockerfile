FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY web-app/marketplace-web/pom.xml ./pom.xml
COPY web-app/marketplace-web/src ./src
RUN mvn -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/marketplace-web-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java -Dserver.port=${PORT:-8080} -jar app.jar"]