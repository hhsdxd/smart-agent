# ── 构建阶段 ──
FROM eclipse-temurin:17-jdk AS builder
WORKDIR /app
COPY pom.xml mvnw mvnw.cmd ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B -q || true
COPY src src
RUN ./mvnw package -DskipTests -q

# ── 运行阶段 ──
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=builder /app/target/*.jar app.jar
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.jar"]
