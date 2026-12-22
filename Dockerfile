# ---------- Stage 1: build ----------
# Maven imajı kullanılır, böylece repoda mvnw / .mvn olmasına gerek kalmaz.
FROM maven:3.9-eclipse-temurin-17-alpine AS build
WORKDIR /app

# Önce sadece pom.xml kopyalanır: bağımlılık katmanı, kaynak kod değişmedikçe
# Docker cache'inden gelir ve build süresi kısalır.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src src
RUN mvn -B -q package -DskipTests

# ---------- Stage 2: runtime ----------
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Uygulama root yerine yetkisiz bir kullanıcıyla çalışır.
RUN addgroup -S spring && adduser -S spring -G spring

COPY --from=build /app/target/*.jar app.jar
RUN chown spring:spring app.jar
USER spring

EXPOSE 8080

# Hazır olma durumu veritabanı bağlantısını da kapsar. 8081 yönetim portudur, dışarı açılmaz.
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD wget -q -O /dev/null http://localhost:8081/actuator/health/readiness || exit 1

ENTRYPOINT ["java", "-jar", "app.jar"]
