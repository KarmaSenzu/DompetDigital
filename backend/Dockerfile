# Stage 1: Build JAR menggunakan JDK 21 dan Maven Wrapper
FROM eclipse-temurin:21-jdk-alpine AS builder
WORKDIR /app

# Salin file Maven lebih dulu agar cache dependency tidak mengulang download saat hanya kode Java yang berubah
COPY .mvn/ .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B dependency:resolve

# Salin source code lalu build fat JAR (test dijalankan terpisah di pipeline / lokal)
COPY src ./src
RUN ./mvnw -B clean package -DskipTests

# Stage 2: Runtime ringan hanya berisi JRE 21 (tanpa JDK & source code)
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Jalankan container sebagai non-root user demi keamanan produksi
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=builder /app/target/*.jar /app/app.jar
RUN chown appuser:appgroup /app/app.jar

USER appuser
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
