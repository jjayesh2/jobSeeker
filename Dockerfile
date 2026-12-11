# ---- Stage 1: build the WAR with Maven ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q clean package -DskipTests

# ---- Stage 2: run it on Tomcat 10.1 (Jakarta Servlet 6 / JSP 3.1) ----
FROM tomcat:10.1-jdk17-temurin
# Remove Tomcat's default sample apps
RUN rm -rf /usr/local/tomcat/webapps/*
# Deploy as ROOT so the site opens at "/" instead of "/jobconnect"
COPY --from=build /app/target/jobconnect.war /usr/local/tomcat/webapps/ROOT.war
# Keep Java inside Render's free-tier memory
ENV CATALINA_OPTS="-Xmx350m -Xss512k -XX:+UseContainerSupport"
EXPOSE 8080
CMD ["catalina.sh", "run"]
