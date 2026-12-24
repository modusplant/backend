---
paths:
  - "src/main/java/**"
---

# Main Code Conventions

## Parent Document

- `.claude/documents/term/prohibited-word-abuse-report-term.md`
- `.claude/documents/term/communication-content-comment-term.md`

---

## 1. Common Patterns

### 1.1 Dependencies

**Dependency Direction** — among the domain layers, which §2 lists from the innermost to the outermost, a class depends
only on classes of its own layer or an inner one, whether in its own domain or another.

**Infra Dependency on Domains** — an infra depends only on the domain classes under `framework/outbound/jooq/` and
`framework/outbound/jpa/`. `WebConfig` may also depend on the domain enums that request parameters bind to, because it
registers a converter for each of those types.

**Exempt Classes** — a class of any area or layer may depend on these classes regardless of the two rules above:
- `*Event`, because the consumers of an event can belong to any area
- `*Task`, because the publishers of a task can belong to any area
- `*ErrorCode`, because the same failure can occur in any area

### 1.2 Classes

**Supertypes** — a class in a domain's `framework/` directory or in a `persistence/` directory is used directly, without
an interface in the same directory that exists only to be its supertype

**Shared Supertypes** (`supers/`) — a supertype that several classes of one directory share sits in the `supers/`
directory under it: an empty marker interface of response DTOs that one method returns as different concrete types, or
a base interface of mappers or JPA repositories.

**Spring Bean** — receives its dependencies through its constructor: Lombok `@RequiredArgsConstructor` over `final`
fields, or a handwritten constructor when a parameter carries `@Qualifier` or the constructor derives a field from its
parameters. Only a property value may instead be injected directly into a non-`final` field with `@Value`.

**Static-Only Class** (constants, helpers) — `final` with a `private` constructor, handwritten or
`@NoArgsConstructor(access = AccessLevel.PRIVATE)`.

**Class Name Suffixes**:
- `*ErrorCode`: an implementation of the `ErrorCode` interface
- `*Event`: an event of the event-driven architecture; its publisher does not know its consumers
- `*Holder`: a Spring bean that holds other beans and is the entry point to them; it also exposes a held bean through a
  static accessor when static code, which cannot receive a bean by injection, needs that bean
- `*Task`: an instruction for a specific class to carry out work; its publisher knows its consumer
- `*Utils`: a static-only class providing a set of static methods, holding no state

**Events and Tasks** — side effects are decoupled through `*Event` and `*Task` plain objects published through Spring's
`ApplicationEventPublisher`: events (e.g. abuse-report dashboards, notifications) in a domain's `domain/event/`,
`infrastructure/<infra>/event/`, and `shared/library/<library>/event/`, and tasks (e.g. image removal, access-token
blacklisting) in the matching `task/` directories.

**Error Codes** — an `*ErrorCode` enum takes its HTTP status from `HttpStatus.*.value()`, and its message ends with
neither a period nor whitespace (e.g. `게시글을 찾을 수 없습니다`). A domain failure that no shared kernel exception
(`shared/exception/`) fits (e.g. a soft-deleted target comment) throws a domain-local exception extending the
shared `BusinessException`.

**Pending Files** — the code that issues a presigned upload URL registers its file key through
`PendingFileService.trackPendingFiles`, and the code that saves the data referring to the file removes the key through
`untrackPendingFiles`, because a file whose key stays registered is deleted as an abandoned upload.

**Redis Failures** — a `DataAccessException` that a Redis call throws is rethrown as `ConnectionFailedException` with
`GeneralErrorCode.CONNECTION_FAILED` by `RedisFailureConversionAspect`, which advises every `RedisTemplate` bean and the
operations objects and cursors obtained from it. The code making the call therefore does not convert the exception
itself.

**Identifiers** — an entity identifier is a UUID v4, a ULID (via `ulid-creator`), or a DB-managed identity (serial),
depending on the entity.

**Configuration Properties** — a `@ConfigurationProperties` record, registered by the `@ConfigurationPropertiesScan` of
`ModusplantApplication`; one whose components carry Bean Validation constraints is `@Validated`.

---

## 2. Domain Patterns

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

**Repository Ports** (`usecase/port/repository/`):
- Parameters use domain VOs/Aggregates — no JPA entities or jOOQ records

**Records** (`usecase/record/`):
- Java records for REST Controller → adapter Controller data transfer, carrying raw types; the adapter converts them to
  domain VOs
- A record serving one version of an operation that has an API version after `v1` ends with `_V{n}` (e.g.
  `MemberProfileOverrideRecord_V4`)

**Request DTOs** (`usecase/request/`):
- Java records carrying Bean Validation annotations and Swagger `@Schema`; deserialized directly from external input
- The REST Controller may pass one to the adapter Controller as it is, in place of a record

**Response DTOs** (`usecase/response/`):
- Java records

**Read Models** (`usecase/model/`):
- Java records optimized for specific views; direct targets of jOOQ query mapping

### 2.3 adapter/

The layer may depend on `shared.library`, because it belongs to `shared`.

**Controller** (`adapter/controller/`) — `@Service`:
- Receives usecase inputs, converts them to domain VOs, calls the repository ports, and returns the results

**Helper** (`adapter/helper/`) — `@Component`:
- `*ValidationHelper`: precondition checks through the repository ports of its own domain
- `*IOHelper`: external I/O (e.g. S3)

**Event Listener** (`adapter/listener/`) — `@Component`

**Mapper** (`adapter/mapper/`) — `@Component`; implements the mapper port

**Translator** (`adapter/translator/`) — `@Component`; abstracts calls to external systems and other domains:
- Code of this layer that uses a class of another domain, other than the exempt classes of §1.1, sits in a translator,
  including a precondition check through a repository port of that domain.
- `domains/account/shared/` is common to the domains under `domains/account/`, so it is not another domain to them.

### 2.4 framework/

**REST Controller** (`framework/inbound/web/rest/`) — `@RestController @RequiredArgsConstructor`:
- `@Validated` is required when a method parameter carries a Bean Validation constraint or `@Valid`
- HTTP concerns only (request parsing, validation, response serialization); delegates to the adapter Controller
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
- Evaluates `If-None-Match` / `If-Modified-Since` request headers against the resource's current ETag and last-modified
  timestamp; the outcome is carried in a dedicated record
- The ETag is built from the `getETagSource()` method of the JPA entity backing the resource, except in logic that does
  not need to consider the changes of that entity, which composes the ETag source directly

**jOOQ Repository** (`framework/outbound/jooq/repository/`) — `@Repository`; uses `DSLContext` directly:
- Serves bulk reads, aggregations, complex joins (avoiding N+1 queries), paginated read models, and bulk cascade deletes
  that JPA cascade cannot express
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

**Entity Record** (`framework/outbound/jpa/entity/record/`) — `*EntityRecord` Java record holding the value of one JSON
column of a JPA entity, or one element of a JSON array column:
- The entity field mapping the column carries `@JdbcTypeCode(SqlTypes.JSON)` and holds the record or a `List` of it
- Carries raw types only, so the JSON stored in the column holds no domain VO
- Used only by JPA entities and the classes that build them

**JPA Repository** (`framework/outbound/jpa/repository/`) — `@Repository`; Spring Data JPA interface serving simple DML
and writes through Hibernate dirty checking

**Repository Adapter** (`framework/outbound/`) — `@Repository @RequiredArgsConstructor`; implements
usecase repository ports directly, in one of three kinds by what it is built over:
- `*RepositoryAdapter` (`framework/outbound/`): combines JPA and jOOQ repositories
- **JPA Repository Adapter**: `*RepositoryJpaAdapter` (`framework/outbound/jpa/repository/`), over the injected Spring
  Data JPA repositories (other domains' included) and JPA mappers
- **jOOQ Repository Adapter**: `*RepositoryJooqAdapter` (`framework/outbound/jooq/repository/`), over jOOQ alone
- A lookup that must return a value throws an exception when the row is absent; a state check runs only after the row's
  existence is verified, so it always returns a boolean

**Redis Repository** (`framework/outbound/redis/`) — implements a usecase cache port, storing its entries through a
`StringRedisTemplate`:
- Redis serves multi-purpose caching (e.g. concurrency control) and the JWT access-token blacklist
- A bulk read or deletion walks the keys with a cursor-based `SCAN`, never `KEYS`, and reads or deletes the matches in
  fixed-size batches

**Scheduler** (`framework/outbound/scheduler/`) — `@Component`; runs `@Scheduled` jobs

---

## 3. Infra Patterns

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
| `web/rest/` | `framework/inbound/web/rest/` (§2.4), delegating to a service of the infra instead of an adapter Controller |
| `persistence/jpa/`, `persistence/redis/` | `framework/outbound/jpa/`, `framework/outbound/redis/` (§2.4), without the ports and repository adapters |
| `scheduler/` | `framework/outbound/scheduler/` (§2.4) |

**Service** (`service/`) — `@Service`; uses persistence classes (domains' included) directly.

A library under `shared/library/` keeps its persistence classes in its own `persistence/` directory, with the same
patterns.

**Model** (`model/`) — a class that only carries data between classes, such as a record, a request or response body, or
an authentication principal:
- May have query methods, which return a value derived only from the data the class carries, without changing any state
  (e.g. whether a text it carries contains a specific character)

**JPA Store** (`persistence/jpa/repository/`) — `@Repository @RequiredArgsConstructor`; `*JpaStore` class that combines
the injected Spring Data JPA repositories (domains' included) into the persistence operations of its infra:
- Implements no repository port; its callers depend on it directly

**Security** (`infrastructure/security/`):
- Filter (`filter/`): extends `OncePerRequestFilter` for a cross-cutting, always-run concern (JWT parsing/verification,
  chain-wide exception translation), or `AbstractAuthenticationProcessingFilter` when dedicated to intercepting one
  login endpoint. A token-based filter is named `Jwt*Filter`, any other a plain descriptive `*Filter` (e.g.
  `EmailPasswordAuthenticationFilter`).
- Handler (`handler/`): its name mirrors the single Spring Security handler interface it implements
  (`*SuccessHandler`, `*FailureHandler`, `*LogoutHandler`), and the `WriteResponse*` prefix marks one that writes a JSON
  body directly rather than redirecting.
- Model (`model/`): the `Default*` prefix marks a principal or token of the normal (non-social) login (e.g.
  `DefaultUserDetails`), and a login request DTO takes a plain `*Request` suffix (e.g. `NormalLoginRequest`).
- Exception (`exception/`): extends `BusinessAuthenticationException`, so the login failure handler can tell a business
  failure from any other `AuthenticationException`, and is named after its business condition (`Banned*`, `Inactive*`,
  `Withdrawn*`, `BadCredential*`, `AccountState*`).

---

## 4. Shared Kernel Patterns

Every path is relative to `shared/kernel/`.

**Inspector** (`inspector/`) — an interface (e.g. `ProhibitedWordInspector`) that `shared` code calls and a class
outside `shared` implements (e.g. `ProhibitedWordHolder`), so `shared` never depends on another top-level package.

**Validator** (`validator/`) — a Spring bean that runs the checks on a value object that its static `create` method
cannot run, for two reasons:
- The check needs another Spring bean (e.g. an Inspector), which a static method cannot have injected.
- The check applies only to a value a user newly submits, while the JPA mappers also call `create` to restore a value
  already stored in the DB.

Code that receives a new value from a user calls the validator right after `create`; code that restores a stored value
does not call it.

---

## 5. Sensitive-Data Masking

- A class whose `toString()` includes a field holding a sensitive value (email, password, token, auth code) masks
  every such value via `shared/util/MaskUtils`, whether that `toString()` is handwritten, generated by Lombok
  `@ToString`/`@Data`, or a `record`'s implicit one. A class whose `toString()` includes no field (e.g. one inheriting
  `Object.toString()`) needs no override.
- A presigned PUT URL is a sensitive value, because anyone holding it can write to storage until it expires; a
  presigned GET URL is not, because responses hand it to the viewer to display the file.
- A log statement printing such a value masks it via the same `MaskUtils` helpers.

---

## 6. Endpoint–`SecurityConfig` Sync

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
