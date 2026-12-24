# <span style="color:hsl(180,80%,58%)">Microservice Patterns — Java / Spring Boot</span>

The patterns in [`gang-of-four-patterns`](../gang-of-four-patterns/README.md) work inside one process. The patterns here answer the questions that appear when processes call each other over a network: what if the other side is down, where is it, and how do several of them stay consistent?

Two patterns are built as small services you can run. The other three are described, but not built yet.

| Module | Pattern | Status |
|---|---|---|
| [`circuit-breaker-service`](circuit-breaker-service/) | Circuit Breaker (Resilience4j) | **Implemented** |
| [`gateway-service`](gateway-service/) | API Gateway (Spring Cloud Gateway) | **Implemented** |
| none yet | Service Discovery | Roadmap |
| none yet | Saga | Roadmap |
| none yet | Externalized Configuration | Roadmap |

The two services work together: the gateway forwards `/quotes` to the circuit breaker service.

---

<a id="table-of-contents"></a>
## <span style="color:hsl(318,80%,58%)"><a name="h-00-table-of-contents"><img src="images/icons/heading/README/00-table-of-contents.svg" height="36" align="middle" alt="Table of Contents"></a></span>

1. [Circuit Breaker: `circuit-breaker-service`](#1-circuit-breaker--circuit-breaker-service) (*implemented*)
2. [API Gateway: `gateway-service`](#2-api-gateway--gateway-service) (*implemented*)
3. [Service Discovery](#3-service-discovery) (*roadmap*)
4. [Saga](#4-saga) (*roadmap*)
5. [Externalized Configuration](#5-externalized-configuration) (*roadmap*)

- [Running both services together](#running-both-services-together)

---

<a id="1-circuit-breaker--circuit-breaker-service"></a>
## <span style="color:hsl(95,80%,58%)">1. <a name="h-01-circuit-breaker-circuit-breaker-service"><img src="images/icons/heading/README/01-circuit-breaker-circuit-breaker-service.svg" height="36" align="middle" alt="Circuit Breaker — circuit-breaker-service"></a></span>

**The problem.** Service A calls B, and B calls C. Now C fails or becomes very slow. Each request to B waits for C, and the waiting requests use up B's threads until B can't answer anyone. One broken service has taken down two others.

**The idea.** Put a switch in front of the call to C, like the fuse in a house. It counts how many calls fail. When too many do, it opens: calls to C are refused at once, and the caller gets a **fallback**, a prepared answer. After a pause, a few test calls find out whether C is well again.

```mermaid
stateDiagram-v2
    direction LR
    [*] --> CLOSED
    CLOSED --> OPEN: at least 50% of calls failed
    OPEN --> HALF_OPEN: after 5 s
    HALF_OPEN --> CLOSED: 3 test calls, under 50% failed
    HALF_OPEN --> OPEN: 3 test calls, at least 50% failed
```

In this service the breaker looks at the last 10 calls, and makes no decision before it has seen 5. All these numbers are in `application.yaml`.

### <span style="color:hsl(233,80%,58%)">How a failing call runs through the code</span>

`QuoteService` has two annotations. A **retry** tries a failed call once more, and the breaker sits inside it. Resilience4j fixes that order, not the order of the two lines:

```java
@CircuitBreaker(name = BACKEND)
@Retry(name = BACKEND, fallbackMethod = "quoteFallback")
public Quote getQuote() {
    return flakyQuoteClient.fetchQuote();
}
```

This is what happens while the quote source is down:

```mermaid
sequenceDiagram
    participant C as QuoteController
    participant R as Retry
    participant B as CircuitBreaker
    participant F as FlakyQuoteClient
    C->>R: getQuote()
    R->>B: attempt 1
    B->>F: fetchQuote()
    F-->>B: DownstreamUnavailableException
    B-->>R: failure, counted
    R->>B: attempt 2, after 100 ms
    B->>F: fetchQuote()
    F-->>B: DownstreamUnavailableException
    B-->>R: failure, counted
    R-->>C: quoteFallback()
    Note over B: at the 5th failed call: OPEN
    C->>R: getQuote()
    R->>B: attempt 1
    B-->>R: CallNotPermittedException, no call made
    R-->>C: quoteFallback()
```

Two details make this work:

- **The fallback is on the outer annotation, [`@Retry`][Retry].** On [`@CircuitBreaker`][CircuitBreaker] it would turn the first failure into a normal answer, and the retry would never run.
- **The retry ignores `CallNotPermittedException`.** When the breaker is open there is no point in asking again.

A breaker doesn't limit how long one call takes. A real client also needs a timeout, so that a slow service counts as a failed one. `FlakyQuoteClient` fails at once, so this demo has none.

### <span style="color:hsl(148,80%,58%)">What's in the module</span>

| File | Role |
|---|---|
| `api/QuoteController.java` | `GET /api/quotes`, the protected endpoint |
| `api/ChaosController.java` | `POST /api/chaos?failRate=N` sets how many percent of the calls fail |
| `downstream/FlakyQuoteClient.java` | stands in for the remote service and throws `DownstreamUnavailableException` |
| `service/QuoteService.java` | the retry, the breaker and the fallback |
| `application.yaml` | the settings for both |

Try it:

```bash
cd circuit-breaker-service
../mvnw spring-boot:run                                   # port 8081

# in a second terminal
curl -s localhost:8081/api/quotes                         # "source":"downstream"
curl -s -X POST 'localhost:8081/api/chaos?failRate=100'   # from now on every call fails
curl -s localhost:8081/api/quotes                         # "source":"fallback"; repeat it three times
curl -s localhost:8081/actuator/circuitbreakers           # "state":"OPEN", HALF_OPEN 5 s later
curl -s -X POST 'localhost:8081/api/chaos?failRate=0'     # heal it; three good calls close the breaker
```

`QuoteServiceCircuitBreakerTest` checks that a healthy source keeps the breaker closed, that failures open it, and that an open breaker doesn't call the source.

**When not to use it.** A breaker is for calls to something that can fail on its own. Around local code it only adds settings. And if there is no sensible fallback, it still protects your threads, but the user sees an error either way.

**About the dependencies (as of 2026).**

- Both services use `resilience4j-spring-boot3` 2.3.0, the version that Spring Cloud 2025.1.3 manages. Version 2.4.0 of that starter refuses to start on Boot 4, and its separate `resilience4j-spring-boot4` starter doesn't fit Spring Cloud CircuitBreaker 5.0.3, which the gateway uses. Check again when Spring Cloud moves to it.
- The annotations are carried out by [`@Aspect`][Aspect] classes. These need `aspectjweaver`, which the pom adds directly. Boot 4 renamed the starter that used to bring it, `spring-boot-starter-aop`, to `spring-boot-starter-aspectj`.

---

<a id="2-api-gateway--gateway-service"></a>
## <span style="color:hsl(10,80%,58%)">2. <a name="h-02-api-gateway-gateway-service"><img src="images/icons/heading/README/02-api-gateway-gateway-service.svg" height="36" align="middle" alt="API Gateway — gateway-service"></a></span>

**The problem.** An application consists of ten services. If clients call them directly, they must know ten addresses, and each service has to solve login, request ids and error handling for itself. Every internal change reaches the clients.

**The idea.** Put one service in front as the only address clients know. It passes each request to the right service, and is the one place for what all requests have in common.

```mermaid
flowchart LR
    Client -->|"GET /quotes"| GW["gateway-service :8080"]
    GW -->|"GET /api/quotes"| CB["circuit-breaker-service :8081"]
    GW -.->|"no connection, over 1 s,<br/>or breaker open"| FB["GatewayFallbackController<br/>/fallback/quotes"]
```

One route in `application.yaml` describes this:

```yaml
- id: quotes-route
  uri: ${QUOTES_UPSTREAM_URI:http://localhost:8081}
  predicates:
    - Path=/quotes/**              # which requests this route takes
  filters:
    - SetPath=/api/quotes          # the path the service expects
    - name: CircuitBreaker
      args:
        name: quotesRoute
        fallbackUri: forward:/fallback/quotes
```

A request matches a route and then runs through that route's filters, on the way in and again on the way out. The last filter sends it to the service:

<p align="center">
  <img src="image/spring-cloud-gateway-how-it-works.png" alt="Gateway client, then Gateway Handler Mapping, Gateway Web Handler, filter chain and proxy filter, then the proxied service" width="300"/>
</p>

<p align="center"><sub>Diagram: <a href="https://docs.spring.io/spring-cloud-gateway/reference/spring-cloud-gateway-server-webflux/how-it-works.html">Spring Cloud Gateway reference — How it works</a>, Apache-2.0.</sub></p>

| File | Role |
|---|---|
| `application.yaml` | the route and the settings of its circuit breaker |
| `filter/CorrelationIdGlobalFilter.java` | a [`GlobalFilter`][GlobalFilter], so it runs for every route. It keeps the request's `X-Correlation-Id` or creates one, and sets it on the forwarded request and on the response |
| `fallback/GatewayFallbackController.java` | the answer when the quotes service can't be reached |

The **correlation id** lets you follow one request through several services, once each service writes it to its log. The two services here don't do that yet.

### <span style="color:hsl(285,80%,58%)">Two fallbacks, two different failures</span>

There is a breaker in each service, and they protect against different things:

| What is broken | Who answers | `source` in the response |
|---|---|---|
| the quote source behind `circuit-breaker-service` | `circuit-breaker-service`, with its own fallback | `fallback` |
| `circuit-breaker-service` itself: down, or slower than 1 second | the gateway | `gateway-fallback` |

In the first case the gateway receives a normal `200` and counts a success. An error status such as `500` isn't a failure to the gateway's breaker either, and is passed on to the client. To count it, list it under the filter's `statusCodes` argument.

`GatewayRoutingTest` checks all of this against a WireMock server: the new path, the correlation id, a broken connection, a slow answer, a `500`, and that an open breaker stops the calls.

**When not to use it.** One or two services with one client don't need a gateway: it is one more thing to run, and every request depends on it. Keep business rules out of it as well, or every team has to change the gateway for its own features.

**`SetPath` or `RewritePath`?** This route always calls the same endpoint, so `SetPath` is enough. `RewritePath` is for forwarding many sub-paths. Its usual pattern, `/quotes/(?<segment>.*)`, doesn't match a plain `/quotes` without a trailing slash.

---

<a id="3-service-discovery"></a>
## <span style="color:hsl(285,80%,58%)">3. <a name="h-03-service-discovery"><img src="images/icons/heading/README/03-service-discovery.svg" height="36" align="middle" alt="Service Discovery"></a></span>

> **Status: roadmap — not yet implemented.**

**The problem.** The gateway has the address `http://localhost:8081` in its configuration. With several instances that start, stop and move, such a fixed address is soon wrong.

**The idea.** Each instance registers its address with a **registry** when it starts, and keeps sending a sign of life. Callers ask the registry for a service by *name* and get the addresses that work now.

```mermaid
sequenceDiagram
    participant CB as circuit-breaker-service
    participant Registry as Eureka
    participant GW as gateway-service
    CB->>Registry: register: my address is host:8081
    loop heartbeat
        CB->>Registry: still alive
    end
    GW->>Registry: where is circuit-breaker-service?
    Registry-->>GW: host:8081, host:8091
    GW->>CB: GET /api/quotes, to one of them
```

**The plan.** A `service-registry` module with `spring-cloud-starter-netflix-eureka-server` and [`@EnableEurekaServer`][EnableEurekaServer]. Both services get the Eureka client, and the route's address becomes `lb://circuit-breaker-service`, where `lb` stands for load-balanced.

**When not to use it.** On Kubernetes, a `Service` already gives you a stable name and spreads the calls.

---

<a id="4-saga"></a>
## <span style="color:hsl(63,80%,50%)">4. <a name="h-04-saga"><img src="images/icons/heading/README/04-saga.svg" height="36" align="middle" alt="Saga"></a></span>

> **Status: roadmap — not yet implemented.**

**The problem.** Placing an order takes a payment, reserves stock and creates a shipment. Those are three services with three databases, so no single transaction can cover them. If the stock runs out after the payment, the customer has paid for nothing.

**The idea.** Do it as a chain of local transactions, one per service. If a step fails, undo the earlier ones with a **compensating transaction**: a refund for a payment.

<p align="center">
  <img src="image/saga-overview.png" alt="Saga: a chain of services, each committing a local transaction and emitting a message or event that triggers the next" width="620"/>
</p>

<p align="center"><sub>Diagram: <a href="https://learn.microsoft.com/azure/architecture/patterns/saga">Azure Architecture Center — Saga pattern</a>, CC BY 4.0. <code>learning-axon</code> implements an orchestrated saga end to end.</sub></p>

Here the stock is missing, and the payment is given back:

```mermaid
sequenceDiagram
    participant Order as order-service
    participant Payment as payment-service
    participant Inventory as inventory-service
    Order->>Payment: DebitPayment
    Payment-->>Order: PaymentDebited
    Order->>Inventory: ReserveStock
    Inventory-->>Order: StockReservationFailed
    Note over Order: undo what was done
    Order->>Payment: RefundPayment
    Payment-->>Order: PaymentRefunded
```

**The plan.** One of two styles:

- **Orchestration**, as in the diagram: one service sends the commands and knows the whole sequence.
- **Choreography**: there is no leader, and each service reacts to the previous one's event. This is the [Observer pattern](../gang-of-four-patterns/README.md#18-observer) with a message broker in between.

**When not to use it.** If the data can live in one database, use a normal transaction. During a saga, others can see the half-finished state, and every step needs an undo.

---

<a id="5-externalized-configuration"></a>
## <span style="color:hsl(200,80%,58%)">5. <a name="h-05-externalized-configuration"><img src="images/icons/heading/README/05-externalized-configuration.svg" height="36" align="middle" alt="Externalized Configuration"></a></span>

> **Status: roadmap — not yet implemented.**

**The problem.** Test and production need different addresses and limits. If these are packed into the build, each environment needs its own build, and what you tested is not what you run.

**The idea.** Build once, and read the configuration from outside when the application starts. The gateway already does this in one place: `QUOTES_UPSTREAM_URI` sets the address of the quotes service, and `http://localhost:8081` is only the default.

**The plan.** A `spring-cloud-config-server` module that serves the settings of all services, and `spring.config.import=configserver:...` in both services. The remote values join the other [`PropertySource`][PropertySource]s in Spring's [`Environment`][Environment], so the code that reads them doesn't change.

**When not to use it.** For a few settings, environment variables are enough, and so are ConfigMaps on Kubernetes. A config server is one more service that must be up when the others start.

---

<a id="running-both-services-together"></a>
## <span style="color:hsl(338,80%,58%)"><a name="h-00-running-both-services-together"><img src="images/icons/heading/README/00-running-both-services-together.svg" height="36" align="middle" alt="Running both services together"></a></span>

From `microservice-patterns/`, each service in its own terminal:

```bash
cd circuit-breaker-service && ../mvnw spring-boot:run      # terminal 1, port 8081
cd gateway-service && ../mvnw spring-boot:run              # terminal 2, port 8080
```

Then, in a third:

```bash
curl -si localhost:8080/quotes                            # 200, with an X-Correlation-Id header
curl -s -X POST 'localhost:8081/api/chaos?failRate=100'   # break the quote source
curl -s localhost:8080/quotes                             # "source":"fallback", from circuit-breaker-service
# now stop circuit-breaker-service in terminal 1
curl -s localhost:8080/quotes                             # "source":"gateway-fallback", from the gateway
```

All tests of both modules:

```bash
./mvnw test
```

<!-- Library classes mentioned above, linked to their source at the versions this project builds with. -->

[Aspect]: https://github.com/eclipse-aspectj/aspectj/blob/V1_9_25_1/runtime/src/main/java/org/aspectj/lang/annotation/Aspect.java
[CircuitBreaker]: https://github.com/resilience4j/resilience4j/blob/v2.3.0/resilience4j-annotations/src/main/java/io/github/resilience4j/circuitbreaker/annotation/CircuitBreaker.java
[EnableEurekaServer]: https://github.com/spring-cloud/spring-cloud-netflix/blob/v5.0.2/spring-cloud-netflix-eureka-server/src/main/java/org/springframework/cloud/netflix/eureka/server/EnableEurekaServer.java
[Environment]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-core/src/main/java/org/springframework/core/env/Environment.java
[GlobalFilter]: https://github.com/spring-cloud/spring-cloud-gateway/blob/v5.0.3/spring-cloud-gateway-server-webflux/src/main/java/org/springframework/cloud/gateway/filter/GlobalFilter.java
[PropertySource]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-core/src/main/java/org/springframework/core/env/PropertySource.java
[Retry]: https://github.com/resilience4j/resilience4j/blob/v2.3.0/resilience4j-annotations/src/main/java/io/github/resilience4j/retry/annotation/Retry.java
