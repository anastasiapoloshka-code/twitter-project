FROM twitter-user-service:java-1.0

WORKDIR /app

COPY target/subscription-service-1.0.0.jar app.jar

EXPOSE 8010

ENTRYPOINT ["java", "-jar", "app.jar"]
