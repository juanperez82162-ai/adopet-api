# ---------- Etapa 1: compilar con Maven ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q package -DskipTests

# ---------- Etapa 2: ejecutar en Tomcat 10.1 con Java 21 ----------
FROM tomcat:10.1-jdk21
RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=build /app/target/adopet-api.war /usr/local/tomcat/webapps/adopet-api.war
EXPOSE 8080
CMD ["catalina.sh", "run"]