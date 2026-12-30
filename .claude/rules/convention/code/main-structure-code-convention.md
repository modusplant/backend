---
paths:
  - "src/main/java/**"
---

# Main Structure Code Conventions

The code structure that each component takes when it is implemented.

---

## 1. Common Structures

**Supertypes** — a class in a domain's `framework/` directory or in a `persistence/` directory is used directly, without
an interface in the same directory that exists only to be its supertype.

**Spring Bean** — receives its dependencies through its constructor: Lombok `@RequiredArgsConstructor` over `final`
fields, or a handwritten constructor when a parameter carries `@Qualifier` or the constructor derives a field from its
parameters. Only a property value may instead be injected directly into a non-`final` field with `@Value`.

**Static-Only Class** (constants, helpers) — `final` with a `private` constructor, handwritten or
`@NoArgsConstructor(access = AccessLevel.PRIVATE)`.

**Error Codes** — an `*ErrorCode` enum takes its HTTP status from `HttpStatus.*.value()`, and its message ends with
neither a period nor whitespace (e.g. `게시글을 찾을 수 없습니다`).

**Identifiers** — an entity identifier is a UUID v4, a ULID (via `ulid-creator`), or a DB-managed identity (serial),
depending on the entity.

**Configuration Properties** — a `@ConfigurationProperties` record, registered by the `@ConfigurationPropertiesScan` of
`ModusplantApplication`; one whose components carry Bean Validation constraints is `@Validated`.

---

## 2. Domain Structures

Every path is relative to the directory of a domain.

### 2.1 domain/

**Aggregate** (`domain/aggregate/`):
- `@AllArgsConstructor(AccessLevel.PRIVATE)` + `static create(...)` factory with internal null checks
- `equals`/`hashCode` via Apache Commons `EqualsBuilder`/`HashCodeBuilder`

**Entity** (`domain/entity/`):
- `protected` constructor + `static create()` factory
- Optional entities: the entity's null-object subclass, a singleton `Empty*` class under `domain/entity/nullobject/`

**Value Object** (`domain/vo/`):
- Private constructor + `static create(...)` factory that validates its input
- `equals`/`hashCode` via Apache Commons `EqualsBuilder`/`HashCodeBuilder`
- Optional VOs (blank/null input allowed): `create()` returns the VO's null-object subclass
  (`domain/vo/nullobject/Empty*`), a singleton whose `getValue()` returns `null`, or, when the parent VO's value is of a
  primitive type, a value unique to that class that the parent VO's `create(...)` cannot produce (e.g. `-1` for a
  similarity in `[0, 1]`); the parent VO carries `@NoArgsConstructor(access = AccessLevel.PROTECTED, force = true)` so
  the subclass can extend it
- No factory other than `create(...)` returns the null object; a value required in one context and optional in another
  is two VOs, a required one and an optional one
- ID VOs (wrapping an identifier): may name factories after their input or action instead of `create(...)`, such as
  `fromUuid(UUID)`, `fromString(String)`, and `generate()` issuing a new identifier
- A string-input factory of a UUID or ULID VO validates the input against the fixed `Regex` pattern of its identifier
  format

**Domain Events** (`domain/event/`):
- `@RequiredArgsConstructor(access = AccessLevel.PRIVATE)` + `static create(...)` factory that validates the required
  fields

### 2.2 usecase/

**Records** (`usecase/record/`):
- Java records carrying raw types
- A record serving one version of an operation that has an API version after `v1` ends with `_V{n}` (e.g.
  `MemberProfileOverrideRecord_V4`)

**Request DTOs** (`usecase/request/`):
- Java records carrying Bean Validation annotations and Swagger `@Schema`

**Response DTOs** (`usecase/response/`):
- Java records

**Read Models** (`usecase/model/`):
- Java records

### 2.3 adapter/

**Controller** (`adapter/controller/`) — `@Service`

**Helper** (`adapter/helper/`) — `@Component`

**Event Listener** (`adapter/listener/`) — `@Component`

**Mapper** (`adapter/mapper/`) — `@Component`; implements the mapper port

**Translator** (`adapter/translator/`) — `@Component`

### 2.4 framework/

**REST Controller** (`framework/inbound/web/rest/`) — `@RestController @RequiredArgsConstructor`:
- `@Validated` is required when a method parameter carries a Bean Validation constraint or `@Valid`
- Response bodies are built with `DataResponse`, except a 304 response (headers only)
- An endpoint whose path carries a member UUID calls `SecurityAssertionUtils.requireSelf(callerUuid, memberUuid)` before
  delegating, so a caller can reach only their own member resource
- The versions of an operation that has an API version after `v1` are separate methods of one controller, each ending
  with `_v{n}` (e.g. `gatherByPost_v1`, `gatherByPost_v2`). The class-level `@RequestMapping` of that controller
  carries no version, and each method's mapping carries its own `/v{n}/`. An adapter Controller method serving one
  version ends with the same suffix, unless its versioned record already tells the version.
- An endpoint served by a Spring Security filter is declared as an empty dummy method documented with Javadoc, so it
  still appears in Swagger
- `consumes = MediaType.MULTIPART_FORM_DATA_VALUE` is declared only on a method that binds a `MultipartFile` or
  `List<MultipartFile>` through `@RequestPart`
- Swagger: `@Tag`, `@Operation`, `@Parameter`, `@Schema`

**HTTP Cache** (`framework/inbound/web/cache/`):
- The outcome of evaluating the conditional request headers is carried in a dedicated record
- The ETag is built from the `getETagSource()` method of the JPA entity backing the resource, except in logic that does
  not need to consider the changes of that entity, which composes the ETag source directly

**jOOQ Repository** (`framework/outbound/jooq/repository/`) — `@Repository`; uses `DSLContext` directly:
- Queries through the jOOQ classes generated under `build/generated/sources/jooq/main` in the `kr.modusplant.jooq`
  package

**JPA Entity** (`framework/outbound/jpa/entity/`) —
`@Entity @Table @NoArgsConstructor(access = AccessLevel.PROTECTED) @Getter`:
- Table name from a `TableName` constant
- Auditing timestamp columns via `@CreatedDate` / `@LastModifiedDate`; an entity with either carries
  `@EntityListeners(AuditingEntityListener.class)`, without which the columns stay unset
- No setters; state changes go through intent-named mutation methods
- Associations declare `foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT)` and cascade only `PERSIST` and `MERGE`,
  never `CascadeType.REMOVE`, `CascadeType.ALL`, `orphanRemoval`, or `@OnDelete`, because the flow that deletes a row
  deletes its related rows explicitly
- An entity with more than 4 fields has a manual static nested builder
- `equals`/`hashCode` via Apache Commons `EqualsBuilder`/`HashCodeBuilder`

**Composite Key** (`framework/outbound/jpa/compositekey/`) — plain class implementing `Serializable`, paired 1:1 with an
`@IdClass` entity

**Entity Record** (`framework/outbound/jpa/entity/record/`) — `*EntityRecord` Java record:
- The entity field mapping the JSON column carries `@JdbcTypeCode(SqlTypes.JSON)` and holds the record or a `List` of it
- Carries raw types only, so the JSON stored in the column holds no domain VO

**JPA Repository** (`framework/outbound/jpa/repository/`) — `@Repository`; Spring Data JPA interface

**Repository Adapter** (`framework/outbound/`) — `@Repository @RequiredArgsConstructor`; implements usecase repository
ports directly:
- A lookup that must return a value throws an exception when the row is absent; a state check runs only after the row's
  existence is verified, so it always returns a boolean. A state check that runs an exists query through a jOOQ
  Repository leaves this verification to its caller.

**Redis Repository** (`framework/outbound/redis/`) — stores its entries through a `StringRedisTemplate`:
- A bulk read or deletion walks the keys with a cursor-based `SCAN`, never `KEYS`, and reads or deletes the matches in
  fixed-size batches

**Repository Parameter** — the parameters and return types of a repository:
- A Repository Adapter, a Redis Repository, and the usecase ports they implement use domain VOs, Entities, and
  Aggregates, and a raw type only for a value that no VO represents. A value that only a VO of another domain represents
  also stays a raw type.
- Every other repository uses raw types, and no domain VOs, Entities, or Aggregates. A JPA Repository also uses JPA
  entities and composite keys.
- Every repository may use enums and the usecase types that carry query results (e.g. Read Models).

**Scheduler** (`framework/outbound/scheduler/`) — `@Component`

---

## 3. Infra Structures

Every path is relative to the directory of an infra.

**Class Placement** — in an infra whose own name is not a kind of class, a class sits in the directory named after its
kind (e.g. `listener/` for event listeners, `service/` for services). It may instead sit directly in the directory of
its infra in either of these cases:
- It is the only class of its kind in the infra, and its name is the infra name plus the suffix of its kind (e.g.
  `<Infra>RestController`).
- No infra has a directory for its kind of class, and its name starts with the infra name (e.g. `<Infra>Engine`).

In an infra whose own name is a kind of class (`advice`, `aop`, `config`), a class of that kind sits directly in the
directory of the infra or in a directory named after its concern (e.g. `aop/logging/`).

**Shared Patterns** — a class in one of these directories follows the patterns of the domain directory beside it:

| Infra directory | Domain directory |
|---|---|
| `listener/` | `adapter/listener/` (§2.3) |
| `web/rest/` | `framework/inbound/web/rest/` (§2.4) |
| `persistence/jpa/`, `persistence/redis/` | `framework/outbound/jpa/`, `framework/outbound/redis/` (§2.4) |
| `scheduler/` | `framework/outbound/scheduler/` (§2.4) |

A library under `shared/library/` keeps its persistence classes in its own `persistence/` directory, with the same
patterns.

**Service** (`service/`) — `@Service`

**Model** (`model/`):
- May have query methods, which return a value derived only from the data the class carries, without changing any state
  (e.g. whether a text it carries contains a specific character)

**JPA Store** (`persistence/jpa/repository/`) — `@Repository @RequiredArgsConstructor`; `*JpaStore` class:
- Implements no repository port; its callers depend on it directly

**Security** (`infrastructure/security/`):
- Filter (`filter/`): extends `OncePerRequestFilter` for a cross-cutting, always-run concern (JWT parsing/verification,
  chain-wide exception translation), or `AbstractAuthenticationProcessingFilter` when dedicated to intercepting one
  login endpoint. A token-based filter is named `Jwt*Filter`, any other a plain descriptive `*Filter` (e.g.
  `EmailPasswordAuthenticationFilter`).
- Handler (`handler/`): its name mirrors the single Spring Security handler interface it implements
  (`*SuccessHandler`, `*FailureHandler`, `*LogoutHandler`), and the `WriteResponse*` prefix marks one that writes a JSON
  body directly rather than redirecting.
- Model (`model/`): the `Default*` prefix marks a principal or token of the email-password login (e.g.
  `DefaultUserDetails`), and a login request DTO takes a plain `*Request` suffix (e.g. `NormalLoginRequest`).
- Exception (`exception/`): extends `BusinessAuthenticationException`, so the login failure handler can tell a business
  failure from any other `AuthenticationException`, and is named after its business condition (`Banned*`, `Inactive*`,
  `Withdrawn*`, `BadCredential*`, `AccountState*`).

---

## 4. Sensitive-Data Masking

- A class whose `toString()` includes a field holding a sensitive value (email, password, token, auth code) masks
  every such value via `shared/util/MaskUtils`, whether that `toString()` is handwritten, generated by Lombok
  `@ToString`/`@Data`, or a `record`'s implicit one. A class whose `toString()` includes no field (e.g. one inheriting
  `Object.toString()`) needs no override.
- A presigned PUT URL is a sensitive value; a presigned GET URL is not, because responses hand it to the viewer to
  display the file.
- A log statement printing such a value masks it via the same `MaskUtils` helpers.

---

## 5. Endpoint–`SecurityConfig` Sync

`infrastructure/security/SecurityConfig` matches endpoints by hard-coded URL patterns, so it is updated in the
same change as the endpoint:

- **New endpoint:** a permit-all endpoint is registered under its `HttpMethod` in `SecurityConfig.PUBLIC_ENDPOINTS`
  (`LOCAL_PUBLIC_ENDPOINTS` for a `local`-only one); every other endpoint carries a method-security annotation
  (`@PreAuthorize`/`@PostAuthorize`/`@Secured`). A controller whose endpoints sit under `/api/admin/**` carries
  `@PreAuthorize("hasAuthority('ADMIN')")` on the class.
- **Changed URL or HTTP method:** every pattern that matches the endpoint is updated.
- **Removed endpoint:** its public-endpoint entry is removed, unless another endpoint still matches the pattern.

`EndpointAuthorizationCoverageTest` catches only an endpoint with neither an annotation nor a matching public-endpoint
entry; no test enforces the other conditions.
