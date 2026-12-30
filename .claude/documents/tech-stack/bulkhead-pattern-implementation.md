# Bulkhead Pattern Implementation

How this project implements the Bulkhead pattern as the Azure Architecture Center describes it, so that background work
cannot exhaust the database connections that API requests need, and API requests cannot exhaust those of background
work.

Applies to the creation of notifications, the reflection of abuse reports and auto abuse reports on the dashboards, the
analysis of writes for prohibited words, and the database connections of every other operation.

---

## Parent Document

- `.claude/documents/term/prohibited-word-abuse-report-term.md`

---

## 1. Solution

**Implemented**:
- **Consumer partitions**: the consumers of the one database connection pool are partitioned, and each partition has its
  own limit on the connections in use at once.

| Partition | Consumers |
|---|---|
| Notification bulkhead | Creation of notifications |
| Admin bulkhead | Reflection of abuse reports and auto abuse reports on the dashboards, analysis of writes for prohibited words |
| API share | Every other operation |

- **Separate shares**: a task in a bulkhead takes no connection from the API share, so neither side waits for the
  connections of the other.

---

## 2. Problems and Considerations

**Implemented**:
- **Isolation technology**: each partition is a semaphore, and every open connection holds one permit of its partition.
  A task in a bulkhead enters with one permit, which its first connection uses, and each further connection it opens
  at the same time takes another permit of the same bulkhead.
- **Limited wait**: a task waits for a permit of the notification bulkhead for up to 3 seconds and of the admin bulkhead
  for up to 5 seconds, both to enter and to open a further connection. A task that times out or is interrupted while
  waiting is dropped with an error log.
- **Release before sending**: a task returns its permit once the notifications are saved, before they are sent to the
  messaging service, so a slow messaging service does not hold the bulkhead.
- **Size check**: the application fails to start unless the shares add up to no more than an allowed size that is
  smaller than the connection pool, and the pool is smaller than the connection limit of the database.

**Not implemented**:
- **Combination with the Retry pattern**: a dropped task is not retried, so its notification or its effect on the
  dashboard is lost.
- **Monitoring of each partition**: no metric tells how many permits are in use or how many tasks were dropped.
