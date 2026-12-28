---
paths:
  - "Dockerfile"
  - ".dockerignore"
  - "docker-compose.yml"
  - "docker-compose.override.yml"
---

# Local Docker Environment Details

## 1. Prerequisites

- Run `./gradlew assembleDocker --no-daemon` before each `docker compose build`. The image build does not compile the
  source code; it only copies the jar that this Gradle task creates at `build/docker/modusplant-backend.jar`. If the
  task is skipped, the image build fails when no jar is there, or packages outdated code when an earlier jar remains.
- The external `nginx_proxy` network exists (`docker network create nginx_proxy`, once).
- Every Compose file listed under `include` in `docker-compose.override.yml` exists on the host.
