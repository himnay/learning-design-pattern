# <span style="color:hsl(0,80%,58%)">Learning Design Patterns</span>

<a id="table-of-contents"></a>
## <span style="color:hsl(138,80%,58%)"><a name="h-00-table-of-contents"><img src="images/icons/heading/README/00-table-of-contents.svg" height="36" align="middle" alt="Table of contents"></a></span>

1. 🏗️ [Layout & modules](#layout--modules)
2. 🧩 [Why two categories of patterns](#why-two-categories-of-patterns)
3. 🚀 [Getting started](#getting-started)
4. 🧩 Module deep-dives: [gang-of-four-patterns](gang-of-four-patterns/README.md) · [microservice-patterns](microservice-patterns/README.md)

---

<a id="layout--modules"></a>
## <span style="color:hsl(275,80%,58%)">1. 🏗️ <a name="h-01-layout-modules"><img src="images/icons/heading/README/01-layout-modules.svg" height="36" align="middle" alt="Layout &amp; modules"></a></span>

A Java / Spring Boot repository for studying software design patterns by implementing them, not just reading about them. It is organized as **two independent Maven projects** living side by side in one git repository (there is no aggregator/reactor `pom.xml` at the root — each module is built and run on its own):

```
learning-design-pattern/
├── gang-of-four-patterns/     Classic GoF patterns — Java 27, Spring Boot 4.1.1
└── microservice-patterns/     Distributed-systems patterns — Java 27, Spring Boot 4.1.1
```

| Module                                                     | What it is                                                                                                                                                                                                                                           | Status                                                     |
|------------------------------------------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|------------------------------------------------------------|
| [`gang-of-four-patterns`](gang-of-four-patterns/README.md) | All **23 classic Gang of Four patterns** (creational, structural, behavioral), each with a runnable Java implementation, and a "Spring Boot in Practice" note showing where the same pattern is already at work inside the Spring/Spring Cloud stack | **Implemented** — see module README for the full reference |
| [`microservice-patterns`](microservice-patterns/README.md) | Distributed-systems patterns, each its own runnable service: **Circuit Breaker** (Resilience4j) and **API Gateway** (Spring Cloud Gateway) implemented; Service Discovery, Saga, Externalized Configuration documented as roadmap                    | **Partially implemented** — see module README              |

---

<a id="why-two-categories-of-patterns"></a>
## <span style="color:hsl(53,80%,50%)">2. 🧩 <a name="h-02-why-two-categories-of-patterns"><img src="images/icons/heading/README/02-why-two-categories-of-patterns.svg" height="36" align="middle" alt="Why two categories of patterns"></a></span>

Design patterns are usually taught as one flat list, but they solve problems at two different scales, which is why this repository keeps them in separate modules:

<ul>

- **Gang of Four patterns** (`gang-of-four-patterns`) solve **object-level** design problems inside a single process: how objects are created, how they're composed into larger structures, and how they communicate. These are the patterns from the original 1994 *Design Patterns: Elements of Reusable Object-Oriented Software* book by Gamma, Helm, Johnson, and Vlissides.
- **Microservice patterns** (`microservice-patterns`) solve **system-level** design problems that only appear once a single application is split into multiple independently deployable services communicating over a network: how a caller finds a service instance, how a slow dependency is prevented from cascading into an outage, how a business transaction that spans several databases stays consistent.

</ul>

A useful way to see the connection: several microservice patterns are literally a GoF pattern applied across a network boundary instead of within one JVM. For example, Chain of Responsibility inside one service (a servlet filter chain) becomes an API Gateway's filter pipeline across services; the Observer pattern inside one service ([`ApplicationEventPublisher`][ApplicationEventPublisher]/[`@EventListener`][EventListener]) becomes a choreography-style Saga across services, mediated by a message broker instead of an in-process publisher. The `gang-of-four-patterns` README calls these connections out explicitly wherever the code demonstrates them.

```mermaid
flowchart TB
    subgraph GoF["gang-of-four-patterns — object-level design (implemented)"]
        direction LR
        Creational[Creational: Singleton, Factory Method,\nAbstract Factory, Builder, Prototype]
        Structural[Structural: Adapter, Bridge, Composite,\nDecorator, Facade, Flyweight, Proxy]
        Behavioral[Behavioral: Chain of Responsibility, Command,\nIterator, Mediator, Memento, Observer,\nState, Strategy, Template Method, Visitor, Interpreter]
    end
    subgraph MSP["microservice-patterns — system-level design (roadmap)"]
        direction LR
        CB[Circuit Breaker]
        GW[API Gateway]
        SD[Service Discovery]
        SG[Saga]
        EC[Externalized Config]
    end
    Structural -.->|Decorator becomes| CB
    Behavioral -.->|Chain of Responsibility becomes| GW
    Behavioral -.->|Observer becomes| SG
    Structural -.->|Composite becomes| EC
```

---

<a id="getting-started"></a>
## <span style="color:hsl(190,80%,58%)">3. 🚀 <a name="h-03-getting-started"><img src="images/icons/heading/README/03-getting-started.svg" height="36" align="middle" alt="Getting started"></a></span>

Each module is a self-contained Spring Boot / Maven project with its own wrapper. From the module directory:

```bash
# Gang of Four patterns
cd gang-of-four-patterns
./mvnw test               # compile and run tests
./mvnw spring-boot:run     # run the Spring Boot application

# Microservice patterns (currently a skeleton — see module README)
cd microservice-patterns
./mvnw test
./mvnw spring-boot:run
```

For the full pattern-by-pattern reference — intent, problem statement, exact classes involved, key code, Mermaid diagrams, and demo output — see:

<ul>

- **[`gang-of-four-patterns/README.md`](gang-of-four-patterns/README.md)** — all 23 GoF patterns, in depth
- **[`microservice-patterns/README.md`](microservice-patterns/README.md)** — current status and pattern roadmap for the microservices module

</ul>

<!-- Library classes mentioned above, linked to their source at the versions this project builds with. -->

[ApplicationEventPublisher]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-context/src/main/java/org/springframework/context/ApplicationEventPublisher.java
[EventListener]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-context/src/main/java/org/springframework/context/event/EventListener.java
