# <span style="color:hsl(180,80%,58%)">Microservice Patterns — Java / Spring Boot</span>

Distributed-systems patterns, each as its own runnable Spring Boot module — as opposed to
`gang-of-four-patterns`, whose patterns live inside a single process. This module is a
Maven aggregator (`packaging=pom`); each pattern below is its own child module with its
own `mvn spring-boot:run`.

| Module                                                | Pattern                            | Status          |
|-------------------------------------------------------|------------------------------------|-----------------|
| [`circuit-breaker-service`](circuit-breaker-service/) | Circuit Breaker (Resilience4j)     | **Implemented** |
| [`gateway-service`](gateway-service/)                 | API Gateway (Spring Cloud Gateway) | **Implemented** |
| —                                                     | Service Discovery                  | Roadmap         |
| —                                                     | Saga                               | Roadmap         |
| —                                                     | Externalized Configuration         | Roadmap         |

---

<a id="table-of-contents"></a>
## <span style="color:hsl(318,80%,58%)"><a name="h-00-table-of-contents"><img src="images/icons/heading/README/00-table-of-contents.svg" height="36" align="middle" alt="Table of Contents"></a></span>

- [1. Circuit Breaker — `circuit-breaker-service`](#1-circuit-breaker--circuit-breaker-service) — *implemented*
- [2. API Gateway — `gateway-service`](#2-api-gateway--gateway-service) — *implemented*
- [3. Service Discovery](#3-service-discovery) — *roadmap*
- [4. Saga](#4-saga) — *roadmap*
- [5. Externalized Configuration](#5-externalized-configuration) — *roadmap*
- [Running both services together](#running-both-services-together)

---

<a id="1-circuit-breaker--circuit-breaker-service"></a>
## <span style="color:hsl(95,80%,58%)">1. <a name="h-01-circuit-breaker-circuit-breaker-service"><img src="images/icons/heading/README/01-circuit-breaker-circuit-breaker-service.svg" height="36" align="middle" alt="Circuit Breaker — circuit-breaker-service"></a></span>

**Intent:** Prevent a failing downstream service from being called repeatedly, giving it
time to recover and giving the caller a fast, predictable failure instead of hanging on
timeouts.

**Problem it solves:** In a synchronous call chain (`A → B → C`), if `C` becomes slow or
unresponsive, threads in `B` calling `C` pile up waiting on the timeout. If enough threads
block, `B` itself runs out of capacity — a single slow dependency cascades into a full
outage. A circuit breaker wraps the call to `C`: after a failure threshold is crossed, it
"opens" and short-circuits further calls immediately (invoking a fallback instead), so
callers stop discovering the failure the slow way.

```mermaid
stateDiagram-v2
    [*] --> Closed
    Closed --> Open: failure rate ≥ 50% (min 5 calls / 10-call window)
    Open --> HalfOpen: after 5s wait
    HalfOpen --> Closed: trial call succeeds
    HalfOpen --> Open: trial call fails
```

### <span style="color:hsl(233,80%,58%)">What's actually in the code</span>

| File                               | Role                                                                                                                                                 |
|------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------|
| `api/QuoteController.java`         | `GET /api/quotes` — the protected endpoint                                                                                                           |
| `api/ChaosController.java`         | `POST /api/chaos?failRate=N` — dials how often the downstream fails, for demoing the breaker live                                                    |
| `downstream/FlakyQuoteClient.java` | Simulated downstream; throws `DownstreamUnavailableException` at the configured fail rate                                                            |
| `service/QuoteService.java`        | [`@CircuitBreaker(name="quoteService", fallbackMethod="fallback")`][CircuitBreaker] + [`@Retry(name="quoteService")`][Retry] wrapping the flaky call |
| `application.yaml`                 | Resilience4j tuning: `sliding-window-size: 10`, `minimum-number-of-calls: 5`, `failure-rate-threshold: 50`, `wait-duration-in-open-state: 5s`        |

Boot 4.1 note: the standalone `spring-boot-starter-aop` wrapper artifact was dropped from
the Boot BOM. Resilience4j's `@CircuitBreaker`/`@Retry` are [`@Aspect`][Aspect] classes that still
need `org.aspectj:aspectjweaver` on the classpath for pointcut parsing (proxy-based, not
real weaving) — the pom depends on it directly; the BOM still manages its version.

Resilience4j version note (as of Sep 2026): both services use `resilience4j-spring-boot3` at the
version Spring Cloud 2025.1.3 manages (2.3.0). Spring Cloud CircuitBreaker 5.0.3 (used by the gateway)
is built on the boot3 starter, and 2.4.0's boot3 starter adds a verifier that refuses Boot 4 — so
pinning 2.4.0 kills the gateway at startup. 2.4.0's separate `resilience4j-spring-boot4` starter
can't be mixed in without splitting the line. Re-check when Spring Cloud moves to the boot4 starter.

```bash
cd circuit-breaker-service
mvn spring-boot:run                                     # port 8081
curl -s localhost:8081/api/quotes                        # normal call
curl -s -X POST 'localhost:8081/api/chaos?failRate=100'   # force every call to fail
curl -s localhost:8081/api/quotes                         # -> fallback response
curl -s localhost:8081/actuator/circuitbreakers           # state: CLOSED / OPEN / HALF_OPEN
```

`QuoteServiceCircuitBreakerTest` drives both `failRate=100` scenarios directly against the
Resilience4j registry — no live HTTP needed to prove the breaker opens and the fallback
fires.

---

<a id="2-api-gateway--gateway-service"></a>
## <span style="color:hsl(10,80%,58%)">2. <a name="h-02-api-gateway-gateway-service"><img src="images/icons/heading/README/02-api-gateway-gateway-service.svg" height="36" align="middle" alt="API Gateway — gateway-service"></a></span>

**Intent:** Give clients a single, stable entry point into a system made of many
independently deployable services, so cross-cutting concerns (routing, correlation,
resilience) live in one place instead of duplicated in every service.

```mermaid
flowchart LR
    Client -->|GET /quotes| GW["gateway-service :8080<br/>CorrelationIdGlobalFilter<br/>+ route-level CircuitBreaker"]
    GW -->|SetPath /api/quotes| CB[circuit-breaker-service :8081]
    GW -.->|on failure/CB open| FB[GatewayFallbackController<br/>/fallback/quotes]
```

Under the hood every request takes the same path through Spring Cloud Gateway: the handler mapping matches a
route, the web handler runs that route's filter chain (pre-filters on the way in, post-filters on the way out),
and the proxy filter forwards to the downstream service:

<p align="center">
  <img src="image/spring-cloud-gateway-how-it-works.png" alt="Gateway client, then Gateway Handler Mapping, Gateway Web Handler, filter chain and proxy filter, then the proxied service" width="300"/>
</p>

<p align="center"><sub>Diagram: <a href="https://docs.spring.io/spring-cloud-gateway/reference/spring-cloud-gateway-server-webflux/how-it-works.html">Spring Cloud Gateway reference — How it works</a>, Apache-2.0.</sub></p>

### <span style="color:hsl(148,80%,58%)">What's actually in the code</span>

| File                                      | Role                                                                                                                                                                                            |
|-------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `application.yaml`                        | Route: `Path=/quotes/**` → `SetPath=/api/quotes` on `circuit-breaker-service`, wrapped in a route-level `CircuitBreaker` filter (`fallbackUri: forward:/fallback/quotes`)                       |
| `filter/CorrelationIdGlobalFilter.java`   | [`GlobalFilter`][GlobalFilter] — stamps every request with `X-Correlation-Id` (propagates an incoming one, or mints a UUID), echoed on the response so client/gateway/backend logs share one id |
| `fallback/GatewayFallbackController.java` | Target of the route's `fallbackUri` — returns a friendly JSON payload instead of surfacing the raw connection error                                                                             |

Uses `spring-cloud-starter-gateway-server-webflux` — the WebFlux-first rearchitected
Gateway module (as opposed to the older `spring-cloud-starter-gateway`). One gotcha worth
recording: its `RewritePath` filter's regex requires a **literal trailing slash** after
the matched prefix (`/quotes/(?<segment>.*)` does not match a bare `/quotes` with no
sub-path) — since this route only ever proxies one fixed endpoint, `SetPath=/api/quotes`
is both simpler and correct here; `RewritePath` is for routes that forward a whole
sub-path space.

```bash
# terminal 1
cd circuit-breaker-service && mvn spring-boot:run
# terminal 2
cd gateway-service && mvn spring-boot:run               # port 8080

curl -si localhost:8080/quotes                           # 200, X-Correlation-Id header on the response
curl -s -X POST 'localhost:8081/api/chaos?failRate=100'  # break the downstream directly
curl -si localhost:8080/quotes                            # still 200 — fallback JSON, gateway breaker caught it
```

`GatewayRoutingTest` drives the whole chain with a WireMock-backed upstream (no
circuit-breaker-service needed): route + path rewrite + correlation-id propagation on the
happy path, and a connection-reset fault to prove the route-level breaker's fallback fires.

---

<a id="3-service-discovery"></a>
## <span style="color:hsl(285,80%,58%)">3. <a name="h-03-service-discovery"><img src="images/icons/heading/README/03-service-discovery.svg" height="36" align="middle" alt="Service Discovery"></a></span>

> **Status: roadmap — not yet implemented.**

**Intent:** Let services find each other's network locations dynamically at runtime,
instead of hardcoding hostnames/ports, so instances can scale up/down or move without
every caller needing reconfiguration.

**Problem it solves:** With multiple instances of a service behind a load balancer, and
instances that come and go with autoscaling, hardcoded URLs break constantly. Each
service instead **registers** with a discovery server on startup (sending heartbeats),
and callers **look up** a healthy instance by logical service name.

**Planned shape:** a `service-registry` module (`spring-cloud-starter-netflix-eureka-server`,
[`@EnableEurekaServer`][EnableEurekaServer]) plus [`@EnableDiscoveryClient`][EnableDiscoveryClient] on both existing services, replacing
the gateway's fixed `uri: http://localhost:8081` with a `lb://circuit-breaker-service`
load-balanced URI.

```mermaid
sequenceDiagram
    participant CB as circuit-breaker-service
    participant Registry as Eureka
    participant GW as gateway-service

    CB->>Registry: register("circuit-breaker-service", host:port)
    GW->>Registry: lookup("circuit-breaker-service")
    Registry-->>GW: [instance-1:8081, instance-2:8091]
    GW->>CB: GET /api/quotes (load-balanced pick)
```

<a id="4-saga"></a>
## <span style="color:hsl(63,80%,50%)">4. <a name="h-04-saga"><img src="images/icons/heading/README/04-saga.svg" height="36" align="middle" alt="Saga"></a></span>

> **Status: roadmap — not yet implemented.**

**Intent:** Maintain data consistency across multiple services that each own their own
database, when a single business transaction spans more than one service — without a
distributed (two-phase-commit) transaction.

<p align="center">
  <img src="image/saga-overview.png" alt="Saga: a chain of services, each committing a local transaction and emitting a message or event that triggers the next" width="620"/>
</p>

<p align="center"><sub>Diagram: <a href="https://learn.microsoft.com/azure/architecture/patterns/saga">Azure Architecture Center — Saga pattern</a>, CC BY 4.0. <code>learning-axon</code> implements an orchestrated saga end to end.</sub></p>

**Problem it solves:** Placing an order might require debiting payment, reserving stock,
and creating a shipment — three services, three databases. A saga runs the operation as a
sequence of local transactions, each publishing an event that triggers the next step; if a
later step fails, prior steps are undone via explicit **compensating transactions**.

**Planned shape:** either orchestration (a central `OrderSagaOrchestrator` issuing
commands) or choreography (each service reacts to the previous service's event) — the
choreography style is the Observer pattern from `gang-of-four-patterns/behavioral/observer`
distributed across a broker instead of an in-process publisher.

```mermaid
sequenceDiagram
    participant Order as order-service
    participant Payment as payment-service
    participant Inventory as inventory-service

    Order->>Payment: DebitPayment
    Payment-->>Order: PaymentDebited
    Order->>Inventory: ReserveStock
    Inventory-->>Order: StockReservationFailed
    Note over Order,Payment: Compensating transaction
    Order->>Payment: RefundPayment
```

<a id="5-externalized-configuration"></a>
## <span style="color:hsl(200,80%,58%)">5. <a name="h-05-externalized-configuration"><img src="images/icons/heading/README/05-externalized-configuration.svg" height="36" align="middle" alt="Externalized Configuration"></a></span>

> **Status: roadmap — not yet implemented.**

**Intent:** Keep configuration outside the deployed artifact, so the same build runs in
dev/staging/prod without rebuilding, and config changes don't require a redeploy.

**Planned shape:** a `spring-cloud-config-server` module plus
`spring.config.import=configserver:...` in both existing services — the same Composite
pattern already used for Spring's [`Environment`][Environment]/[`PropertySource`][PropertySource] hierarchy, extended so one
composed property source is fetched remotely rather than only from local files.

---

<a id="running-both-services-together"></a>
## <span style="color:hsl(338,80%,58%)"><a name="h-00-running-both-services-together"><img src="images/icons/heading/README/00-running-both-services-together.svg" height="36" align="middle" alt="Running both services together"></a></span>

```bash
cd circuit-breaker-service && mvn spring-boot:run &    # :8081
cd gateway-service && mvn spring-boot:run &              # :8080

curl -si localhost:8080/quotes
```

Or run the whole aggregator's tests in one shot from `microservice-patterns/`:

```bash
mvn test
```

<!-- Library classes mentioned above, linked to their source at the versions this project builds with. -->

[Aspect]: https://github.com/eclipse-aspectj/aspectj/blob/V1_9_25_1/runtime/src/main/java/org/aspectj/lang/annotation/Aspect.java
[CircuitBreaker]: https://github.com/resilience4j/resilience4j/blob/v2.3.0/resilience4j-annotations/src/main/java/io/github/resilience4j/circuitbreaker/annotation/CircuitBreaker.java
[EnableDiscoveryClient]: https://github.com/spring-cloud/spring-cloud-commons/blob/v5.0.3/spring-cloud-commons/src/main/java/org/springframework/cloud/client/discovery/EnableDiscoveryClient.java
[EnableEurekaServer]: https://github.com/spring-cloud/spring-cloud-netflix/blob/v5.0.2/spring-cloud-netflix-eureka-server/src/main/java/org/springframework/cloud/netflix/eureka/server/EnableEurekaServer.java
[Environment]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-core/src/main/java/org/springframework/core/env/Environment.java
[GlobalFilter]: https://github.com/spring-cloud/spring-cloud-gateway/blob/v5.0.3/spring-cloud-gateway-server-webflux/src/main/java/org/springframework/cloud/gateway/filter/GlobalFilter.java
[PropertySource]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-core/src/main/java/org/springframework/core/env/PropertySource.java
[Retry]: https://github.com/resilience4j/resilience4j/blob/v2.3.0/resilience4j-annotations/src/main/java/io/github/resilience4j/retry/annotation/Retry.java
