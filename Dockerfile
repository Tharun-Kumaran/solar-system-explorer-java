# Stage 1: Build both the TeaVM Java Web Bundle and the Desktop Java JAR
FROM maven:3.9-eclipse-temurin-17-alpine AS builder
WORKDIR /app

COPY pom.xml .
COPY src-web ./src-web
COPY src ./src

# Compile TeaVM Java web application into /app/web/classes.js
RUN mvn -B process-classes

# Compile Desktop Java 8+ runnable JAR
RUN mkdir -p build \
    && javac --release 8 -d build src/com/solarsystemar/*.java \
    && jar cfe SolarSystemAR.jar com.solarsystemar.SolarSystemARApp -C build .

# Stage 2: Lightweight static Nginx server (zero runtime external dependencies)
FROM nginx:1.27-alpine
WORKDIR /usr/share/nginx/html

RUN rm -rf ./*
COPY index.html ./
COPY --from=builder /app/web ./web
COPY --from=builder /app/SolarSystemAR.jar ./SolarSystemAR.jar

EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
