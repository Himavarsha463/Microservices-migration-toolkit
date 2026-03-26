FROM eclipse-temurin:17-jre-alpine

LABEL maintainer="himavarshakalakonda045@gmail.com"
LABEL description="Microservices Migration Toolkit CLI"

WORKDIR /app
COPY cli/target/migrate.jar /app/migrate.jar

# Mount your project directory at /project
VOLUME ["/project", "/output"]

ENTRYPOINT ["java", "-jar", "/app/migrate.jar"]
CMD ["--help"]
