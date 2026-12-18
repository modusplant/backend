---
paths:
  - "src/test/**"
---

# Test Code Conventions

## Parent Document

- `.claude/documents/term/text-normalization-term.md`

---

## 1. Pure Unit Test Baseline

Unit tests must maintain a pure POJO state. **Do not use** Spring Context (`@SpringBootTest`, `@WebMvcTest`) or Mockito
Extension (`@ExtendWith(MockitoExtension.class)`). Absent path exceptions, every class — services, adapters,
controllers, mappers, value objects, entities — is a pure POJO test.

These path exceptions apply to every area:

- JPA repositories and JPA Stores (`*JpaStore`): use `@RepositoryOnlyContext` to verify DB interaction.
- JPA entities: use `@RepositoryOnlyContext` and `TestEntityManager`, only to verify behavior that JPA manages (e.g. a
  default value set by `@PrePersist`).

This path exception applies to the whole application:

- `ModusplantApplicationTests`: uses `@SpringBootTest`, necessary to verify that the application context starts.

These path exceptions apply only to the named infra:

- `aop`: these two tests use `@SpringBootTest`; every other aspect test advises its target through `AspectJProxyFactory`
  without a Spring context.
  - `ApiLoggingAspectTest`: necessary to verify the trace ID that the tracing of a real request puts in the log.
  - `RedisFailureConversionAspectIntegrationTest`: necessary to verify that the aspect advises the actual
    `RedisTemplate` beans.
- `security`, `component/**`: uses `@SpringBootTest` + `@AutoConfigureMockMvc` + `@MockitoBean` (e.g.
  `AuthorizationFlowTest`).
- `prohibited-word`, `listener/`: uses `ApplicationContextRunner`, necessary to verify that the kill switch decides the
  registration of the listener (`ProhibitedWordAutoAbuseReportEventListenerTest`).

---

## 2. Excluded Classes

Never generate tests for:

- Enum classes that declare no methods besides constructors and accessors
- Exception classes
- Classes that contain only constructors
- Flyway Java migrations under `db/migration`, which run once per database
- Nested builder classes of JPA entities (`*EntityBuilder`) and composite keys (`*KeyBuilder`)
- `SecurityConfig` of the `security` infra

---

## 3. Mocking Strategy

Absent mocking exceptions, all dependent classes, except for the explicit instance containing the method under test,
must be mocked using inline mocking via `Mockito.mock()`. Do not use `@Mock` or `@InjectMocks` annotations.

These mocking exceptions apply:

- `TextNormalizer` is built with the real `Normalizer2` instances of `new Icu4jConfig()`, because its output is the
  ICU4J normalization result itself.
- `ProhibitedWordEngine` is created with such a real `TextNormalizer`, because its matches are computed from the
  normalized views. `ProhibitedWordConfigTest` builds the engine the same way and mocks `JdbcTemplate` to return
  rows of the `prohibited_word` and `allowed_word` tables.

**Servlet mocks** — tests of the filters, handlers, and entry point of the `security` infra outside `component/**`
inline-mock `HttpServletRequest`, `HttpServletResponse`, and `FilterChain`. Where a written response body must be
asserted, stub `response.getWriter()` to return a `PrintWriter` wrapping a `StringWriter`, and assert on the captured
JSON.

---

## 4. REST Controller Unit Test

Covers unit tests that verify method calls, return values, and exceptions by injecting mock dependencies into the
controller instance, without using MockMvc.

---

## 5. Test Method Naming Convention

- **Format:** `testMethodName_givenCondition_willDoAction`
- **Conciseness:** Should not be overly verbose. Use clear and simple language that gets to the heart of the matter.
- **Will-Clause Rules:**
  - **Case 1: No return value (Void):** `..._willProcessAction` (e.g., `willReportAbuse`, `willVerifyRequest`)
  - **Case 2: Return value exists:** `..._willReturnResponse` or `..._willReturnReadModel` (Specify the concrete return
    type name)
    - The return descriptor may be a concrete type name (`..._willReturnString`, `..._willReturnOptional`,
      `..._willReturnTokenPair`) or a primitive value the method returns (`..._willReturnTrue`, `..._willReturnFalse`).
      Do not use a vague noun that is neither (`..._willReturnInfo`, `..._willReturnRepresentative`).
  - **Case 3: Exception occurs:** `..._willThrowException` (Fixed format)

### Grouping Constructs

`@Nested` classes (and any other grouping construct) organize scenarios; they never relax the rules for the leaf tests.
Every `@Test` / `@ParameterizedTest` method inside a `@Nested` class follows the method-naming, display-name, and body
conventions above exactly as a top-level test method does.

---

## 6. Test Method Display Name Convention

- **Coherence:** Must share the same context with the method name. Should not include any additional information beyond
  what the method name implies.
- **Interpretation Rules For The Will-Clause on Method Names:**
  - **Case 1:** `..._willProcessAction` -> `활동 수행`
  - **Case 2:** `..._willReturn<Type>` -> `<Type> 반환`
  - **Case 3:** `..._willThrowException` -> `예외 반환`

---

## 7. Test Body Convention (BDD Style)

Follow the `given-when-then` pattern using `BDDMockito`. A test whose body forms a single phase (e.g. one assertion that
both calls the method and checks its result) carries no `given` / `when` / `then` comment.

- **given:** Define one-time objects required for testing and setup stubbing using `given()`.
- **when:** Execute the specific method under test (assign the return value to a variable if present).
- **then:**
  - Use `Mockito.verify()` to verify that the mock object's methods were called with correct arguments.
  - For exception testing, assert that the exception code returned by `getErrorCode()` — the `*ErrorCode` enum the class
    under test actually throws — matches the expected value. If the thrown exception is a raw `RuntimeException` or a
    JDK exception with no `getErrorCode()` contract, assert the exception type and, where it carries meaning, its
    message instead.

---

## 8. Test Utility (`TestUtils`) Convention

Reuse or create Test Utility classes when instantiating domain objects or models.

### Path Mapping Rule

A test helper lives under the *area root* of the class it supports, mirroring the main-source sub-path (persistence /
framework-plumbing segments such as `framework/outbound/jpa` or `model` may be flattened to their leaf, e.g. `entity`):

| Class under test (`src/main/java/kr/modusplant/...`) | Area root | TestUtils (`src/test/java/kr/modusplant/...`) |
|---|---|---|
| `domains/[DOMAIN]/[SUB_PATH]/[ClassName].java` | `domains/[DOMAIN]` | `domains/[DOMAIN]/common/util/[SUB_PATH]/[ClassName]TestUtils.java` |
| `infrastructure/[INFRA]/[SUB_PATH]/[ClassName].java` | `infrastructure/[INFRA]` | `infrastructure/[INFRA]/common/util/[SUB_PATH]/[ClassName]TestUtils.java` |
| `shared/[AREA]/[SUB_PATH]/[ClassName].java` | `shared/[AREA]` | `shared/[AREA]/common/util/[SUB_PATH]/[ClassName]TestUtils.java` |
| `shared/library/[LIB]/[SUB_PATH]/[ClassName].java` | `shared/library/[LIB]` | `shared/library/[LIB]/common/util/[SUB_PATH]/[ClassName]TestUtils.java` |

The area root is the first package level that owns a `common/` folder: one segment under `domains/` and
`infrastructure/`; one under `shared/`, except `shared/library/[LIB]`. Shared parameter constants follow the same
mapping into `.../common/constant/`.

### Common Constraints for TestUtils
- **Type:** Must be an `interface`.
- **Naming:** `[Target Class Name] + TestUtils`
- **Parameter Sources:** Actively reuse existing constant fields from the area's own `common/constant` path, and any
  other `common/constant` path the test legitimately depends on. If missing, create them.

### Categorized Strategy

Whether the state of the target class can change after its creation decides its group, not the package it sits in.

#### Group A: Immutable/Data Objects (Fields)
- **Applies to:** classes without a state-changing method, even if they expose a builder (e.g. value objects, domain
  events, read models, records, composite keys, and aggregates that never change state).
- **Rule:** Define as `public static final` fields. Only when each test must pass a different value (e.g. its own
  analysis time), define a `default` method that takes the value as a parameter, named as in Group B.
- **Naming:** `test + [Target Class Name]`
- **Example:**
  ```java
  public interface PostAbuseReportApproveRecordTestUtils {
    PostAbuseReportApproveRecord testPostAbuseReportApproveRecord =
            new PostAbuseReportApproveRecord(TEST_POST_ULID);
  }
  ```

#### Group B: Mutable/Stateful Objects (Methods)
- **Applies to:** classes with a state-changing method (e.g. aggregates that change state), and JPA entities, whose
  state JPA changes.
- **Rule:** Define as `default` methods to allow flexible creation or parameter alteration.
- **Naming:** `create + [Target Class Name]`
  - *Note:* If multiple methods with different parameters are required to return various states, append parameter
    characteristics to the method name (e.g., `createMemberWithId`, `createSearchPostWithKeyword`).
- **Example:**
  ```java
  public interface PostAbuseReportDashboardEntityTestUtils extends PostEntityTestUtils {
      default PostAbuseReportDashboardEntityBuilder createPostAbuseReportDashboardUncheckedEntityBuilder() {
          return PostAbuseReportDashboardEntity.builder()
                  .status(AbuseReportStatus.UNCHECKED)
                  .firstReportedAt(TEST_REPORT_CREATED_AT)
                  .lastReportedAt(TEST_REPORT_CREATED_AT);
      }

      // ...
  }
  ```

---

## 9. Repository Test Policy

### jOOQ Repositories

- Applies to every class that builds SQL with a `DSLContext`, both `*JooqRepository` and `*JooqAdapter`.
- Build the `DSLContext` over jOOQ's `MockConnection` and `MockDataProvider` (`org.jooq.tools.jdbc`) instead of mocking
  it with Mockito. `StatementRecordingDataProvider` returns prepared results and records each executed statement.
- Assert on the bound values, the SQL conditions that decide the result, and the mapping of the returned `Result`.
- A jOOQ result mapper is a real instance, because the test verifies the mapping.

### Redis Repositories

- Mock `StringRedisTemplate` and the operations object it returns (e.g. `ValueOperations`), and assert on the composed
  keys, the stored values, and the TTL.
- For a bulk deletion, stub `scan` with an iterator-backed mocked `Cursor` per key pattern, and record each `unlink`
  batch as a copy at call time.
- For a repository that falls back to the DB, also mock the JPA repository, and assert whether a cache miss reads the DB
  and populates the cache.
- `RedisFailureConversionAspect` does not advise the mock, so a `DataAccessException` stubbed on it is not converted to
  `ConnectionFailedException`; only the tests of that aspect cover the conversion.

---

## 10. Post-Generation Verification

Once test codes are generated, they must be verified and validated by running them.
