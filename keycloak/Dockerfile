FROM quay.io/keycloak/keycloak:26.1.0 AS builder

# Build time options only
ENV KC_HEALTH_ENABLED=true
ENV KC_METRICS_ENABLED=true
ENV KC_DB=postgres
ENV KC_HTTP_RELATIVE_PATH=/auth
ENV KC_HOSTNAME_PATH=/auth
ENV KC_HOSTNAME=localhost

WORKDIR /opt/keycloak
RUN /opt/keycloak/bin/kc.sh build

FROM quay.io/keycloak/keycloak:26.1.0
COPY --from=builder /opt/keycloak/ /opt/keycloak/

ENV KC_HOSTNAME=localhost
ENV KC_HOSTNAME_STRICT=false
ENV KC_PROXY=edge
ENV KC_PROXY_HEADERS=xforwarded
ENV KC_PROXY_HEADERS_FORWARDED=X-Forwarded-For,X-Forwarded-Proto,X-Forwarded-Host
ENV KC_HTTP_ENABLED=true
ENV KC_HTTP_PORT=8080

# Database configuration will be set via environment variables
ENV KC_DB=postgres

# Admin credentials for local development
ENV KC_BOOTSTRAP_ADMIN_USERNAME=admin
ENV KC_BOOTSTRAP_ADMIN_PASSWORD=admin

ENTRYPOINT ["/opt/keycloak/bin/kc.sh", "start", "--optimized"]

