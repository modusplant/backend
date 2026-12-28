---
paths:
  - "src/test/java/kr/modusplant/infrastructure/security/**"
---

# Test Infra Security Details

## 1. Endpoint Authorization Coverage

`EndpointAuthorizationCoverageTest` runs without a Spring context, so `@Profile` is not evaluated, and an endpoint in
`LOCAL_PUBLIC_ENDPOINTS` counts as public regardless of the active profile.
