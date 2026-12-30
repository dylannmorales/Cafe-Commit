# Sirve para los tres servicios: docker build --build-arg SERVICIO=usuarios microservicios
FROM maven:3.9-eclipse-temurin-17 AS compilar
ARG SERVICIO
WORKDIR /codigo
COPY ${SERVICIO}/pom.xml .
RUN mvn -q dependency:go-offline
COPY ${SERVICIO}/src src
RUN mvn -q package -DskipTests

FROM eclipse-temurin:17-jre
RUN useradd --system cafecommit
USER cafecommit
COPY --from=compilar /codigo/target/*.jar /app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
