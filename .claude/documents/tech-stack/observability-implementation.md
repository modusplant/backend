# Observability Implementation

How this project implements the tagging of traces, logs, and metrics with the OpenTelemetry (OTel) specification,
Prometheus, and Alertmanager, so that the backend's identity and correlation values reach the external monitoring stack.

Applies to the identity and correlation tags the backend emits on traces, logs, and metrics, and to how the monitoring
stack (OpenTelemetry Collector, Tempo, Loki via Promtail, Prometheus, Alertmanager, Grafana) carries the same values so
the three signals join and alerts carry the same `instance` value. The monitoring stack is configured outside this
repository, so the parts on it may drift from its configuration.

---

## 1. Resource (OpenTelemetry Resource Semantic Conventions)

**Implemented**:
- **Identity values**: each concept has one value, identical across every signal that carries it.

| Concept | OTel resource attribute (traces) | Log field / Loki label / Prometheus label | Value |
|---|---|---|---|
| service name | `service.name` | `service_name` | `modusplant` |
| service namespace | `service.namespace` | none | `modusplant` |
| environment | `deployment.environment.name` | `deployment_environment` | `local`, `dev`, or `prod` |
| instance | `service.instance.id` | `instance` (Prometheus target host, port stripped) | `modusplant-be` |

- **Naming**: resource attributes use the dotted form of the semantic conventions (`service.name`,
  `deployment.environment.name`). Every projection into a log field, Loki stream label, or metric label uses
  `snake_case` (`service_name`, `deployment_environment`). Identifiers are spelled out in full; abbreviated forms such
  as `env` or `svc` are not used.
- **Single source per value**: each value has one authoritative source.

| Value | Authoritative source | How it reaches the other places |
|---|---|---|
| `service.name` / `service_name` and `service.namespace` (`modusplant`) | Application name of the backend | The resource attributes, the metric tag `service_name`, and the log field `service_name` all take the application name. The monitoring-stack configuration repeats the literal `modusplant`. |
| `deployment.environment.name` / `deployment_environment` | Environment name that each environment's backend configuration sets to `local`, `dev`, or `prod` | The resource attribute, the metric tag, and the log field all take this name. |
| `service.instance.id` (`modusplant-be`) | Constant in the backend configuration | Set on traces only. The single-container topology gives it one constant value across every environment. |

- **Trace export**: the backend exports its traces, with these resource attributes, to the OpenTelemetry Collector.

**Not implemented**:
- **Service namespace outside traces**: no log field, Loki stream label, or metric label carries the service namespace,
  which would group the signals of several services once the namespace holds more than the backend.
- **`service.version`**: no signal carries the version of the backend, which would tell the signals of one release from
  those of another.

---

## 2. Log Correlation (OpenTelemetry Trace Context in Non-OTLP Log Formats)

**Implemented**:
- **Log fields**: the backend writes each log to a file as JSON, with `trace_id`, `span_id`, `service_name`, and
  `deployment_environment` alongside `message`, `timestamp`, `thread`, `level`, and `logger`.
- **Correlation fields**: `trace_id` and `span_id` live only in the log line body, as `logfmt` tokens. They are not Loki
  stream labels, because Loki stores each distinct set of label values as a separate stream, and these values differ per
  request.

| Field | Origin | Carried by |
|---|---|---|
| `trace_id` | Trace ID of the current span | log JSON field `trace_id`; Promtail rewrites the line body with `trace_id=<hex>`; Grafana Loki derived field and Tempo `tracesToLogsV2` query parse that token |
| `span_id` | Span ID of the current span | log JSON field `span_id`; Promtail rewrites the line body with `span_id=<hex>`; Grafana Loki derived field |

**Not implemented**:
- **Structured metadata of Loki**: `trace_id` and `span_id` are not attached to log lines as structured metadata, which
  would make them queryable without parsing the line body or adding streams.
- **OTLP log export**: the backend does not send logs to the OpenTelemetry Collector; Promtail reads them from the file.

---

## 3. Sampling (OpenTelemetry Tracing SDK, OpenTelemetry Collector)

**Implemented**:
- **Log level marking**: when a `WARN` or `ERROR` log is written while a span is current, the backend records the level
  in the span attribute `log.level`. A span with logs of both levels keeps `ERROR`, whichever came first, and a span
  with neither has no such attribute.
- **Tail sampling**: the `tail_sampling` processor of the OpenTelemetry Collector keeps each trace that
  has a span whose `log.level` is `WARN` or `ERROR` or a span whose status code is `ERROR`, plus a probabilistic share
  of the rest.

**Not implemented**:
- **`latency` policy of `tail_sampling`**: no rule keeps a trace for being slow, so slow traces can be dropped once the
  probabilistic share is below 100%.

---

## 4. Target Labels (Prometheus)

**Implemented**:
- **`instance`**: the scrape target is its authoritative source. The `relabel_configs` of every scrape job rewrites it
  from `__address__` with regex `([^:]+):\d+` → `$1`, so the target `modusplant-be:8080` yields `modusplant-be`.
- **`job`**: the Prometheus scrape job and the Promtail stream label carry the value `spring-boot` for the backend,
  distinct from the service name.

---

## 5. Alert Labels (Prometheus, Alertmanager)

**Implemented**:
- **Label origin**: every alert label is set on the Prometheus side.

| Label | Origin |
|---|---|
| `alertname` | rule `alert` name |
| `instance`, `job` | scrape target labels, kept or dropped by the rule expression's aggregation |
| other labels, such as `device` and `mountpoint` of `LowDisk` | labels of the metric in the rule expression, kept or dropped in the same way |
| `severity` | rule `labels` |
| `cluster`, `deployment_environment` | Prometheus `global.external_labels`, attached to every alert sent to Alertmanager |

- **`instance` per alert rule**: the value is the scrape target that exposes the metric in the rule expression (e.g.
  `host.docker.internal` for a host metric, `modusplant-be` for a backend metric), and every aggregation in use keeps
  the label.
