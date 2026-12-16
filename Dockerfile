# ==============================================================================
# SmartPark Production Dockerfile (Java 21 + Maven + Apache Tomcat 10.1)
# Target platform: Render (Docker Web Service)
# ==============================================================================

# Stage 1: Build WAR with Maven and JDK 21
FROM maven:3.9.9-eclipse-temurin-21 AS build

WORKDIR /app

COPY backend/pom.xml backend/pom.xml
RUN mvn -f backend/pom.xml dependency:go-offline -B

COPY backend/src backend/src
RUN mvn -f backend/pom.xml clean package -B

# Stage 2: Runtime with Apache Tomcat 10.1 on JDK 21
FROM tomcat:10.1-jdk21-temurin

# Install curl for container health checks
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

# Remove default Tomcat webapps and deploy smartpark.war at the root context (/)
RUN rm -rf /usr/local/tomcat/webapps/*
COPY --from=build /app/backend/target/smartpark.war /usr/local/tomcat/webapps/ROOT.war

# Default port (Render injects PORT dynamically at runtime)
ENV PORT=8080
EXPOSE 8080

# Health check against SmartPark's public health endpoint
HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
    CMD curl -fsS "http://127.0.0.1:${PORT}/api/health" || exit 1

# Bind Tomcat HTTP connector to the platform-assigned PORT and start Tomcat
CMD ["sh", "-c", "sed -i \"s/port=\\\"8080\\\"/port=\\\"${PORT}\\\"/g\" /usr/local/tomcat/conf/server.xml && exec catalina.sh run"]
