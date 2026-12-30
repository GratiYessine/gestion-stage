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
	&& java -Djarmode=tools -jar target/*.jar extract --layers --application-filename app.jar --destination layers

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN adduser -S -H app && chown app .
USER app
COPY --from=build /build/layers/dependencies/ ./
COPY --from=build /build/layers/spring-boot-loader/ ./
COPY --from=build /build/layers/snapshot-dependencies/ ./
COPY --from=build /build/layers/application/ ./
# Starts the application once, without a database, to write its loaded classes in an archive:
# the container then starts much faster
RUN java -XX:ArchiveClassesAtExit=app.jsa -Xlog:cds=error -Dspring.context.exit=onRefresh \
	-Dspring.flyway.enabled=false -Dspring.jpa.hibernate.ddl-auto=none -Dspring.jpa.database=postgresql \
	-Dspring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access=false -DDB_PASSWORD=none -jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-XX:SharedArchiveFile=app.jsa", "-jar", "app.jar"]
