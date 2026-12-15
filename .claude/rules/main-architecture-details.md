---
paths:
  - "src/main/java/**"
---

# Main Architecture Details

## 1. Layer Patterns

Each pattern applies wherever the area has that layer.

**Dependency Direction** — among the domain layers, ordered `framework/` → `adapter/` → `usecase/` → `domain/`, a class
depends only on classes of its own layer or a later one, whether in its own domain or another.

**Infra Root Placement** — in an infra, the only class of a layer may sit directly in `infrastructure/<area>/` instead
of its layer's directory, if its name is the area name plus the suffix of its kind (e.g. `<Area>RestController`).

### 1.1 domain/

An infra has no `domain/` layer.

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

### 1.2 usecase/

An infra has no `usecase/` layer.

**Repository Ports** (`usecase/port/repository/`):
- Parameters use domain VOs/Aggregates — no JPA entities or jOOQ records

**Records** (`usecase/record/`):
- Java records for REST Controller → adapter Controller data transfer, carrying raw types; the adapter converts them to
  domain VOs

**Request DTOs** (`usecase/request/`):
- Java records carrying Bean Validation annotations and Swagger `@Schema`; deserialized directly from external input
- The REST Controller may pass one to the adapter Controller as it is, in place of a record

**Response DTOs** (`usecase/response/`):
- Java records

**Read Models** (`usecase/model/`):
- Java records optimized for specific views; direct targets of jOOQ query mapping

### 1.3 adapter/

An infra has no `adapter/` layer. The layer may depend on `shared.library`, because it belongs to `shared`.

**Controller** (`adapter/controller/`) — `@Service`:
- Receives usecase inputs, converts them to domain VOs, calls the repository ports, and returns the results

**Helper** (`adapter/helper/`) — `@Component`:
- `*ValidationHelper`: precondition checks through the repository ports
- `*IOHelper`: external I/O (e.g. S3)

**Event Listener** (`adapter/listener/`) — `@Component`

**Mapper** (`adapter/mapper/`) — `@Component`; implements the mapper port

**Translator** (`adapter/translator/`) — `@Component`; abstracts calls to external systems

### 1.4 framework/ and persistence/

**Persistence Root** — the directory that holds the persistence classes of a domain, an infra, or a library
under `shared/library/`, written as `<persistence-root>` in the paths below:

| Area | `<persistence-root>` |
|---|---|
| Domain | `framework/outbound` |
| Infra with `framework/inbound/` | `framework/outbound` |
| Infra without `framework/inbound/` | `persistence` |
| Library under `shared/library/` | `persistence` |

**REST Controller** (`framework/inbound/web/rest/`) — `@RestController @RequiredArgsConstructor`:
- `@Validated` is required when a method parameter carries a Bean Validation constraint or `@Valid`
- HTTP concerns only (request parsing, validation, response serialization); delegates to the adapter Controller in a
  domain, and to a `@Service` class of its area in an infra
- Response bodies are built with `DataResponse`, except a 304 response (headers only)
- An endpoint whose path carries a member UUID calls `SecurityAssertionUtils.requireSelf(callerUuid, memberUuid)` before
  delegating, so a caller can reach only their own member resource
- An endpoint served by a Spring Security filter is declared as an empty dummy method documented with Javadoc, so it
  still appears in Swagger
- `consumes = MediaType.MULTIPART_FORM_DATA_VALUE` is declared only on a method that binds a `MultipartFile` or
  `List<MultipartFile>` through `@RequestPart`
- Swagger: `@Tag`, `@Operation`, `@Parameter`, `@Schema`

**HTTP Cache** (`framework/inbound/web/cache/`):
- Evaluates `If-None-Match` / `If-Modified-Since` request headers against the resource's current ETag and last-modified
  timestamp; the outcome is carried in a dedicated record
- The ETag is built from the `getETagSource()` method of the JPA entity backing the resource

**jOOQ Repository** (`framework/outbound/jooq/repository/`) — `@Repository`; uses `DSLContext` directly:
- Serves bulk reads, aggregations, complex joins (avoiding N+1 queries), paginated read models, and bulk cascade deletes
  that JPA cascade cannot express
- Queries through the jOOQ classes generated under `build/generated/sources/jooq/main` in the `kr.modusplant.jooq`
  package

**JPA Entity** (`<persistence-root>/jpa/entity/`) —
`@Entity @Table @NoArgsConstructor(access = AccessLevel.PROTECTED) @Getter`:
- Table name from a `TableName` constant
- Auditing timestamp columns via `@CreatedDate` / `@LastModifiedDate`; an entity with either carries
  `@EntityListeners(AuditingEntityListener.class)`, without which the columns stay unset
- No setters; state changes go through intent-named mutation methods
- Associations declare `foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT)`
- An entity with more than 4 fields has a manual static nested builder
- `equals`/`hashCode` via Apache Commons `EqualsBuilder`/`HashCodeBuilder`

**Composite Key** (`<persistence-root>/jpa/compositekey/`) — plain class implementing `Serializable`, paired 1:1 with an
`@IdClass` entity

**Entity Record** (`<persistence-root>/jpa/entity/record/`) — `*EntityRecord` Java record holding the value of one JSON
column of a JPA entity, or one element of a JSON array column:
- The entity field mapping the column carries `@JdbcTypeCode(SqlTypes.JSON)` and holds the record or a `List` of it
- Carries raw types only, so the JSON stored in the column holds no domain VO
- Used only by JPA entities and the repository adapters or JPA stores that build them

**JPA Repository** (`<persistence-root>/jpa/repository/`) — `@Repository`; Spring Data JPA interface serving simple DML
and writes through Hibernate dirty checking

**Repository Adapter** (`framework/outbound/`, domains only) — `@Repository @RequiredArgsConstructor`; implements
usecase repository ports directly, in one of three kinds by what it is built over:
- `*RepositoryAdapter` (`framework/outbound/`): combines JPA and jOOQ repositories
- **JPA Repository Adapter**: `*RepositoryJpaAdapter` (`framework/outbound/jpa/repository/`), over the injected Spring
  Data JPA repositories (other domains' included) and JPA mappers
- **jOOQ Repository Adapter**: `*RepositoryJooqAdapter` (`framework/outbound/jooq/repository/`), over jOOQ alone
- A lookup that must return a value throws an exception when the row is absent; a state check runs only after the row's
  existence is verified, so it always returns a boolean

**JPA Store** (`<persistence-root>/jpa/repository/`, infras only) —
`@Repository @RequiredArgsConstructor`; `*JpaStore` class that combines the injected Spring Data JPA repositories
(domains' included) into the persistence operations of its area:
- Implements no repository port; its callers depend on it directly

**Redis Repository** (`<persistence-root>/redis/`) — in a domain, implements a usecase cache port, storing its entries
through a `StringRedisTemplate`:
- Redis serves multi-purpose caching (e.g. concurrency control) and the JWT access-token blacklist
- A bulk read or deletion walks the keys with a cursor-based `SCAN`, never `KEYS`, and reads or deletes the matches in
  fixed-size batches

**Scheduler** (`framework/outbound/scheduler/`) — `@Component`; runs `@Scheduled` jobs

**Supertypes** — a class in a `framework/` or `persistence/` directory is used directly, without an interface in the
same directory that exists only to be its supertype

### 1.5 Every Layer

**Spring Bean** — receives its dependencies through its constructor: Lombok `@RequiredArgsConstructor` over `final`
fields, or a handwritten constructor when a parameter carries `@Qualifier` (`lombok.config` does not copy `@Qualifier`
onto a Lombok constructor) or the constructor derives a field from its parameters.

**Static-Only Class** (constants, helpers) — `final` with a `private` constructor, handwritten or
`@NoArgsConstructor(access = AccessLevel.PRIVATE)`.

**Class Name Suffixes**:
- `*Event`: an event of the event-driven architecture; its publisher does not know its consumers, so a class of any
  area or layer may depend on it regardless of the dependency direction
- `*Task`: an instruction for a specific class to carry out work; its publisher knows its consumer
- `*Utils`: a static-only class providing a set of static methods, holding no state

**Configuration Properties** — a `@ConfigurationProperties` record, registered by the `@ConfigurationPropertiesScan` of
`ModusplantApplication`; one whose components carry Bean Validation constraints is `@Validated`.

---

## 2. Error Codes

Every `*ErrorCode` enum is `@Getter @RequiredArgsConstructor` and implements `ErrorCode` with three fields:
`httpStatus(int)`, taken from `HttpStatus.*.value()`, `code(String)`, `message(String)`. The `message` ends with neither
a period nor whitespace (e.g. `게시글을 찾을 수 없습니다`).

A domain failure that no shared kernel exception (`shared/exception/`) fits (e.g. a soft-deleted reply target) throws a
domain-local exception extending the shared `BusinessException`.

---

## 3. Sensitive-Data Masking

- A class whose `toString()` includes a field holding a sensitive value (email, password, token, auth code) masks
  every such value via `shared/util/MaskUtils`, whether that `toString()` is handwritten, generated by Lombok
  `@ToString`/`@Data`, or a `record`'s implicit one. A class whose `toString()` includes no field (e.g. one inheriting
  `Object.toString()`) needs no override.
- A presigned PUT URL is a sensitive value, because anyone holding it can write to storage until it expires; a
  presigned GET URL is not, because responses hand it to the viewer to display the file.
- A log statement printing such a value masks it via the same `MaskUtils` helpers.

---

## 4. Endpoint–`SecurityConfig` Sync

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
