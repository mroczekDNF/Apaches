FROM eclipse-temurin:25-jre-alpine
WORKDIR /app

# Accept build args for prod database
ARG DB_HOST
ARG DB_PORT
ARG DB_NAME
ARG DB_USER
ARG DB_PASSWORD

ENV DB_HOST=${DB_HOST}
ENV DB_PORT=${DB_PORT}
ENV DB_NAME=${DB_NAME}
ENV DB_USER=${DB_USER}
ENV DB_PASSWORD=${DB_PASSWORD}

RUN addgroup -S cybergroup && adduser -S cyberuser -G cybergroup
USER cyberuser

COPY app/build/libs/app-*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]