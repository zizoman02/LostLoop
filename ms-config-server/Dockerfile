FROM maven:3.9-eclipse-temurin-21 AS build
RUN apt-get update && apt-get install -y --no-install-recommends git && rm -rf /var/lib/apt/lists/*
WORKDIR /build
COPY ms-config-server/pom.xml .
COPY ms-config-server/src ./src
RUN --mount=type=cache,id=lostloop-maven,target=/root/.m2,sharing=locked mvn -B -ntp -Dmaven.test.skip=true clean package
COPY config-repo /config-repo
RUN git -C /config-repo init -b main && git -C /config-repo add . && git -C /config-repo -c user.name=LostLoop -c user.email=build@lostloop.invalid commit -m "Configuration snapshot"
FROM eclipse-temurin:21-jre-noble
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/* && useradd --system --uid 10001 appuser && mkdir -p /logs && chown 10001:10001 /logs
WORKDIR /app
COPY --from=build --chown=10001:10001 /build/target/*.jar /app/app.jar
COPY --from=build --chown=10001:10001 /config-repo /config-repo
ENV JAVA_TOOL_OPTIONS="-Xms64m -Xmx256m"
USER 10001
ENTRYPOINT ["java","-jar","/app/app.jar"]
