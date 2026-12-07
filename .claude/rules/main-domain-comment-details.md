---
paths:
  - "src/main/java/kr/modusplant/domains/comment/**"
---

# Comment Domain Conventions

## Parent Document

- `.claude/documents/policy/prohibited-word-filtering-policy.md` — the content masking of register and content update,
  and its point in each flow (§3.1)
- `.claude/documents/policy/soft-and-hard-data-deletion-policy.md` — the soft-delete of a comment (§3), which the
  comment abuse-report approval also runs (§2.3)

---

## 1. Package Structure

- `Comment` — aggregate root; a comment on a post, identified by the post and its path
- `CommentValidationHelper` — cross-aggregate write-precondition checks (author, post, and target comment state)
- `CommentAdminEventListener` — synchronous listener deleting a comment on another domain's abuse-report approval
  event
- `CommentCacheService` — builds the ETag / Last-Modified data for the conditional GET of comment pages
- `CommentPathCacheEvictionFlywayCallback` — Flyway callback evicting every comment-path cache after a run that applies
  the comment-path migration
- `CommentCacheRedisRepository` — Redis-backed idempotency markers and sibling-order allocation of comment paths

---

## 2. domain/ Patterns

**Aggregate**:
- An optional reference VO (e.g. the reply target's path) is passed to `create(...)` as its null-object subclass rather
  than null
- Equality is based on the composite identity fields (the referenced post and the comment's own positional identifier)

**Value Object**:
- An identity VO wrapping a UUID has a null-tolerant factory that returns its null-object subclass for null input, for
  contexts where the value is genuinely optional (e.g. an unauthenticated viewer)
- ID-style VOs validate against a fixed-format identifier pattern (length + regex) rather than parsing structured
  components
- A path-style VO may validate a delimited, hierarchical string format (digit segments separated by a fixed delimiter)
  with additional structural constraints (no leading-zero segments, 1-based indexing, a capped maximum nesting depth)
- A bounded numeric VO (e.g. a page size) rejects null and values outside a fixed inclusive range

**Domain Events**:
- May derive a classification field (e.g. an action-type string) internally from the shape of another field rather than
  accepting it as a parameter

**Domain Exceptions**:
- A failure with no matching shared kernel exception (e.g. a soft-deleted reply target) has a domain-local exception
  extending the shared `BusinessException`

---

## 3. usecase/ Patterns

**Repository Ports**:
- Split by responsibility into a query-side port (`*QueryRepository`), a command-side port (`*CommandRepository`)
  (CQRS-style), and a cache-side port (`*CacheRepository`) implemented over a key-value store, each implemented by a
  different framework technology; separate read-only lookup ports, each named after the referenced object (the author,
  the immediate parent post), cover cross-aggregate references

**Cache Port**:
- Takes the database fallback as a lazily-evaluated supplier, so the implementation reads the database only when its own
  state is cold

**Mapper Port**:
- Converts a paginated read model's zero-based page index to a one-based index for API consumers

---

## 4. adapter/ Patterns

**Controller**:
- Delegates cross-aggregate precondition checks to a dedicated validation helper; `updateContent` and `delete`
  additionally require the caller to be the comment's author via the helper's ownership check
- For hierarchically-addressed records (a delimited path identifying position in a tree), verifies the parent position
  exists before inserting a nested record; the record's final positional index is assigned server-side rather than taken
  from the request
- When an optional reply target path is given, validates that both it and the new record's path are depth-2 paths under
  the same root, then verifies through the helper that the reply target exists and is not soft-deleted
- For cursor pagination, verifies the cursor record exists, requests one row beyond the page size, and derives the
  has-next flag and next cursor (the last item's path) from that extra row
- Reserves the server-authoritative path (idempotency marker plus next-sibling ordinal) through the cache port before
  constructing the aggregate

**Validation Helper**:
- Bundles the checks each operation needs (create-new vs. modify-existing) into composite methods, alongside the
  single-purpose checks

**Event Listener** — runs in the publisher's transaction:
- On another domain's abuse-report approval event, rejects the event when its member lacks the admin role, and runs the
  helper's parent-post and comment existence checks before the deletion

**Mapper**:
- Exposes a reply target as deleted with a null nickname when it is soft-deleted, or when its row is absent while the
  reply-target path is set; the reply-target path itself is returned as stored

---

## 5. framework/ Patterns

**HTTP Cache**:
- ETag comparison uses a one-way hash/encoder match rather than literal string equality

**Flyway Callback**:
- Records on `AFTER_EACH_MIGRATE` whether a specific migration version was applied in the current run
- Acts on `AFTER_MIGRATE` / `AFTER_MIGRATE_ERROR` only when that version was applied, delegating the side effect (e.g.
  cache eviction) to a usecase port

**jOOQ Repository**:
- Cursor-paginated reads use keyset seek on the shared sort key, first reading the cursor row's sort-key values (an
  empty list when it is absent)
- Conditionally adjusts joins/computed fields based on whether an optional viewer-identity parameter is present
- Resolves an optional same-table self-reference (the reply target addressed by path within the same post) and its
  author through aliased left joins
- The highest-child-ordinal lookup beneath a parent path, which sets the cache port's ordinal counter, is a `MAX`
  aggregate over per-depth ordinal columns (root-level: the first-depth column among rows without a second-depth value;
  nested: the second-depth column among rows sharing the root's first-depth value), returning 0 when no sibling exists

**Redis Repository**:
- Key strings are built from unified format-string constants, one per purpose (an idempotency marker keyed by the
  write's identifying tuple; a per-parent ordinal counter using a literal sentinel for the root parent), all under a
  bounded, slidingly-refreshed TTL
- The reservation runs a set-if-absent idempotency guard (a lost race yields an empty `Optional`), then draws the next
  ordinal from an atomic increment counter that is set from the caller-supplied database lower bound before its first
  increment, so a cold counter cannot collide with existing rows
- Bulk eviction walks each key family with cursor-based `SCAN` (never `KEYS`) and deletes the matches in fixed-size
  batches
- Null replies and data-access errors are rethrown as a shared connection-failure exception

**JPA Entity**:
- Counter decrements are floored at zero
- Nullable numeric/boolean columns are defaulted before insert

**JPA Mapper** — translates a domain status VO into a persisted boolean flag

**JPA Repository Adapter**:
- The write-port adapter resolves related entities by their business identifiers, maps the Aggregate to an Entity via
  the JPA mapper, and delegates soft-delete/update operations to the entity's mutation methods before saving
