FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY . .
RUN mvn -q -DskipTests package
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /src/target/fizzbrain.jar app.jar
CMD ["java","-XX:MaxRAMPercentage=70","-jar","app.jar"]
