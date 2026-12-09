# 1단계: 소스를 빌드해 jar 만들기
FROM eclipse-temurin:17-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q dependency:go-offline
COPY src src
RUN ./mvnw -q package -DskipTests

# 2단계: 실행에 필요한 JRE와 jar만 담기
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/leen-poc-*.jar app.jar
# 무료 서버 메모리(512MB)에 맞춰 힙을 제한한다
ENV JAVA_OPTS="-Xmx300m -XX:+UseSerialGC" \
    H2_CONSOLE=false
EXPOSE 8080
CMD ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
