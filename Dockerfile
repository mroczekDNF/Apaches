FROM eclipse-temurin:25-jre-alpine
WORKDIR /app

RUN addgroup -S cybergroup && adduser -S cyberuser -G cybergroup
USER cyberuser

COPY app/build/libs/app-*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]