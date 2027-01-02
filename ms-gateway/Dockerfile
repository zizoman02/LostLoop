FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN --mount=type=cache,id=lostloop-maven,target=/root/.m2,sharing=locked mvn -B -ntp -Dmaven.test.skip=true clean package
FROM eclipse-temurin:21-jre-noble
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/* && useradd --system --uid 10001 appuser && mkdir -p /logs && chown 10001:10001 /logs
WORKDIR /app
COPY --from=build --chown=10001:10001 /build/target/*.jar /app/app.jar
ENV JAVA_TOOL_OPTIONS="-Xms64m -Xmx256m"
USER 10001
ENTRYPOINT ["java","-jar","/app/app.jar"]
