# ============================================================
# BizConnect 백엔드 이미지
#   빌드: docker build -t bizconnect-be:latest .
# ============================================================

# 1단계: 빌드 (프로젝트의 Gradle Wrapper 버전 그대로 사용)
FROM eclipse-temurin:21-jdk AS builder
WORKDIR /app

# 의존성 먼저 받아서 캐시 (소스만 바뀌면 이 단계는 재사용됨)
COPY gradlew settings.gradle build.gradle ./
COPY gradle ./gradle
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew \
 && ./gradlew --no-daemon dependencies > /dev/null || true

COPY src ./src
RUN ./gradlew --no-daemon clean bootJar -x test

# 2단계: 실행 (JRE만 포함한 가벼운 이미지)
FROM eclipse-temurin:21-jre-alpine

ENV TZ=Asia/Seoul \
    SPRING_PROFILE=prod \
    SERVER_PORT=8301 \
    JAVA_OPTS="-Xms256m -Xmx1g"

# root 가 아닌 app 사용자(uid 1000 = 서버의 dgh06)로 실행 → 서버에 남는 로그 파일 소유자도 dgh06
RUN apk add --no-cache tzdata \
 && addgroup -g 1000 app \
 && adduser -D -u 1000 -G app app \
 && mkdir -p /app/logs \
 && chown -R app:app /app

WORKDIR /app
COPY --from=builder --chown=app:app /app/build/libs/*.jar app.jar

USER app
EXPOSE 8301

# sh -c 로 실행해야 JAVA_OPTS 같은 환경변수가 적용됨
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
