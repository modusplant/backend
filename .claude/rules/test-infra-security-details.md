---
paths:
  - "src/test/java/kr/modusplant/infrastructure/security/**"
---

# Security Infra Test Conventions

## 1. Excluded Classes

- `config/SecurityConfig`

---

## 2. Pure Unit Test Path Exceptions

- `component/**`: uses `@SpringBootTest` + `@AutoConfigureMockMvc` + `@MockitoBean`. Evidence: `AuthorizationFlowTest`,
  `NormalLoginAuthenticationFlowTest`, `NormalLogoutFlowTest`.

---

## 3. Servlet Mock Pattern

Filters, handlers, and the entry point outside `component/**` stay pure-POJO:
`HttpServletRequest`/`HttpServletResponse`/`FilterChain` are inline-mocked via `Mockito.mock()`. Where a written
response body must be asserted, stub `response.getWriter()` to return a `PrintWriter` wrapping a `StringWriter` and
assert on the captured JSON.

---

## 4. Endpoint Authorization Coverage

`EndpointAuthorizationCoverageTest` (at the area test root) is a pure reflection/classpath-scan test with no Spring
context, so `@Profile` is not evaluated and a `LOCAL_PUBLIC_ENDPOINTS` entry counts as public regardless of the active
profile. It compares each public-endpoint pattern against the mapping template (e.g. `/{postId}`), so it drops the
`:regex` part of each `{name:regex}` path variable in the pattern before matching.
