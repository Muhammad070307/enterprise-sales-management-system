# Build stage
FROM eclipse-temurin:25-jdk AS build

WORKDIR /app

COPY backend/pom.xml .
COPY backend/.mvn .mvn
COPY backend/mvnw .

RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

COPY backend/src src

RUN ./mvnw -B -DskipTests package

# Runtime stage
FROM eclipse-temurin:25-jre

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
