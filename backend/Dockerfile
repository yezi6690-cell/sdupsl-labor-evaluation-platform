# ==============================================================================
# Stage 1: Maven Build (JDK 17)
# ==============================================================================
FROM maven:3.9.9-eclipse-temurin-17 AS builder
WORKDIR /build

COPY pom.xml ./
RUN mvn -B --no-transfer-progress dependency:go-offline || true

COPY src ./src
RUN mvn -B --no-transfer-progress -DskipTests package

# ==============================================================================
# Stage 2: Production JRE 17 Runtime (with CJK Fonts for Showcase Image/Docx Rendering)
# ==============================================================================
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

RUN apt-get update \
    && apt-get install -y --no-install-recommends fontconfig fonts-wqy-zenhei curl \
    && fc-cache -fv \
    && rm -rf /var/lib/apt/lists/*

ENV TZ=Asia/Shanghai
ENV EXPORT_LOCAL_DEMO_PACK=false
ENV JAVA_OPTS="-Xms256m -Xmx768m -Djava.awt.headless=true -Dfile.encoding=UTF-8"

COPY --from=builder /build/target/*.jar /app/app.jar

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
