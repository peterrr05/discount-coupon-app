FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY pom.xml ./
COPY core/pom.xml core/pom.xml
COPY usecases/pom.xml usecases/pom.xml
COPY adapters/pom.xml adapters/pom.xml
COPY app/pom.xml app/pom.xml
RUN mvn -B -pl app -am dependency:go-offline -DskipTests || true

COPY core/src core/src
COPY usecases/src usecases/src
COPY adapters/src adapters/src
COPY app/src app/src
RUN mvn -B -pl app -am -DskipTests package

FROM eclipse-temurin:21-jre-jammy
RUN apt-get update \
    && apt-get install -y --no-install-recommends wget \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --system --uid 10001 --home /app appuser \
    && mkdir -p /app/data \
    && chown -R appuser:appuser /app
WORKDIR /app
COPY --from=build /workspace/app/target/coupon-app.jar /app/app.jar
USER 10001
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=3s --start-period=40s --retries=3 \
    CMD wget -q -O - http://localhost:8080/actuator/health/liveness || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]
