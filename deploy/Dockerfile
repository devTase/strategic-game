FROM eclipse-temurin:21-jre
ENV NEON_HOME=/saves TZ=Europe/Lisbon
COPY neon-rebellion.jar /game.jar
# Java is the first process, so it gets the stop signal and saves the town.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=65", "-jar", "/game.jar", "--no-open", "--port", "7777"]
