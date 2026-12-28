
# Build stage
FROM maven:3.9.8-eclipse-temurin-21 AS build

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn -B clean package

# Runtime stage
FROM eclipse-temurin:21-jre

WORKDIR /app

RUN mkdir -p /app/data

COPY --from=build /app/target/java-payment-system-1.0-SNAPSHOT.jar app.jar

ENV PAYMENT_DATABASE_URL=jdbc:sqlite:/app/data/payments.db

EXPOSE 7000

ENTRYPOINT ["java", "-jar", "app.jar"]
