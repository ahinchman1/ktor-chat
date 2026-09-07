# Telemetry using Micrometer and Prometheus

Micrometer is an application metrics facade (often described as the "SLF4J for metrics"), while Prometheus is 
a time-series database and monitoring system that stores, queries, and alerts on those metrics. Prometheus 
provides the ability to extract data from locations like databases, logging, and more

### Micrometer (Instrumentation & Abstraction)

- **Acts as a vendor-neutral interface inside your application code to define core metric primitives:** Counters, Gauges, Timers, and Distribution Summaries.
- **Formats and exposes telemetry data for various backends** (Prometheus, Datadog, CloudWatch, StatsD) through registry implementations like PrometheusMeterRegistry.
- **Supports dimensional tags (key-value labels)** to slice and dice metric data across dimensions like status_code, method, or uri.

### Prometheus (Collection, Storage & Querying)

- Operates on a pull-based scraping model, polling HTTP metric endpoints (such as /metrics or /actuator/prometheus) at configured intervals.
- Stores multi-dimensional metrics as append-only time-series data indexed by metric name and label sets.
- Provides PromQL (Prometheus Query Language) to aggregate data, calculate rates/percentiles, trigger alert rules via Alertmanager, and feed dashboards in tools like Grafana.

### How They Work Together

- **Instrument:** record latency or event counts in application code using the Micrometer API.
- **Format & Expose:** Micrometer translates those values into the Prometheus exposition text format on an HTTP endpoint.
- **Scrape & Store:** The Prometheus server periodically scrapes the endpoint and saves the time-series points.
- **Query & Visualize:** Grafana queries Prometheus via PromQL to display trends and trigger alerts.

### Project setup for telemetry

![Docker Compose Output](../../../../../docs/telemetry/grafana_prometheus_ktor_architecture.png)

| **Class** | **Location** | **Role** |
| :--- | :--- | :--- |
| `TraceEnvelope` | core/trace | Trace data model (shared protocol) |
| `TraceUtils` | core/trace | generateW3CTraceParent(), withTrace() extension |
| `SignalingTelemetry` | core/trace | Abstract base — boilerplate for trace injection |
| `TelemetryWebSocketSession` | client/telemetry | Client impl — extends SignalingTelemetry, wraps WebSocket |
| Server metrics | server:rest | Server impl — uses command.trace directly for logging |

### How to use + start up metrics + telemetry

#### 1. **Docker (`docker compose up -d)`:** Starts the backing infrastructure (Postgres, Prometheus, Grafana).
    - you may need to install the following commands to make this work in your /ktor project
```agsl
 brew install docker-compose     
 mkdir -p ~/.docker/cli-plugins
 ln -sfn $(which docker-compose) ~/.docker/cli-plugins/docker-compose   
 brew install colima    
 colima start       
 docker-compose up -d   
```
![Docker Compose Output](../../../../../docs/telemetry/docker_compose_up.png)

You want three local targets running against the same backend:

#### 2. Server: runs locally and exposes the chat API.
- From the project root, run: `./gradlew :server:rest:run`
- Leave this terminal open. This starts the Ktor REST server locally.
- Depending on the server configuration, it will usually be reachable at something like: http://localhost:8080
or another configured port.

#### 3. Desktop app: runs on your machine and connects to that server.
- Open a second terminal and run: `./gradlew :app:desktop:jvmRun`
- The desktop app can usually connect to the server using localhost, because it is running on the same machine as the server.
- So for desktop, a server URL like this is normally fine: http://localhost:8080

#### 4. Android app: runs in an emulator/device and connects to the same server.
- Open up Android Studio, open ktor, and run `app.android` on its own emulator

### How to use and navigate metrics + telemetry

Now that everything is running together, open up the Micrometer Prometheus Registry on http://localhost:8080/metrics

![Docker Compose Output](../../../../../docs/telemetry/metrics.png)

Some notes about the setup:

- **Naming Conventions:** Standard metric names like `jvm_memory_used_bytes`, `jvm_gc_pause_seconds`, `process_cpu_usage`, and `ktor_http_server_requests_seconds` are the default out-of-the-box meters provided by Micrometer's JVM, system, and Ktor server binders.
- **Prometheus Exposition Format:** Micrometer handles formatting the metrics into Prometheus's text-based format, including the `# HELP` and `# TYPE` annotations (defining gauge, counter, summary, etc.) and multi-dimensional tag labels like `{area="heap", id="G1 Eden Space"}`.
- **Custom App Meters:** Custom metrics like `chat_connections_active` (gauge) and `chat_messages_received_total` (counter) are registered via Micrometer's MeterRegistry before being formatted and exposed by the Ktor endpoint.

**Grafana**

- Create new dashboard on Grafana - http://localhost:3000/
- Configure new data source for Prometheus. On the Prometheus URL server connection on host: Use [http://host.docker.internal:9090](http://host.docker.internal:9090). (Inside a container, localhost points to the container itself, not your host.
- Navigate back to Grafana. Under **Dashboards**, **Create new** > **Import Dashboard** and use the JSON file from /grafana/ktor_and_jvm_service_metrics.json

![Grafana Dashboard](../../../../../docs/telemetry/grafana_dashboard.png)

### Challenge number 3

TODO have users check out to another branch with broken 

### Cleanup

- docker ps
- kill all processes
- run `docker compose down` to remove containers

### FINAL BOSS Level 05: Live Incident Triage (SEV-01)

An alert has fired in production: under burst traffic, the chat service begins degrading. Endpoints become unresponsive, client send timeouts spike, and user sessions stall—even though overall CPU utilization appears low.

Your objective is not to guess the bug in the code. Your objective is to spin up the observability stack, generate realistic traffic, and use the telemetry to locate the failure domain.

#### Phase 1: Establish the Observability Baseline
1. Ensure the backing services are healthy: `docker compose up -d`
2. Start the Ktor backend: `./gradlew :server:rest:run`
3. Verify Prometheus is scraping metrics: open `http://localhost:8080/metrics`
4. Open the **Ktor & JVM Service Metrics** dashboard in Grafana (`http://localhost:3000`)

#### Phase 2: Reproduce the Incident
1. Launch the client: `./gradlew :app:desktop:jvmRun`
2. Connect to the local server and simulate a burst of active chat traffic (send multiple messages rapidly across rapid conversational turns).
3. Observe how the client and server react under contention.

#### Phase 3: Diagnostic Forensics
Inspect your Grafana dashboard and answer these three forensic triage questions:
* **Latency vs. Throughput:** Which endpoint shows climbing P95/P99 latency on `ktor_http_server_requests_seconds`?
* **Runtime Thread States:** Look at `jvm_threads_states_threads`. Are threads pinned in `RUNNABLE`, or are worker threads accumulating in `WAITING` or `BLOCKED`?
* **Resource Leaks:** Is memory (`jvm_memory_used_bytes`) climbing toward an OOM, or is execution stranded behind a bottleneck?

#### Phase 4: Root Cause & Remediation
1. Use your metrics findings to track down the exact package and class holding the system hostage.
2. Formulate your hypothesis: *Why does the service hang instead of failing fast?*
3. Implement the architectural fix.
4. Re-run your load test and verify on Grafana that latency stabilizes and worker threads return to healthy execution states.