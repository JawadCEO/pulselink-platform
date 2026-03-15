# Multi-stage build — pulselink-platform
FROM maven:3.9.5-eclipse-temurin-17-alpine AS build
WORKDIR /build
COPY pom.xml .
RUN mvn dependency:go-offline -q
COPY src ./src
RUN mvn clean package -DskipTests -q

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN addgroup -S pulselink && adduser -S pulselink -G pulselink
USER pulselink:pulselink

COPY --from=build /build/target/pulselink-platform-2.0.0.jar pulselink.jar

EXPOSE 8080
ENTRYPOINT ["java",
  "-Xms512m", "-Xmx1g",
  "-XX:+UseG1GC",
  "-XX:MaxGCPauseMillis=200",
  "-Djava.security.egd=file:/dev/./urandom",
  "-jar", "pulselink.jar"]
