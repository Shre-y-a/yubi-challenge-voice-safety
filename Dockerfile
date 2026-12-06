# Stage 1: Build with JDK 21
FROM eclipse-temurin:21-jdk AS builder
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B
COPY src ./src
RUN ./mvnw clean package -B

# Stage 2: Minimal JRE 21 Runtime
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=builder /app/target/voice-audit-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-Xms256m", "-Xmx1024m", "-jar", "app.jar"]