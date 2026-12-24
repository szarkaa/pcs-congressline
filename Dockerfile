# syntax=docker/dockerfile:1

# The WAR must be built beforehand, e.g.: mvn package -Pprod -DskipTests
FROM amazoncorretto:21-al2023-headless
RUN dnf install -y --setopt=install_weak_deps=False shadow-utils \
    && dnf clean all \
    && useradd --system --create-home --uid 1001 pcs
WORKDIR /app

COPY target/pcs-*.war /app/pcs.war
RUN chown pcs:pcs /app/pcs.war

USER pcs
ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-Xms256m -Xmx512m"
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=90s --retries=5 \
    CMD curl -fs http://localhost:8080/management/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -Djava.security.egd=file:/dev/./urandom -jar /app/pcs.war"]
