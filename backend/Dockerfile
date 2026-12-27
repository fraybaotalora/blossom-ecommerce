FROM maven:3.10-eclipse-temurin-25 AS build
WORKDIR /build
# The dependencies are only downloaded again when the pom changes.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY lombok.config .
COPY src src
# The tests run in the CI pipeline. The integration ones need Docker, which is not available here.
RUN mvn -B -q package -DskipTests && mv target/ecommerce-*.jar ecommerce.jar \
    && java -Djarmode=tools -jar ecommerce.jar extract --destination extracted

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
# The libraries go first, because they change less often than the application.
COPY --from=build /build/extracted/lib lib
COPY --from=build /build/extracted/ecommerce.jar .
# Any user but root. It owns nothing, so it cannot change the application.
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "ecommerce.jar"]
