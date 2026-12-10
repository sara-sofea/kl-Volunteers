FROM eclipse-temurin:21-jdk-alpine
WORKDIR /app

# copy sources and data
COPY backend/java/ /app/backend/java/
COPY web/ /app/web/
COPY data/ /app/data/

# compile the backend
RUN javac -encoding UTF-8 -d backend/classes backend/java/klvolunteers/*.java

# Render sets the PORT env variable; the server reads it (defaults to 3000)
EXPOSE 3000
CMD ["java", "-cp", "backend/classes", "klvolunteers.Server"]
