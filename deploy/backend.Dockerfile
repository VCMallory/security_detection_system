FROM maven:3.9.6-eclipse-temurin-8
RUN apt-get update && apt-get install -y ffmpeg && rm -rf /var/lib/apt/lists/*
WORKDIR /app
CMD ["bash", "-lc", "mvn -q -DskipTests spring-boot:run"]
