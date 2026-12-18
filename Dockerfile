FROM maven:3.9.9-eclipse-temurin-21 AS build

WORKDIR /app
COPY backend/pom.xml ./pom.xml
COPY backend/src ./src
COPY frontend/index.html ./frontend/index.html
COPY frontend/css ./frontend/css
COPY frontend/js ./frontend/js
COPY frontend/views ./frontend/views
COPY frontend/assets ./frontend/assets
RUN mkdir -p src/main/resources/static \
    && cp frontend/index.html src/main/resources/static/index.html \
    && cp -R frontend/css frontend/js frontend/views frontend/assets src/main/resources/static/ \
    && mvn -B -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/smart-krishi-1.0.0.jar app.jar
ENV PORT=10000
EXPOSE 10000
CMD ["java", "-jar", "app.jar"]
