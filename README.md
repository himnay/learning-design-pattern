# <span style="color:hsl(0,80%,58%)">Learning Design Patterns</span>

Software design patterns, learned by building them in Java and Spring Boot. A design pattern is a solution to a design problem that comes up again and again, with a name that people can use when they talk about it.

<a id="table-of-contents"></a>
## <span style="color:hsl(138,80%,58%)"><a name="h-00-table-of-contents"><img src="images/icons/heading/README/00-table-of-contents.svg" height="36" align="middle" alt="Table of contents"></a></span>

1. 🏗️ [Layout & modules](#layout--modules)
2. 🧩 [Why two categories of patterns](#why-two-categories-of-patterns)
3. 🚀 [Getting started](#getting-started)

---

<a id="layout--modules"></a>
## <span style="color:hsl(275,80%,58%)">1. 🏗️ <a name="h-01-layout-modules"><img src="images/icons/heading/README/01-layout-modules.svg" height="36" align="middle" alt="Layout &amp; modules"></a></span>

There are two separate Maven projects in this repository. There is no `pom.xml` at the root, so you build and run each one from its own folder.

| Project | What is in it | Status |
|---|---|---|
| [`gang-of-four-patterns`](gang-of-four-patterns/README.md) | the **23 classic patterns**, each with the problem it solves, a small Java example you can run, when to leave it alone, and where Spring uses it | **Implemented** |
| [`microservice-patterns`](microservice-patterns/README.md) | patterns for systems of several services. **Circuit Breaker** and **API Gateway** are services you can run; Service Discovery, Saga and Externalized Configuration are described | **Partly implemented** |

Both use Java 27 and Spring Boot 4.1.1 (as of 2026).

---

<a id="why-two-categories-of-patterns"></a>
## <span style="color:hsl(53,80%,50%)">2. 🧩 <a name="h-02-why-two-categories-of-patterns"><img src="images/icons/heading/README/02-why-two-categories-of-patterns.svg" height="36" align="middle" alt="Why two categories of patterns"></a></span>

The two groups solve problems of different sizes:

- **Gang of Four patterns** are about objects inside *one program*: how they are created, combined, and work together. They come from the book *Design Patterns: Elements of Reusable Object-Oriented Software* (1994) by Gamma, Helm, Johnson and Vlissides, the "Gang of Four".
- **Microservice patterns** are about *several programs* that call each other over a network. There, a call can fail or hang, the other side can move, and one transaction can't cover two databases.

Several microservice patterns are a classic pattern applied across the network:

```mermaid
flowchart LR
    subgraph GoF["Inside one program"]
        Decorator
        CoR["Chain of Responsibility"]
        Observer
    end
    subgraph MSP["Between services"]
        CB["Circuit Breaker"]
        GW["API Gateway"]
        SG["Saga (choreography)"]
    end
    Decorator -->|"wraps a remote call"| CB
    CoR -->|"filters in front of all services"| GW
    Observer -->|"events through a message broker"| SG
```

So if you are new to the topic, start with the classic patterns.

---

<a id="getting-started"></a>
## <span style="color:hsl(190,80%,58%)">3. 🚀 <a name="h-03-getting-started"><img src="images/icons/heading/README/03-getting-started.svg" height="36" align="middle" alt="Getting started"></a></span>

You need JDK 27. For the classic patterns, run the tests and then any example:

```bash
cd gang-of-four-patterns
./mvnw test
echo 'com.org.pattern.behavioral.strategy.Sorter.demo()' | jshell --class-path target/classes -s -
```

The [pattern README](gang-of-four-patterns/README.md#running-the-examples) names the class to run for each pattern.

For the microservice patterns, run the tests from the parent folder, but start each service from its own:

```bash
cd microservice-patterns
./mvnw test
cd circuit-breaker-service && ../mvnw spring-boot:run     # port 8081
```

[Running both services together](microservice-patterns/README.md#running-both-services-together) shows what to try next.

<a id="logs-in-splunk"></a>
### <span style="color:hsl(100,80%,45%)">Logs in Splunk</span>

Every application writes its log to the console as text, and as JSON to its own file in the folder `logs`, for example `logs/gang-of-four.log`. Splunk can collect these files and make them searchable. The code doesn't know about Splunk.

Splunk starts only when you accept its [General Terms](https://www.splunk.com/en_us/legal/splunk-general-terms.html). If you do, copy `.env.example` to `.env` and remove the `#` before the two settings. Then:

```bash
docker compose up -d splunk        # the first start takes a minute or two
docker compose rm -sfv splunk      # stop it and delete what it has collected
```

Open http://localhost:8000 (`admin` / `observability`), choose "Search & Reporting" and search for `index=services`, or for one application with `index=services service=gang-of-four`. `index=services level=ERROR` shows only the errors.

Splunk reads the folder `logs` of this repo. `mvn spring-boot:run` always writes there; in all other cases, start the applications in the main folder of the repo, or set `LOG_DIR`. All `learning-*` projects use port 8000 for Splunk, so run it for one project at a time. [learning-observability](https://github.com/himnay/learning-observability#9-logs-in-splunk) explains how it works, and how it is done in production.
