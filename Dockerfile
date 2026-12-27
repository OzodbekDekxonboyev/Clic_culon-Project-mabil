FROM eclipse-temurin:21-jre

WORKDIR /app
RUN groupadd --system atto && useradd --system --gid atto --create-home atto
COPY target/atto-transport-0.1.0-SNAPSHOT.jar /app/atto-transport.jar
USER atto
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/atto-transport.jar"]