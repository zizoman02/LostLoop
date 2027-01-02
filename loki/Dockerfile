# Keep the official Loki binary and add an HTTP client for real readiness checks.
FROM grafana/loki:3.7.11 AS upstream

FROM alpine:3.23
RUN apk add --no-cache ca-certificates wget \
    && addgroup -S -g 10001 loki \
    && adduser -S -D -H -u 10001 -G loki loki \
    && mkdir -p /etc/loki /loki/rules /loki/rules-temp \
    && chown -R 10001:10001 /etc/loki /loki
COPY --from=upstream /usr/bin/loki /usr/bin/loki
USER 10001:10001
WORKDIR /
EXPOSE 3100
ENTRYPOINT ["/usr/bin/loki"]
CMD ["-config.file=/etc/loki/lostloop.yml"]
