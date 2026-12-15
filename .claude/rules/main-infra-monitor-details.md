---
paths:
  - "src/main/java/kr/modusplant/infrastructure/monitor/**"
---

# Monitor Infrastructure Conventions

## 1. Purpose

This package is diagnostic-only — it contains no real business logic. Its admin endpoints end in a success, a failure,
or a health check of Redis or Amazon S3, so that error monitoring can be verified against a known outcome.

---

## 2. Class Responsibilities

**`MonitorService`**:
- The Redis health check sends `PING` and logs the latency; a reply other than `PONG`, or a call failure, fails it.
- The Redis helper check writes keys with and without a TTL through `RedisHelper`, wrapping any failure.
- The Amazon S3 health check sends `HeadBucket` for the bucket and logs the latency, wrapping any failure.

**`MonitorRestController`**:
- The `monitor-error-controller` endpoint fails in the controller itself, without calling `MonitorService`.
