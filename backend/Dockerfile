FROM registry.redhat.io/ubi9/openjdk-25:latest AS build
WORKDIR /home/default/build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package

FROM registry.redhat.io/ubi9/openjdk-25-runtime:latest
COPY --from=build --chown=185:185 /home/default/build/target/bookstore-backend-1.0.0.jar /deployments/app.jar
ENV JAVA_APP_JAR=/deployments/app.jar
# Non-root user provided by the Red Hat OpenJDK image
USER 185
