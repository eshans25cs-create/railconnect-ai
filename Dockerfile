FROM eclipse-temurin:21-jdk-jammy AS build
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B
COPY src ./src
RUN ./mvnw clean package -Pproduction -DskipTests -B

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
RUN groupadd -r railconnect && useradd -r -g railconnect railconnect
COPY --from=build /app/target/*.jar app.jar
USER railconnect
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
