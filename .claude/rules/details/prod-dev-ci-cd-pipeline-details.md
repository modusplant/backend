---
paths:
  - ".github/workflows/modusplant-backend-ci-cd.yml"
---

# Prod / Dev CI/CD Pipeline Details

## 1. Triggers

- Push to `develop`: common pipeline, then the dev pipeline.
- Push of a `v*` tag: common pipeline, then the prod pipeline.
- Manual dispatch: common pipeline, then the dev pipeline when dispatched on `develop` or the prod pipeline when
  dispatched on a `v*` tag; no deploy on any other ref.

## 2. Concurrency

- Runs are serialized in two groups by ref type: branch runs (push to `develop`, manual dispatch on a branch) and tag
  runs (push of a `v*` tag, manual dispatch on a tag). The two groups run independently.
- A new run in a group waits until the running one finishes; no in-progress run is cancelled. Only the newest waiting
  run is kept, and older waiting runs are cancelled.

## 3. Job Dependency Graph

```
Test → Build and Push Image ─┬→ Deploy to Prod (EC2) → Create GitHub Release
                             └→ Deploy to Dev (Mac mini)
```

## 4. Pipeline Behavior

**Common pipeline**:
- The tests run against the dev DB, Redis, and Wasabi, with dummy values for the OAuth and mail providers and for the
  JWT signing keystore. They need FFmpeg.
- The image build applies the Flyway migrations to the dev DB and generates the jOOQ classes from it, even when the
  workflow run deploys to prod.
- Both deploy steps run the image tagged with the commit SHA.

**Prod pipeline**:
- The deploy step writes the prod SSM parameters to `/opt/modusplant/.env.prod` on EC2 and deletes the file when the
  step ends, whether it succeeds or fails.

**Dev pipeline**:
- The deploy step uses the `.env.dev` that resides on the dev server and never writes it.

## 5. Container Swap and Rollback

Both deploy steps swap the `modusplant-be` container as follows:

1. Remove any `modusplant-be-previous` left by an interrupted deploy.
2. If `modusplant-be` exists, stop it and rename it to `modusplant-be-previous`.
3. Start the new `modusplant-be` and wait until its readiness health check reports healthy.
4. On success, remove `modusplant-be-previous`, then remove the `ghcr.io/modusplant/backend` images that no container
   uses, along with all dangling images.
5. On failure (`docker run` error, `unhealthy` status, or a container restart), print the new container's last 100 log
   lines, remove it, rename `modusplant-be-previous` (if present) back to `modusplant-be`, start it, and fail the job.