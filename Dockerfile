FROM eclipse-temurin:25-jre-alpine
WORKDIR /

RUN addgroup -S cybergroup && adduser -S cyberuser -G cybergroup
USER cyberuser

COPY build/libs/apaches-*.jar apaches.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "apaches.jar"]