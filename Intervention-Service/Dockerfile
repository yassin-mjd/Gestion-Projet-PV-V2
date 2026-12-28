FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build --chown=10001:10001 /workspace/target/Intervention-Service-*.jar /app/app.jar
RUN mkdir -p /app/data/intervention-photos && chown -R 10001:10001 /app/data
USER 10001:10001

EXPOSE 8085
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
