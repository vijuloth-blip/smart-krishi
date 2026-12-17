FROM maven:3.9.9-eclipse-temurin-21 AS build

WORKDIR /app
COPY backend/pom.xml ./pom.xml
COPY backend/src ./src
COPY frontend ./frontend
RUN mkdir -p src/main/resources/static \
    && cp -R frontend/. src/main/resources/static/ \
    && mvn -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/smart-krishi-1.0.0.jar app.jar
ENV PORT=10000
EXPOSE 10000
CMD ["java", "-jar", "app.jar"]
