---
paths:
  - "src/test/java/kr/modusplant/infrastructure/security/**"
---

# Test Infra Security Details

## 1. Endpoint Authorization Coverage

`EndpointAuthorizationCoverageTest` (at the area test root) is a pure reflection/classpath-scan test with no Spring
context, so `@Profile` is not evaluated and a `LOCAL_PUBLIC_ENDPOINTS` entry counts as public regardless of the active
profile. It compares each public-endpoint pattern against the mapping template (e.g. `/{postId}`), so it drops the
`:regex` part of each `{name:regex}` path variable in the pattern before matching.
