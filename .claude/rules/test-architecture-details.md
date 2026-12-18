---
paths:
  - "src/test/**"
---

# Test Architecture Details

## 1. Pure Unit Test Baseline

Unit tests must maintain a pure POJO state. **Do not use** Spring Context (`@SpringBootTest`, `@WebMvcTest`) or Mockito
Extension (`@ExtendWith(MockitoExtension.class)`). Absent path exceptions, every class — services, adapters,
controllers, mappers, value objects, entities — is a pure POJO test.

---

## 2. Excluded Classes

Never generate tests for:

- Enum classes that declare no methods besides constructors and accessors
- Exception classes
- Classes that contain only constructors
- Flyway Java migrations under `db/migration`, which run once per database
- Nested builder classes of JPA entities (`*EntityBuilder`) and composite keys (`*KeyBuilder`)

---

## 3. Mocking Strategy

All dependent classes, except for the explicit instance containing the method under test, must be mocked using inline
mocking via `Mockito.mock()`. Do not use `@Mock` or `@InjectMocks` annotations.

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

The Group A / Group B split below is a **classification rule**, not a path list — apply it to whatever subpackages a
given area actually has. Absent a pre-computed path list, derive the split directly from the actual package layout.

#### Group A: Immutable/Data Objects (Fields)
- **Applies to:** value objects, domain events, read models, records (request/response/model/ jOOQ-record/composite-key
  — anything constructed once and not mutated afterward, even if it exposes a builder), and similar data carriers.
- **Rule:** Define as `public static final` fields.
- **Naming:** `test + [Target Class Name]`
- **Example:**
  ```java
  public interface PostAbuseReportApproveRecordTestUtils {
    PostAbuseReportApproveRecord testPostAbuseReportApproveRecord =
            new PostAbuseReportApproveRecord(TEST_POST_ULID);
  }
  ```

#### Group B: Mutable/Stateful Objects (Methods)
- **Applies to:** aggregates, entities (domain-level and JPA), and other classes with intent-named mutation methods or
  lifecycle callbacks.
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

## 9. Per-Area Test Rule Sections

- **Exception Assertions:** the `*ErrorCode` enum that the area's exception assertions (§7) check `getErrorCode()`
  against.
- **Excluded Classes:** classes excluded in addition to §2.
- **Pure Unit Test Path Exceptions:** paths whose tests may use a real Spring context, `TestEntityManager`, or a real DB
  instead of a pure POJO test (§1).
- **Mocking Exceptions:** dependencies built from real instances instead of mocks (§3), with the reason.
- **Servlet Mock Pattern:** how filters, handlers, and entry points outside the path exceptions mock servlet objects.
- **Repository Test Policy:** per repository kind and its package, one of the policies below, with its evidence (an
  existing test file, or its absence):
  - `excluded` — no test is generated.
  - `integration-test` — `@SpringBootTest` with a real `DSLContext` and seeded test data (via a test data helper);
    `DSLContext` is never mocked. Only genuinely time-dependent behavior (e.g. `LocalDateTime.now()`) is controlled via
    `Mockito.mockStatic`.
  - `unit-test (jOOQ MockConnection/MockDataProvider)` — a `DSLContext` built over jOOQ's own
    `MockConnection`/`MockDataProvider` (`org.jooq.tools.jdbc`), asserting on bound parameters and returned `Result`s.
    No Spring context, and `DSLContext` itself is never Mockito-mocked.
  - `unit-test (mocked StringRedisTemplate)` — a pure unit test that Mockito-mocks `StringRedisTemplate` and the
    `ValueOperations` returned by `opsForValue()`, asserting on the composed key strings and the TTL. No Spring context.
    `RedisFailureConversionAspect` does not advise the mock, so a `DataAccessException` stubbed on it is not converted
    to `ConnectionFailedException`; only the tests of that aspect cover the conversion.
- **TestUtils:** shared constant paths (§8 Parameter Sources), relative to `kr/modusplant/`, and Group A / Group B path
  lists (§8 Categorized Strategy), relative to the area root under `src/main/java/kr/modusplant/`.

---

## 10. Post-Generation Verification

Once test codes are generated, they must be verified and validated by running them.
