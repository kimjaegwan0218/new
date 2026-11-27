# 1단계: 소스를 빌드해 실행 가능한 jar를 만든다
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY . .
# Windows에서 체크아웃하면 줄바꿈이 CRLF라 리눅스에서 gradlew가 실행되지 않는다
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew && ./gradlew bootJar -x test --no-daemon

# 2단계: JRE만 있는 작은 이미지에 jar만 담는다
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/build/libs/*-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
