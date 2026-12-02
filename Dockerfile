FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY target/student-grade.jar /app/student-grade.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/student-grade.jar"]
