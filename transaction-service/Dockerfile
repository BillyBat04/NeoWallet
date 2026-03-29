FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY . .
RUN ./gradlew :transaction-service:bootJar --no-daemon

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/transaction-service/build/libs/*.jar app.jar
EXPOSE 8083
ENTRYPOINT ["java","-jar","app.jar"]
