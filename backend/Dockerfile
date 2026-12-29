# Build: the JDK, Maven and the sources stay out of the final image
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /build
# The libraries change less often than the code: they get their own cached layer
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -B -ntp dependency:go-offline
COPY src src
# The tests start their own database with Docker, so they run before the build, not inside it
RUN ./mvnw -B -ntp package -DskipTests \
	&& java -Djarmode=tools -jar target/*.jar extract --layers --launcher --destination layers

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN adduser -S -H app
COPY --from=build /build/layers/dependencies/ ./
COPY --from=build /build/layers/spring-boot-loader/ ./
COPY --from=build /build/layers/snapshot-dependencies/ ./
COPY --from=build /build/layers/application/ ./
USER app
EXPOSE 8080
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
