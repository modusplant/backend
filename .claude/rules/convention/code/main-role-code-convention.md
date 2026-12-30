---
paths:
  - "src/main/java/**"
---

# Main Role Code Conventions

The role of each component, by which the components that make up a piece of logic are chosen.

---

## Parent Document

- `.claude/documents/term/prohibited-word-abuse-report-term.md`
- `.claude/documents/term/communication-content-comment-term.md`

---

## 1. Common Roles

### 1.1 Dependencies

- **Dependency Direction**: among the domain layers `domain/`, `usecase/`, `adapter/`, and `framework/`, listed from the
  innermost to the outermost, a class depends only on classes of its own layer or an inner one, whether in its own
  domain or another.
- **Infra Dependency on Domains**: an infra depends only on the domain classes under `framework/outbound/jooq/` and
  `framework/outbound/jpa/`. `WebConfig` may also depend on the domain enums that request parameters bind to, because it
  registers a converter for each of those types.
- **Repository Dependencies**:
  - Repositories depend on each other in the direction Repository Adapter → (Redis Repository) → JPA Repository or jOOQ
    Repository, where the Redis Repository may be skipped.
  - Every Repository Adapter may use the jOOQ Repositories, JPA Repositories, Redis Repositories, JPA entities,
    composite keys, and Entity Records of any domain or infra.
- **Exempt Classes**: a class of any area or layer may depend on `*Event`, `*Task`, and `*ErrorCode` classes
  regardless of the rules above.

### 1.2 Class Name Suffixes

- `*ErrorCode`: an implementation of the `ErrorCode` interface
- `*Event`: an event of the event-driven architecture; its publisher does not know its consumers
- `*Holder`: a Spring bean that holds other beans and is the entry point to them; it also exposes a held bean through a
  static accessor when static code, which cannot receive a bean by injection, needs that bean
- `*Task`: an instruction for a specific class to carry out work; its publisher knows its consumer
- `*Utils`: a static-only class providing a set of static methods, holding no state

### 1.3 Common Components

- **Shared Supertypes** (`supers/`): a supertype that several classes of one directory share sits in the `supers/`
  directory under it: an empty marker interface of response DTOs that one method returns as different concrete types, or
  a base interface of mappers or JPA repositories.
- **Events and Tasks**: side effects are decoupled through `*Event` and `*Task` plain objects published through Spring's
  `ApplicationEventPublisher`: events (e.g. abuse-report dashboards, notifications) in a domain's `domain/event/`,
  `infrastructure/<infra>/event/`, and `shared/library/<library>/event/`, and tasks (e.g. image removal, access-token
  blacklisting) in the matching `task/` directories.
- **Domain Exceptions**: a domain failure that no shared kernel exception (`shared/exception/`) fits (e.g. a deleted
  target comment) throws a domain-local exception extending the shared `BusinessException`.
- **Pending Files**: the code that issues a presigned upload URL registers its file key through
  `PendingFileService.trackPendingFiles`, and the code that saves the data referring to the file removes the key through
  `untrackPendingFiles`, because a file whose key stays registered is deleted as an abandoned upload.
- **Redis Failures**: a `DataAccessException` that a Redis call throws is rethrown as `ConnectionFailedException` with
  `GeneralErrorCode.CONNECTION_FAILED` by `RedisFailureConversionAspect`, which advises every `RedisTemplate` bean and
  the operations objects and cursors obtained from it. The code making the call therefore does not convert the exception
  itself.

---

## 2. Domain Roles

Every path is relative to the directory of a domain.

### 2.1 domain/

- **Aggregate** (`domain/aggregate/`): groups the entities and VOs that must stay consistent with each other into one
  unit, which is told apart by the immutable value that represents it (e.g. its identifier). It enforces, on creation
  and on every state change, the rules that a single entity or VO cannot check alone (e.g. the maximum number of
  images of a report, or a published post never returning to a draft).
- **Entity** (`domain/entity/`): a member of an aggregate that is told apart by its identifier (e.g. an ID or a file
  path), so two entities with the same identifier are the same one even when their other values differ.
- **Value Object** (`domain/vo/`): a value without an identity of its own, so two value objects with the same value are
  the same one. It gives values of one raw type a separate type per meaning (e.g. `PostId` and `PrimaryCategoryId`), and
  it is never created from an invalid value, so the code receiving it does not validate the value again.

### 2.2 usecase/

- **Records** (`usecase/record/`): transfer data from the REST Controller to the adapter Controller.
- **Request DTOs** (`usecase/request/`): deserialized directly from external input. The REST Controller may pass one to
  the adapter Controller as it is, in place of a record.
- **Read Models** (`usecase/model/`): optimized for specific views; direct targets of jOOQ query mapping.

### 2.3 adapter/

The layer may depend on `shared.library`.

- **Controller** (`adapter/controller/`): receives usecase inputs, converts them to domain VOs, calls the repository
  ports, and returns the results.
- **Helper** (`adapter/helper/`):
  - `*ValidationHelper`: precondition checks through the repository ports of its own domain
  - `*IOHelper`: external I/O (e.g. S3)
  - any other `*Helper`: work that only its own domain needs, which a domain adds at its discretion
- **Event Listener** (`adapter/listener/`): consumes an `*Event` or a `*Task` and carries out the follow-up work that
  its own domain is responsible for. Work that must succeed or fail together with the publisher runs inside the
  transaction of the publisher; work whose failure must not affect the publisher runs after that transaction ends.
- **Translator** (`adapter/translator/`): abstracts calls to external systems and other domains.
  - Code of this layer that uses a class of another domain, other than the exempt classes of §1.1, sits in a translator,
    including a precondition check through a repository port of that domain.
  - `domains/account/shared/` is common to the domains under `domains/account/`, so it is not another domain to them.

### 2.4 framework/

- **REST Controller** (`framework/inbound/web/rest/`): handles HTTP concerns only (request parsing, validation, response
  serialization) and delegates to the adapter Controller.
- **HTTP Cache** (`framework/inbound/web/cache/`): evaluates `If-None-Match` / `If-Modified-Since` request headers
  against the resource's current ETag and last-modified timestamp.
- **jOOQ Repository** (`framework/outbound/jooq/repository/`): serves bulk operations, aggregations, joins (avoiding
  N+1 queries), and paginated read models.
- **Entity Record** (`framework/outbound/jpa/entity/record/`): holds the value of one JSON column of a JPA entity, or
  one element of a JSON array column. Used only by JPA entities, the classes that build them, and
  Repository Adapters.
- **JPA Repository** (`framework/outbound/jpa/repository/`): serves simple DML and writes through Hibernate dirty
  checking. It may also run a JPQL query, even for a bulk operation, when all of these conditions hold:
  - The query uses a single entity and neither joins, aggregates, nor returns a Read Model. A path to the identifier of
    an associated entity (e.g. `n.recipient.uuid`) is not a join.
  - Without JPQL, the same work would load entities only to read one column, update them, or delete them.
  - After an update or delete query, the same transaction does not use an affected entity that it loaded earlier,
    because the persistence context still holds the old state.
- **Repository Adapter** (`framework/outbound/`): `*RepositoryAdapter`, implements usecase repository ports over JPA,
  jOOQ, and Redis Repositories and JPA mappers. It builds no SQL itself.
- **Redis Repository** (`framework/outbound/redis/`): implements a usecase cache port. A Redis Repository may use the
  JPA and jOOQ Repositories of any domain. Redis serves multi-purpose caching (e.g. concurrency control) and the JWT
  access-token blacklist.
- **Scheduler** (`framework/outbound/scheduler/`): runs `@Scheduled` jobs.

---

## 3. Infra Roles

Every path is relative to the directory of an infra. A class under `listener/`, `web/rest/`, `persistence/jpa/`,
`persistence/redis/`, or `scheduler/` has the role that §2.3 and §2.4 give to its kind, with these differences:

- **REST Controller** (`web/rest/`): delegates to a service of the infra instead of an adapter Controller.
- **Persistence Classes** (`persistence/jpa/`, `persistence/redis/`): there are no ports and repository adapters.
- **Persistence Access**: a service (`service/`) and an event listener (`listener/`) may depend directly on the
  persistence classes of their infra and on the jOOQ repositories, entity records, and JPA repositories of domains
  (§2.4).

The other components have these roles:

- **Model** (`model/`): only carries data between classes, such as a record, a request or response body, or an
  authentication principal.
- **JPA Store** (`persistence/jpa/repository/`): `*JpaStore` class that combines the injected Spring Data JPA
  repositories (domains' included) into the persistence operations of its infra.

---

## 4. Shared Kernel Roles

Every path is relative to `shared/kernel/`.

- **Inspector** (`inspector/`): an interface (e.g. `ProhibitedWordInspector`) that `shared` code calls and a class
  outside `shared` implements (e.g. `ProhibitedWordHolder`), so `shared` never depends on another top-level package.
- **Validator** (`validator/`): a Spring bean that runs the checks on a value object that its static `create` method
  cannot run, for two reasons:
  - The check needs another Spring bean (e.g. an Inspector), which a static method cannot have injected.
  - The check applies only to a value a user newly submits, while the JPA mappers also call `create` to restore a value
    already stored in the DB.

  Code that receives a new value from a user calls the validator right after `create`; code that restores a stored value
  does not call it.
