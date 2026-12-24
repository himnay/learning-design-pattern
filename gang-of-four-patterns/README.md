# <span style="color:hsl(60,80%,50%)">Gang of Four — Design Patterns in Java</span>

All **23 classic design patterns** from the Gang of Four book, each as a small Java example. Every section takes the same path: the problem, the idea, the code, and when to use the pattern or leave it alone. Where Spring already uses the pattern, the section shows how.

**Base package:** `com.org.pattern`  
**Java version:** 27 | **Spring Boot:** 4.1.1 (as of 2026)

---

<a id="table-of-contents"></a>
## <span style="color:hsl(335,80%,58%)"><a name="h-00-table-of-contents"><img src="images/icons/heading/README/00-table-of-contents.svg" height="36" align="middle" alt="Table of Contents"></a></span>

1. [Running the examples](#running-the-examples)
2. [Creational patterns](#creational-patterns): how objects are created
   - [1. Singleton](#1-singleton)
   - [2. Factory Method](#2-factory-method)
   - [3. Abstract Factory](#3-abstract-factory)
   - [4. Builder](#4-builder)
   - [5. Prototype](#5-prototype)
3. [Structural patterns](#structural-patterns): how objects are combined
   - [6. Adapter](#6-adapter)
   - [7. Bridge](#7-bridge)
   - [8. Composite](#8-composite)
   - [9. Decorator](#9-decorator)
   - [10. Facade](#10-facade)
   - [11. Flyweight](#11-flyweight)
   - [12. Proxy](#12-proxy)
4. [Behavioral patterns](#behavioral-patterns): how objects work together
   - [13. Chain of Responsibility](#13-chain-of-responsibility)
   - [14. Command](#14-command)
   - [15. Iterator](#15-iterator)
   - [16. Mediator](#16-mediator)
   - [17. Memento](#17-memento)
   - [18. Observer](#18-observer)
   - [19. State](#19-state)
   - [20. Strategy](#20-strategy)
   - [21. Template Method](#21-template-method)
   - [22. Visitor](#22-visitor)
   - [23. Interpreter](#23-interpreter)
5. [Pattern summary table](#pattern-summary-table)
6. [GoF → Spring Boot / Spring Cloud mapping](#gof--spring-boot--spring-cloud-mapping)

---

<a id="running-the-examples"></a>
## <span style="color:hsl(245,80%,58%)"><a name="h-00-running-the-examples"><img src="images/icons/heading/README/00-running-the-examples.svg" height="36" align="middle" alt="Running the Examples"></a></span>

Each pattern has one class with a static `demo()` method that prints what happens. The section names it. To run one, compile once and call it from `jshell`:

```bash
./mvnw -q compile
echo 'com.org.pattern.behavioral.strategy.Sorter.demo()' | jshell --class-path target/classes -s -
```

The classes in the `spring/` subpackages have a `demo()` as well, but need the Spring jars. Let Maven write the list of jars to a file first:

```bash
./mvnw -q dependency:build-classpath -Dmdep.outputFile=target/cp.txt
echo 'com.org.pattern.structural.decorator.spring.SpringResilience4jDecorator.demo()' \
  | jshell --class-path "target/classes:$(cat target/cp.txt)" -s -
```

`./mvnw test` runs the tests for both kinds.

---

<a id="creational-patterns"></a>
## <span style="color:hsl(113,80%,58%)"><a name="h-00-creational-patterns"><img src="images/icons/heading/README/00-creational-patterns.svg" height="36" align="middle" alt="Creational Patterns"></a></span>

Calling `new SomeClass()` ties the caller to that class and to the way it is built. The five creational patterns move that decision somewhere else.

---

### <span style="color:hsl(250,80%,58%)">1. Singleton</span>

**The problem.** Some things must exist only once, such as a connection pool or an ID generator. If every caller writes `new`, you get many. A "create it if it isn't there yet" check looks like the answer, but it fails as soon as two threads arrive together:

```mermaid
sequenceDiagram
    participant A as Thread A
    participant S as unguarded getInstance()
    participant B as Thread B
    A->>S: instance == null?
    S-->>A: yes
    B->>S: instance == null?
    S-->>B: yes
    A->>S: instance = new (object 1)
    B->>S: instance = new (object 2)
    Note over A,B: two "single" instances
```

**The idea.** Make the constructor private and give the class one static method that returns the instance. What is left is to make the first creation safe.

**Code:** [`creational/singleton`](src/main/java/com/org/pattern/creational/singleton)

| Class | What it shows |
|---|---|
| `DatabaseConnection` | the basic pattern, thread-safe through double-checked locking |
| `ThreadSafeSingleton` | double-checked locking, step by step |
| `HolderSingleton` | the same guarantee with no lock in the code |
| `SingletonEnum` | an enum with one constant: the shortest and safest version |
| `ReflectionSafeSingleton`, `SerializationSafeSingleton`, `CloneSafeSingleton` | one way to break a singleton each, and the defence |

Each class except `HolderSingleton` has its own `demo()`.

#### <span style="color:hsl(28,80%,58%)">Three safe ways to create it</span>

**Double-checked locking** takes a lock only while the instance doesn't exist yet:

```java
private static volatile ThreadSafeSingleton instance;

public static ThreadSafeSingleton getInstance() {
    if (instance == null) {                      // skips the lock once the instance exists
        synchronized (ThreadSafeSingleton.class) {
            if (instance == null) {              // a second thread may have waited here
                instance = new ThreadSafeSingleton();
            }
        }
    }
    return instance;
}
```

Making the whole `getInstance()` method `synchronized`, as `ReflectionSafeSingleton` does, is also safe, but then every call takes the lock.

`volatile` is required. Without it, another thread may see the reference before the constructor has finished, and use a half-built object.

**The holder idiom** leaves the work to the JVM. It initialises a class once, on first use, even when many threads arrive together:

```java
public static HolderSingleton getInstance() {
    return Holder.INSTANCE;                      // first use initialises Holder
}

private static final class Holder {
    private static final HolderSingleton INSTANCE = new HolderSingleton();
}
```

**An enum with one constant** uses the same JVM guarantee and also resists the attacks below. *Effective Java* (Item 3) recommends it:

```java
public enum SingletonEnum {
    INSTANCE;
    // fields and methods as in any class
}

SingletonEnum.INSTANCE.doWork();
```

An enum can implement interfaces but can't extend a class. If you need to extend one, use the holder idiom.

#### <span style="color:hsl(165,80%,58%)">How a singleton can still be broken</span>

A private constructor is not the only way to get an object. Java has three more:

- **Reflection** can call a private constructor after `setAccessible(true)`. The defence is a check in the constructor that throws if an instance exists. In `ReflectionSafeSingleton` and `ThreadSafeSingleton` that check has a gap: a reflective call made *before* the first `getInstance()` finds nothing and succeeds. `HolderSingleton` has no gap, because its check itself creates the real instance first.
- **Deserialization** creates an object without calling the constructor. It only matters if the class is [`Serializable`][Serializable]. The defence is a `readResolve()` method, whose return value replaces the new object:

  ```java
  @Serial
  protected Object readResolve() {
      return getInstance();   // not the field: in a fresh JVM it is still null
  }
  ```
- **Cloning** copies an object without the constructor. It only matters if the class, or a parent, is [`Cloneable`][Cloneable]. The defence is to override `clone()` and throw [`CloneNotSupportedException`][CloneNotSupportedException].

| | Safe with threads | Reflection | Deserialization and cloning |
|---|---|---|---|
| No synchronization | no | open | |
| Double-checked locking | yes | constructor check, with the gap above | add the defence if the class allows them |
| Holder idiom | yes | constructor check, no gap | add the defence if the class allows them |
| Enum | yes | refused by Java ([`IllegalArgumentException`][IllegalArgumentException]) | handled by Java |

`SingletonGuardsTest` checks each of these defences.

**Use it when** two instances would be wrong, not merely wasteful.

**Don't use it** as a handy global variable. Callers hide the dependency, and tests can't replace it or start with a clean one. In a Spring application, let the container do it.

**In Spring** ([`SpringSingletonBean`](src/main/java/com/org/pattern/creational/singleton/spring/SpringSingletonBean.java)). Beans are singletons by default, and you write no locking:

```java
@Component
class EmailService { ... }

@Service("singletonDemoOrderService")
class OrderService {
    public OrderService(EmailService emailService) { ... }   // always the same EmailService
}
```

The promise is different, though: one instance **per bean definition per container**, not one per JVM. All request threads share that instance, so don't keep changing data in its fields.

---

### <span style="color:hsl(48,80%,50%)">2. Factory Method</span>

**The problem.** The steps "create a notification, then send it" are the same for email, SMS and push. Only the class after `new` differs. Written directly, the steps are copied for each channel, or fill up with `if` statements.

**The idea.** Write the steps once in a base class and let it call a method to get the object. Each subclass overrides that one method, and so decides which class is created. The overridden method is the factory method.

**Code:** [`creational/factorymethod`](src/main/java/com/org/pattern/creational/factorymethod) · demo: `Notifier.demo()`

| Role | Class |
|---|---|
| Product, the interface callers use | `Notification` |
| Concrete products | `EmailNotification`, `SmsNotification`, `PushNotification` |
| Creator, holds the steps | `Notifier` |
| Concrete creators | `EmailNotifier`, `SmsNotifier`, `PushNotifier` |

```mermaid
classDiagram
    class Notifier {
        <<abstract>>
        +notifyUser(recipient, message) void
        #createNotification()* Notification
    }
    class EmailNotifier {
        #createNotification() Notification
    }
    class SmsNotifier {
        #createNotification() Notification
    }
    class Notification {
        <<interface>>
        +send(recipient, message) void
    }
    Notifier <|-- EmailNotifier
    Notifier <|-- SmsNotifier
    Notifier ..> Notification : uses
    Notification <|.. EmailNotification
    Notification <|.. SmsNotification
    EmailNotifier ..> EmailNotification : creates
    SmsNotifier ..> SmsNotification : creates
```

(The push classes look the same.)

```java
public abstract class Notifier {

    public void notifyUser(String recipient, String message) {
        Notification notification = createNotification();
        notification.send(recipient, message);
    }

    protected abstract Notification createNotification();   // the factory method
}

public class EmailNotifier extends Notifier {
    @Override
    protected Notification createNotification() {
        return new EmailNotification();
    }
}
```

A new channel is two new classes. `Notifier` doesn't change.

**Don't confuse it with a Simple Factory.** `NotificationFactory` in the same package is one: a static `create("EMAIL")` method with a `switch`. It is shorter and often enough, but it isn't this pattern. No subclass decides anything, and each new channel means editing the `switch`.

**Use it when** a base class or framework knows *when* an object is needed but not *which* class.

**Don't use it** when there are no shared steps around the creation. A Simple Factory or a plain constructor is easier to read.

**In Spring** ([`SpringBeanFactory`](src/main/java/com/org/pattern/creational/factorymethod/spring/SpringBeanFactory.java)). A [`@Bean`][Bean] method does the same job without a subclass. Callers ask for the interface, and one method picks the class:

```java
@Bean
public NotificationSender notificationSender() {
    String channel = System.getProperty("notification.channel", "email");
    return switch (channel) {
        case "sms"   -> new SmsSender();
        default      -> new EmailSender();
    };
}
```

Spring Boot can make the same choice from configuration, with [`@ConditionalOnProperty`][ConditionalOnProperty]. The form with subclasses exists too: you extend `AbstractFactoryBean` and override `createInstance()`.

---

### <span style="color:hsl(185,80%,58%)">3. Abstract Factory</span>

**The problem.** A user interface needs a button *and* a checkbox, and they must match. If each is chosen separately, one mistake gives you a Windows button next to a macOS checkbox.

**The idea.** Put the creation of the whole family behind one interface. Choosing the factory once chooses every product, and they always belong together.

**Code:** [`creational/abstractfactory`](src/main/java/com/org/pattern/creational/abstractfactory) · demo: `Application.demo()`

| Role | Class |
|---|---|
| Abstract factory | `GUIFactory` |
| Concrete factories | `WindowsFactory`, `MacFactory` |
| Abstract products | `Button`, `Checkbox` |
| Concrete products | `WindowsButton`, `WindowsCheckbox`, `MacButton`, `MacCheckbox` |
| Client | `Application` |

```mermaid
classDiagram
    class Application {
        +render() void
    }
    class GUIFactory {
        <<interface>>
        +createButton() Button
        +createCheckbox() Checkbox
    }
    Application ..> GUIFactory : asks for the products
    GUIFactory <|.. WindowsFactory
    GUIFactory <|.. MacFactory
    WindowsFactory ..> WindowsButton : creates
    WindowsFactory ..> WindowsCheckbox : creates
    MacFactory ..> MacButton : creates
    MacFactory ..> MacCheckbox : creates
```

The client names only interfaces:

```java
public Application(GUIFactory factory) {
    this.button = factory.createButton();
    this.checkbox = factory.createCheckbox();
}

new Application(new MacFactory()).render();   // everything in macOS style
```

**How it differs from Factory Method:** a factory method creates *one* product and is overridden in a subclass. An abstract factory is an object you pass in, and it creates a *family*.

**Use it when** several objects must come from the same family: UI themes, or the connection, statement and dialect of one database.

**Don't use it** for a single product, or when you often add new *kinds* of product. A `createSlider()` method means changing the interface and every factory.

---

### <span style="color:hsl(323,80%,58%)">4. Builder</span>

**The problem.** A pizza has a size, crust, sauce, toppings and two options. As a constructor call that is `new Pizza("Large", "Thin", "Tomato", List.of(), true, false)`. Nobody can tell what `true, false` means, and each optional value needs another constructor.

**The idea.** Collect the values in a helper object with one named method per value. Its `build()` method checks them and creates the finished object, which can then be immutable.

**Code:** [`creational/builder`](src/main/java/com/org/pattern/creational/builder) · demo: `Pizza.demo()`

```mermaid
classDiagram
    class Builder {
        +size(String) Builder
        +crust(String) Builder
        +sauce(String) Builder
        +toppings(List~String~) Builder
        +extraCheese(boolean) Builder
        +glutenFree(boolean) Builder
        +build() Pizza
    }
    class Pizza {
        -String size
        -String crust
        -String sauce
        -List~String~ toppings
        -boolean extraCheese
        -boolean glutenFree
        -Pizza(Builder)
    }
    Builder ..> Pizza : build() creates
```

`Builder` is a static class nested in `Pizza`, so it can call the private constructor:

```java
Pizza margherita = new Pizza.Builder()
        .size("Large")
        .crust("Thin")
        .sauce("Tomato")
        .toppings(List.of("Mozzarella", "Basil"))
        .build();
```

Each method returns `this`, so the calls chain. Values you leave out keep their defaults. `build()` refuses a blank size and copies the toppings, so later changes to your list don't reach the pizza.

**Use it when** an object has many values, several of them optional, or a rule that involves more than one value.

**Don't use it** for two or three required values. A constructor or a `record` is shorter, and the compiler makes sure nothing is missing. A builder only finds a missing value at runtime, and only if `build()` checks for it.

**In Spring** ([`SpringBuilderPatterns`](src/main/java/com/org/pattern/creational/builder/spring/SpringBuilderPatterns.java)). You meet builders wherever something has many settings:

```java
URI uri = UriComponentsBuilder.newInstance()
        .scheme("https").host("api.example.com")
        .path("/v1/orders/{orderId}")
        .queryParam("status", "ACTIVE")
        .buildAndExpand("ORD-123")
        .toUri();                                  // https://api.example.com/v1/orders/ORD-123?status=ACTIVE

RestClient client = RestClient.builder()
        .baseUrl("https://api.example.com")
        .defaultHeader("X-Api-Key", apiKey)
        .build();
```

Others are [`WebClient.Builder`][WebClient], [`RestTemplateBuilder`][RestTemplateBuilder] and [`SpringApplicationBuilder`][SpringApplicationBuilder].

---

### <span style="color:hsl(100,80%,58%)">5. Prototype</span>

**The problem.** You have a finished object and want another like it, slightly changed. Building it again means knowing its class and repeating every setting. If you only hold a `Shape`, you don't even know whether to write `new Circle` or `new Rectangle`.

**The idea.** Let the object copy itself. The caller asks for `clone()` and gets a new object of the right class with the same values.

**Code:** [`creational/prototype`](src/main/java/com/org/pattern/creational/prototype) · demo: `ShapeRegistry.demo()`

| Role | Class |
|---|---|
| Prototype | `Shape` |
| Concrete prototypes | `Circle`, `Rectangle` |
| Registry of ready-made prototypes | `ShapeRegistry` |

```mermaid
classDiagram
    class Shape {
        <<abstract>>
        #String color
        #int x
        #int y
        #Shape(Shape source)
        +clone()* Shape
    }
    class Circle {
        -double radius
        +clone() Circle
    }
    class Rectangle {
        -double width
        -double height
        +clone() Rectangle
    }
    class ShapeRegistry {
        +register(String key, Shape shape) void
        +get(String key) Shape
    }
    Shape <|-- Circle
    Shape <|-- Rectangle
    ShapeRegistry o--> Shape : keeps prototypes
```

Each class copies its own fields in a **copy constructor**, and `clone()` just calls it:

```java
public Circle(Circle source) {
    super(source);                  // copies color, x, y
    this.radius = source.radius;
}

@Override
public Circle clone() {
    return new Circle(this);
}
```

The registry copies on the way in and on the way out, so nobody can change the stored prototype by accident:

```
Copy 1: Circle{radius=5.0, color=Red, area=78.54}
Copy 2 (recoloured): Circle{radius=5.0, color=Green, area=78.54}
```

The example doesn't use Java's built-in [`Object.clone()`][Object]. That makes a *shallow* copy: a list inside the object would be shared by both copies. In a copy constructor you see how every field is copied, and can copy such a list too.

**Use it when** building an object is slow or takes many settings and you need several similar ones, or when you must copy an object without knowing its class.

**Don't use it** for immutable objects, which can simply be shared. Think twice for objects that point to many others, because you must decide for each one whether to copy it.

**In Spring, the same word means something else** ([`SpringPrototypeBean`](src/main/java/com/org/pattern/creational/prototype/spring/SpringPrototypeBean.java)). [`@Scope("prototype")`][Scope] also gives every caller a new object, but nothing is copied. Spring builds each one from the bean definition.

There is a common mistake here. A prototype bean [`@Autowired`][Autowired] into a singleton is created **once**, when the singleton is. To get a new one each time, ask for it:

```java
@Service
class CheckoutService {
    public ShoppingCart createCart() {
        return context.getBean(ShoppingCart.class);   // a new cart on every call
    }
}
```

Injecting an `ObjectProvider<ShoppingCart>` and calling `getObject()` does the same without the whole context.

---
<a id="structural-patterns"></a>
## <span style="color:hsl(238,80%,58%)"><a name="h-00-structural-patterns"><img src="images/icons/heading/README/00-structural-patterns.svg" height="36" align="middle" alt="Structural Patterns"></a></span>

The seven structural patterns answer one question: how do you combine objects into something bigger without tying them tightly together? Several of them wrap one object in another and look alike in code. What differs is why they wrap.

---

### <span style="color:hsl(15,80%,58%)">6. Adapter</span>

**The problem.** Your code calls `play(type, file)`. The library you want to use offers `playVlc(file)`. The library does the right work but has the wrong method, and you can't change it.

**The idea.** Write a small class that has the interface your code expects and translates each call into the one the library understands.

**Code:** [`structural/adapter`](src/main/java/com/org/pattern/structural/adapter) · demo: `AudioPlayer.demo()`

| Role | Class |
|---|---|
| Target, the interface our code uses | `MediaPlayer` |
| Adaptees, useful but with the wrong methods | `VlcPlayer`, `Mp4Player` |
| Adapter | `MediaAdapter` |
| Client | `AudioPlayer`, plays MP3 itself and hands the rest to the adapter |

```mermaid
classDiagram
    class MediaPlayer {
        <<interface>>
        +play(audioType, fileName) void
    }
    class VlcPlayer {
        +playVlc(fileName) void
    }
    class Mp4Player {
        +playMp4(fileName) void
    }
    MediaPlayer <|.. AudioPlayer
    MediaPlayer <|.. MediaAdapter
    AudioPlayer --> MediaAdapter : other formats
    MediaAdapter --> VlcPlayer : translates to
    MediaAdapter --> Mp4Player : translates to
```

```java
public class MediaAdapter implements MediaPlayer {

    private final VlcPlayer vlcPlayer = new VlcPlayer();
    private final Mp4Player mp4Player = new Mp4Player();

    @Override
    public void play(String audioType, String fileName) {
        switch (audioType.toLowerCase()) {
            case "vlc" -> vlcPlayer.playVlc(fileName);
            case "mp4" -> mp4Player.playMp4(fileName);
            default    -> System.out.println("Unsupported format: " + audioType);
        }
    }
}
```

`MediaAdapter` is the only class that knows both sides. If the library changes, only the adapter changes.

**Use it when** you connect code you can't change, such as a third-party library or a legacy system.

**Don't use it** between two classes you own. Change one of them instead. And if the two sides differ in *meaning*, not just in method names, an adapter only hides the problem.

**In Spring.** The purest example is Spring MVC's `HandlerAdapter`. The dispatcher knows how to call one method, `handle(request, response, handler)`, and there is one adapter for each kind of handler, such as an `@RequestMapping` method.

[`SpringJdbcAdapter`](src/main/java/com/org/pattern/structural/adapter/spring/SpringJdbcAdapter.java) shows a looser one. [`JdbcTemplate`][JdbcTemplate] turns the call you want to write into the calls JDBC needs:

```java
return jdbc.query("SELECT id, name, price FROM product WHERE price < ?", mapper, maxPrice);
```

[`MongoTemplate`][MongoTemplate], [`RedisTemplate`][RedisTemplate], [`KafkaTemplate`][KafkaTemplate] and [`AmqpTemplate`][AmqpTemplate] do this for their drivers. These classes come back under [Template Method](#21-template-method), which explains how they work inside.

---

### <span style="color:hsl(153,80%,58%)">7. Bridge</span>

**The problem.** You draw circles and rectangles, as SVG or on a canvas. With inheritance alone you need `SvgCircle`, `CanvasCircle`, `SvgRectangle` and `CanvasRectangle`. Every new shape and every new output format multiplies the number of classes.

**The idea.** Split the two questions into two hierarchies: *what* is drawn, and *how*. Each shape holds a reference to a drawing API. That reference is the bridge.

**Code:** [`structural/bridge`](src/main/java/com/org/pattern/structural/bridge) · demo: `CircleShape.demo()`

| Role | Class |
|---|---|
| Abstraction, what is drawn | `Shape` |
| Refined abstractions | `CircleShape`, `RectangleShape` |
| Implementor, how it is drawn | `DrawingAPI` |
| Concrete implementors | `SvgDrawingAPI`, `CanvasDrawingAPI` |

```mermaid
classDiagram
    class Shape {
        <<abstract>>
        #DrawingAPI drawingAPI
        +draw()* void
        +resize(double factor)* void
    }
    class DrawingAPI {
        <<interface>>
        +drawCircle(x, y, radius) void
        +drawRectangle(x, y, width, height) void
    }
    Shape o--> DrawingAPI : the bridge
    Shape <|-- CircleShape
    Shape <|-- RectangleShape
    DrawingAPI <|.. SvgDrawingAPI
    DrawingAPI <|.. CanvasDrawingAPI
```

Any shape works with any API:

```java
for (DrawingAPI api : List.of(new SvgDrawingAPI(), new CanvasDrawingAPI())) {
    new CircleShape(10, 20, 5, api).draw();
    new RectangleShape(0, 0, 40, 30, api).draw();
}
```

```
SVG: <circle cx='10.0' cy='20.0' r='5.0'/>
SVG: <rect x='0.0' y='0.0' width='40.0' height='30.0'/>
Canvas: ctx.arc(10.0, 20.0, 5.0, 0, 2*Math.PI)
Canvas: ctx.fillRect(0.0, 0.0, 40.0, 30.0)
```

A third output format is one new class, not one per shape. A new shape is one new class too, as long as the existing drawing methods are enough for it. If it needs a new one, such as `drawTriangle`, every `DrawingAPI` implementation has to add it.

**Use it when** something varies in two independent ways and both will grow.

**Don't use it** when only one side varies. A plain interface with several implementations, as in [Strategy](#20-strategy), is enough. An adapter looks similar but comes later: it joins two things that already exist, while a bridge is designed in from the start.

---

### <span style="color:hsl(290,80%,58%)">8. Composite</span>

**The problem.** A folder contains files and other folders. To add up its size, code has to ask of every entry "are you a file or a folder?" and treat each one differently, at every level.

**The idea.** Give the single item and the group the same interface. A group answers by asking its children, and they answer by asking theirs.

**Code:** [`structural/composite`](src/main/java/com/org/pattern/structural/composite) · demo: `Directory.demo()`

| Role | Class |
|---|---|
| Component, the common interface | `FileSystemComponent` |
| Leaf, has no children | `File` |
| Composite, holds children | `Directory` |

```mermaid
classDiagram
    class FileSystemComponent {
        <<interface>>
        +getName() String
        +getSize() long
        +print(String indent) void
    }
    class File {
        -long size
    }
    class Directory {
        +add(FileSystemComponent) void
        +remove(FileSystemComponent) void
    }
    FileSystemComponent <|.. File
    FileSystemComponent <|.. Directory
    Directory o--> FileSystemComponent : children
```

`Directory` never checks what a child is:

```java
@Override
public long getSize() {
    return children.stream().mapToLong(FileSystemComponent::getSize).sum();
}
```

```
+ root/ (7680 bytes)
  + src/ (2560 bytes)
    - Main.java (2048 bytes)
    - Config.java (512 bytes)
  + test/ (1024 bytes)
    - MainTest.java (1024 bytes)
  - pom.xml (4096 bytes)
```

**Use it when** your data is a tree and callers want to treat a branch like a leaf: menus, organisation charts, nested product bundles.

**Don't use it** when items and groups have little in common. You would end up with methods that make no sense for half of the classes.

**In Spring** ([`SpringCompositePropertySource`](src/main/java/com/org/pattern/structural/composite/spring/SpringCompositePropertySource.java)). [`CompositePropertySource`][CompositePropertySource] *is* a [`PropertySource`][PropertySource] and *holds* other property sources. It asks them in order, and the first one that knows the key wins. So the override must be added first:

```java
composite.addPropertySource(new MapPropertySource("env-overrides", Map.of("app.timeout", "10s")));
composite.addPropertySource(new MapPropertySource("defaults", Map.of("app.timeout", "30s", "app.retries", "3")));

composite.getProperty("app.timeout");   // 10s, from the override
composite.getProperty("app.retries");   // 3, only the defaults have it
```

Spring's [`Environment`][Environment] searches its own list by the same rule. That is why `--server.port=9090` on the command line beats `SERVER_PORT`, which beats `application.yml`, while your code only ever asks for `server.port`.

---

### <span style="color:hsl(68,80%,50%)">9. Decorator</span>

**The problem.** Coffee can come with milk, sugar or vanilla, in any combination. One subclass per combination gives you `MilkSugarCoffee`, `MilkVanillaCoffee` and so on, and each new extra doubles the number.

**The idea.** Make each extra a wrapper. It has the same interface as the coffee, holds a coffee inside, asks it for its answer and adds its own part. As a wrapped coffee is still a coffee, you can wrap it again.

**Code:** [`structural/decorator`](src/main/java/com/org/pattern/structural/decorator) · demo: `VanillaDecorator.demo()`

| Role | Class |
|---|---|
| Component | `Coffee` |
| Concrete component, the innermost object | `SimpleCoffee` |
| Decorator, holds a `Coffee` and passes calls on | `CoffeeDecorator` |
| Concrete decorators | `MilkDecorator`, `SugarDecorator`, `VanillaDecorator` |

```mermaid
classDiagram
    class Coffee {
        <<interface>>
        +getDescription() String
        +getCost() double
    }
    class CoffeeDecorator {
        <<abstract>>
        #Coffee decoratedCoffee
    }
    Coffee <|.. SimpleCoffee
    Coffee <|.. CoffeeDecorator
    CoffeeDecorator o--> Coffee : wraps
    CoffeeDecorator <|-- MilkDecorator
    CoffeeDecorator <|-- SugarDecorator
    CoffeeDecorator <|-- VanillaDecorator
```

```java
public class MilkDecorator extends CoffeeDecorator {
    @Override
    public double getCost() {
        return decoratedCoffee.getCost() + 0.25;   // ask the inner coffee, then add
    }
    // getDescription() works the same way
}

Coffee coffee = new SugarDecorator(new MilkDecorator(new SimpleCoffee()));
```

```
Simple Coffee -> $1.00
Simple Coffee, Milk -> $1.25
Simple Coffee, Milk, Sugar -> $1.35
Simple Coffee, Milk, Sugar, Vanilla -> $1.85
```

Java's streams work this way: `new BufferedReader(new InputStreamReader(new FileInputStream("data.txt")))`.

**Use it when** you want to combine optional extras freely, or add behaviour to one object and not to its whole class.

**Don't use it** when there is only one combination; put the behaviour in the class. Many small wrappers also make debugging harder, and code that checks `instanceof SimpleCoffee` stops working once the coffee is wrapped.

**In Spring** ([`SpringResilience4jDecorator`](src/main/java/com/org/pattern/structural/decorator/spring/SpringResilience4jDecorator.java)). Resilience4j wraps a call with a retry, a circuit breaker and more. The example rebuilds two of those wrappers by hand:

```java
InventoryService service = new RetryDecorator(
        new CircuitBreakerDecorator(new RealInventoryService()), 2);
```

**The order matters.** With the retry outside, the breaker sees and counts every attempt. That is also Resilience4j's default order when you use annotations, however you write them. The fallback therefore belongs on [`@Retry`][Retry], the outer one:

```java
@Retry(name = "inventory", fallbackMethod = "stockFallback")
@CircuitBreaker(name = "inventory")
public String checkStock(String productId) { ... }
```

On [`@CircuitBreaker`][CircuitBreaker], the fallback would answer the first failure, and the retry would never see an error to retry. [`circuit-breaker-service`](../microservice-patterns/README.md#1-circuit-breaker--circuit-breaker-service) runs this setup for real.

---

### <span style="color:hsl(205,80%,58%)">10. Facade</span>

**The problem.** To watch a film you dim the lights, switch on the projector, set wide screen, switch on the sound, set the volume and start the player. Every caller has to know all the devices and the right order.

**The idea.** Put the steps in one class with a simple method for each thing the user wants to do.

**Code:** [`structural/facade`](src/main/java/com/org/pattern/structural/facade) · demo: `HomeTheaterFacade.demo()`

| Role | Class |
|---|---|
| Facade | `HomeTheaterFacade` |
| Subsystem | `DVDPlayer`, `Projector`, `SoundSystem`, `Lights` |

```mermaid
flowchart LR
    Client -->|"watchMovie()<br/>endMovie()"| HomeTheaterFacade
    HomeTheaterFacade --> Lights
    HomeTheaterFacade --> Projector
    HomeTheaterFacade --> SoundSystem
    HomeTheaterFacade --> DVDPlayer
```

```java
public void watchMovie(String movie) {
    lights.dim(10);
    projector.on();
    projector.setWideScreenMode();
    sound.on();
    sound.setSurroundSound();
    sound.setVolume(8);
    dvd.on();
    dvd.play(movie);
}
```

The devices don't know about the facade. A caller who needs fine control can still use them directly.

**Use it when** most callers need the same few steps from a complicated set of classes. In a layered application, a service class is often a facade over repositories and external APIs.

**Don't use it** as a place for everything. A facade that collects unrelated methods becomes the class every change has to touch. Business rules belong in the classes behind it.

---

### <span style="color:hsl(343,80%,58%)">11. Flyweight</span>

**The problem.** A forest has a million trees. If every `Tree` object stores its own name, colour and texture, the same few values take up memory a million times.

**The idea.** Split the data in two. What is the same for many trees (**intrinsic** state) goes into one shared object. What differs per tree (**extrinsic** state, here the position) stays outside and is passed in when needed.

**Code:** [`structural/flyweight`](src/main/java/com/org/pattern/structural/flyweight) · demo: `Forest.demo()`

| Role | Class |
|---|---|
| Flyweight, the shared part | `TreeType` |
| Context, the part per tree | `Tree` |
| Flyweight factory, makes sure equal types are shared | `TreeFactory` |
| Client | `Forest` |

```mermaid
flowchart LR
    subgraph trees["Tree: one per tree, holds x and y"]
        T1["(30, 63)"]
        T2["(48, 84)"]
        T3["(82, 2)"]
    end
    subgraph types["TreeType: shared"]
        Oak["Oak, Green, rough"]
        Pine["Pine, DarkGreen, smooth"]
    end
    T1 --> Oak
    T2 --> Oak
    T3 --> Pine
```

The factory returns an existing object if there is one:

```java
public static TreeType getTreeType(String name, String color, String texture) {
    return cache.computeIfAbsent(List.of(name, color, texture), key -> new TreeType(name, color, texture));
}
```

The demo plants eight trees and ends with `Unique TreeType objects created: 2 (for 8 trees)`.

The shared object must be **immutable**, as `TreeType` is. If one tree could change its colour, every tree of that type would change.

**Use it when** you have measured that a very large number of similar objects fills the memory. Java does it for you with string literals and with small `Integer` values from `Integer.valueOf`.

**Don't use it** for a few thousand objects. You pay with a cache that is never emptied and with data split over two classes.

---

### <span style="color:hsl(120,80%,58%)">12. Proxy</span>

**The problem.** Loading an image from disk is slow. A page with fifty images should not load them all if the reader only looks at two. But the code that shows an image shouldn't have to think about loading.

**The idea.** Put a stand-in in front of the real object. It has the same interface, so callers don't notice, and it decides if and when the real object is used.

**Code:** [`structural/proxy`](src/main/java/com/org/pattern/structural/proxy) · demo: `ProxyImage.demo()`

| Role | Class |
|---|---|
| Subject, the common interface | `Image` |
| Real subject, slow to create | `RealImage` |
| Proxy | `ProxyImage` |

```mermaid
sequenceDiagram
    participant Client
    participant P as ProxyImage
    participant R as RealImage
    Client->>P: getFileName()
    P-->>Client: photo.jpg (nothing loaded)
    Client->>P: display()
    P->>R: new RealImage("photo.jpg")
    Note over R: loads from disk
    P->>R: display()
    Client->>P: display()
    P->>R: display()
    Note over P,R: second call: no loading
```

```java
@Override
public void display() {
    if (realImage == null) {
        realImage = new RealImage(fileName);
    }
    realImage.display();
}
```

This is a *virtual* proxy, which delays expensive work. The other common kinds have the same shape and a different reason: a *protection* proxy checks permissions, a *caching* proxy remembers results, and a *remote* proxy stands for an object on another machine.

**Proxy or decorator?** Both wrap an object behind its own interface. A decorator adds to the result, and the caller chooses the wrappers. A proxy controls access, and the caller usually doesn't know it is there.

**Use it when** access to an object needs a rule that neither the caller nor the object should contain.

**Don't use it** when the caller should know about the cost. A remote call that looks like a local method invites people to call it in a loop.

**In Spring** ([`SpringAopProxy`](src/main/java/com/org/pattern/structural/proxy/spring/SpringAopProxy.java)). This is how Spring's annotations work. Your class only *carries* the annotation. Spring injects a proxy that reads it and acts:

```java
@Service
class OrderServiceImpl implements OrderService {

    @Transactional                                    // proxy: begin, call, commit or roll back
    public void placeOrder(String orderId) { ... }

    @Async                                            // proxy: run on another thread
    public CompletableFuture<String> processAsync(String orderId) { ... }

    @Cacheable(value = "orders", key = "#orderId")    // proxy: skip the call if cached
    public String findOrder(String orderId) { ... }
}
```

The injected object's class is `OrderServiceImpl$$SpringCGLIB$$0`, a generated subclass. There is one proxy for all three annotations, not one each: it runs the step that belongs to the method you call. Your own [`@Aspect`](https://github.com/eclipse-aspectj/aspectj/blob/V1_9_25_1/runtime/src/main/java/org/aspectj/lang/annotation/Aspect.java) classes work through the same kind of proxy. Spring can also build it as a JDK dynamic proxy, which implements the bean's interfaces instead of extending its class; Spring Boot uses the subclass (CGLIB) by default.

Two things follow, and both cause real bugs:

- **The annotation needs its switch.** Without `@EnableAsync` and `@EnableCaching`, [`@Async`][Async] and [`@Cacheable`][Cacheable] do nothing, and there is no warning. Here `ProxyConfig` turns them on.
- **Calls inside the class skip the proxy.** If `placeOrder` calls `this.findOrder(...)`, the call never leaves the real object, so there is no caching.

`SpringAopProxyTest` proves the first point: it fails when `ProxyConfig` is removed.

---
<a id="behavioral-patterns"></a>
## <span style="color:hsl(258,80%,58%)"><a name="h-00-behavioral-patterns"><img src="images/icons/heading/README/00-behavioral-patterns.svg" height="36" align="middle" alt="Behavioral Patterns"></a></span>

The eleven behavioral patterns are about who does what, and who tells whom. Most of them take a decision out of a long `if` or a tangle of references and give it to an object of its own.

---

### <span style="color:hsl(35,80%,58%)">13. Chain of Responsibility</span>

**The problem.** A support ticket may be solved by the first line, the second line or engineering. If the sender has to pick, every sender needs to know all the teams and their rules.

**The idea.** Line the handlers up. The sender gives the request to the first one. Each handler either deals with it or passes it to the next.

**Code:** [`behavioral/chainofresponsibility`](src/main/java/com/org/pattern/behavioral/chainofresponsibility) · demo: `Level3Support.demo()`

| Role | Class |
|---|---|
| Handler, knows the next one | `SupportHandler` |
| Concrete handlers | `Level1Support`, `Level2Support`, `Level3Support` |
| Request | `SupportTicket` |

This is a ticket of severity 3 on its way through the chain:

```mermaid
sequenceDiagram
    participant Client
    participant L1 as Level1Support
    participant L2 as Level2Support
    participant L3 as Level3Support
    Client->>L1: handle(ticket)
    Note over L1: severity 3 is above 1
    L1->>L2: escalate: handle(ticket)
    Note over L2: severity 3 is above 2
    L2->>L3: escalate: handle(ticket)
    Note over L3: resolves the ticket
```

```java
l1.setNext(l2).setNext(l3);   // setNext returns the next handler, so calls chain
l1.handle(new SupportTicket(3, "Data corruption in prod", 3));
```

```
L1 escalating ticket #3 (severity=3)
L2 escalating ticket #3 (severity=3)
L3 Engineering resolved ticket #3: Data corruption in prod
```

A handler knows its own limit and its successor, nothing more. You can add or reorder handlers without touching the others.

**Use it when** several handlers might take a request and the list should be easy to change.

**Don't use it** when you already know who handles what. A `Map` from type to handler is faster and clearer. Also decide what happens when nobody handles the request. `SupportHandler.escalate()` prints a message at the end of the chain; without something like that, requests vanish silently.

**In Spring** ([`SpringSecurityFilterChain`](src/main/java/com/org/pattern/behavioral/chainofresponsibility/spring/SpringSecurityFilterChain.java)). Spring Security's filters and Spring Cloud Gateway's route filters are chains with one difference: normally *every* filter runs, does its part and passes the request on. A filter ends the chain only to refuse:

```java
if (authHeader == null || !authHeader.startsWith("Bearer ")) {
    response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Missing token");
    return;                      // stop here: the endpoint is never reached
}
chain.doFilter(req, res);        // pass it on
```

This demo filter only looks for the word `Bearer` and accepts any token. A real one checks the token's signature and expiry.

---

### <span style="color:hsl(173,80%,58%)">14. Command</span>

**The problem.** A remote control has buttons, and the user wants an undo button. If each button calls `light.turnOn()` directly, the remote must know every device, and nothing remembers what was done.

**The idea.** Turn each action into an object with `execute()` and `undo()`. An action that is an object can be stored in a list, sent through a queue, logged or reversed.

**Code:** [`behavioral/command`](src/main/java/com/org/pattern/behavioral/command) · demo: `RemoteControl.demo()`

| Role | Class |
|---|---|
| Command | `Command` |
| Concrete commands | `LightOnCommand`, `LightOffCommand` |
| Invoker, runs commands and keeps the history | `RemoteControl` |
| Receiver, does the work | `Light` |

```mermaid
sequenceDiagram
    participant Client
    participant R as RemoteControl
    participant C as LightOnCommand
    participant L as Light
    Client->>R: press(command)
    R->>C: execute()
    C->>L: turnOn()
    Note over R: history.push(command)
    Client->>R: undoLast()
    Note over R: history.pop()
    R->>C: undo()
    C->>L: turnOff()
```

```java
public void press(Command command) {
    command.execute();
    history.push(command);
}

public void undoLast() {
    if (!history.isEmpty()) {
        Command last = history.pop();
        System.out.print("Undo -> ");
        last.undo();
    }
}
```

`RemoteControl` never mentions `Light`. A command for a fan or a door needs no change here.

One simplification to know about: `LightOnCommand.undo()` always switches the light off, even if it was already on before the command. A strict undo stores the old state in `execute()` and restores that.

**Use it when** you need undo, a queue, a schedule or a log of actions.

**Don't use it** when an action is only called and then forgotten. A method call or a `Runnable` does that without a class per action.

---

### <span style="color:hsl(310,80%,58%)">15. Iterator</span>

**The problem.** A collection of books should let callers go through it. If it hands out its internal list, callers can change that list, and you can never store the books in another way.

**The idea.** Hand out a small object that knows the current position and has two methods: `hasNext()` and `next()`. The caller moves through the books without seeing how they are stored.

**Code:** [`behavioral/iterator`](src/main/java/com/org/pattern/behavioral/iterator) · demo: `BookCollection.demo()`

| Role | Class |
|---|---|
| Aggregate, creates iterators | `BookCollection`, which implements [`Iterable<Book>`][Iterable] |
| Iterator | the object returned by `iterator()` or `reverseIterator()` |
| Element | `Book` |

`iterator()` returns the list's own iterator. `reverseIterator()` is written out, so you can see what an iterator is:

```java
public Iterator<Book> reverseIterator() {
    return new Iterator<>() {
        private int next = books.size() - 1;      // the position lives here, not in the collection

        @Override
        public boolean hasNext() {
            return next >= 0;
        }

        @Override
        public Book next() {
            if (!hasNext()) throw new NoSuchElementException();
            return books.get(next--);
        }
    };
}
```

Because each iterator keeps its own position, several loops can run over the same collection without disturbing each other. And because `BookCollection` is `Iterable`, the for-each loop works:

```java
for (Book book : library) { ... }
```

**Use it when** you write your own collection, or read something too big to load at once, such as the pages of a remote API.

**Don't use it** by hand when a Java collection does the job. `List`, `Set` and `Stream` already have it, and since Java 21 a list also has `reversed()`.

---

### <span style="color:hsl(88,80%,58%)">16. Mediator</span>

**The problem.** In a group chat, everyone talks to everyone. If each user holds references to all the others, ten users need ninety references, and each new user changes all of them.

**The idea.** Put one object in the middle. Users know only the chat room, and the chat room knows the users.

**Code:** [`behavioral/mediator`](src/main/java/com/org/pattern/behavioral/mediator) · demo: `ChatRoom.demo()`

| Role | Class |
|---|---|
| Mediator | `ChatMediator` |
| Concrete mediator | `ChatRoom` |
| Colleague | `ChatUser` |
| Concrete colleague | `ConcreteUser` |

```mermaid
sequenceDiagram
    participant Alice as Alice (ConcreteUser)
    participant Room as ChatRoom
    participant Bob as Bob (ConcreteUser)
    participant Carol as Carol (ConcreteUser)
    Note over Alice: send("Hello everyone!")
    Alice->>Room: sendMessage("Hello everyone!", alice)
    Room->>Bob: receive("Hello everyone!", "Alice")
    Room->>Carol: receive("Hello everyone!", "Alice")
```

```java
@Override
public void sendMessage(String message, ChatUser sender) {
    users.stream()
            .filter(u -> u != sender)                              // not back to the sender
            .forEach(u -> u.receive(message, sender.getName()));
}
```

Rules about the conversation, such as muting a user, now have one obvious place.

**Use it when** many objects react to each other and nobody can follow who calls whom any more. Form fields that switch each other on and off are the classic case.

**Don't use it** for two or three objects. And watch its size: a mediator that takes over the work of its colleagues becomes the class that does everything.

---

### <span style="color:hsl(225,80%,58%)">17. Memento</span>

**The problem.** A text editor needs undo, so something must save old versions of its content and cursor. If the history class reads and writes those fields itself, they are no longer private, and every new field in the editor breaks the history.

**The idea.** Let the editor write its state into a sealed snapshot and read it back later. The history keeps the snapshots but can't look inside.

**Code:** [`behavioral/memento`](src/main/java/com/org/pattern/behavioral/memento) · demo: `EditorHistory.demo()`

| Role | Class |
|---|---|
| Originator, creates and restores snapshots | `TextEditor` |
| Memento, the snapshot | `TextEditor.EditorMemento` |
| Caretaker, stores snapshots | `EditorHistory` |

```mermaid
sequenceDiagram
    participant Client
    participant E as TextEditor
    participant H as EditorHistory
    Client->>E: type("Hello")
    Client->>E: save()
    E-->>Client: memento
    Client->>H: push(memento)
    Client->>E: type(", World")
    Client->>H: pop()
    H-->>Client: memento
    Client->>E: restore(memento)
    Note over E: content is "Hello" again
```

The snapshot is a nested class whose members are all private. In Java the enclosing class may read them, and nobody else:

```java
public EditorMemento save() {
    return new EditorMemento(content, cursorPosition);
}

public void restore(EditorMemento memento) {
    this.content = memento.content;
    this.cursorPosition = memento.cursorPosition;
}

public static final class EditorMemento {
    private final String content;
    private final int cursorPosition;

    private EditorMemento(String content, int cursorPosition) { ... }
}
```

**Memento or command?** Both give you undo. A memento stores the *state* before a change; a [command](#14-command) stores the *action* and how to reverse it. Mementos are simpler and take more memory.

**Use it when** you must be able to return to an earlier state and that state should stay private.

**Don't use it** when snapshots are large and frequent. Store the changes instead. If the state contains mutable objects, copy them into the snapshot, or it will change along with the original.

---

### <span style="color:hsl(3,80%,58%)">18. Observer</span>

**The problem.** When a stock price changes, traders want to know. If they keep asking, most of the questions are wasted. If the market calls each trader's class directly, the market has to change for each new kind of listener.

**The idea.** Let interested objects sign up through a small interface. When something happens, the subject calls everyone on the list, without knowing who they are.

**Code:** [`behavioral/observer`](src/main/java/com/org/pattern/behavioral/observer) · demo: `StockTrader.demo()`

| Role | Class |
|---|---|
| Subject, keeps the list and notifies | `StockMarket` |
| Observer | `StockObserver` |
| Concrete observer | `StockTrader` |

```mermaid
sequenceDiagram
    participant Client
    participant M as StockMarket
    participant A as Alice (StockTrader)
    participant B as Bob (StockTrader)
    Client->>M: subscribe(alice)
    Client->>M: subscribe(bob)
    Client->>M: setPrice(183.50)
    M->>A: onPriceChanged("AAPL", 183.50, +3.50)
    M->>B: onPriceChanged("AAPL", 183.50, +3.50)
    Client->>M: unsubscribe(bob)
    Client->>M: setPrice(190.00)
    M->>A: onPriceChanged("AAPL", 190.00, +6.50)
```

```java
public void setPrice(double newPrice) {
    double change = newPrice - price;
    this.price = newPrice;
    notifyObservers(change);
}

private void notifyObservers(double change) {
    observers.forEach(o -> o.onPriceChanged(symbol, price, change));
}
```

The list is a `CopyOnWriteArrayList`, because an observer may well unsubscribe *while* it is being notified. With an `ArrayList`, that ends in a `ConcurrentModificationException`.

**Use it when** one change interests several objects, and the list of those objects changes.

**Don't use it** when the steps must happen in a certain order or all succeed together. Call them directly, so that a reader can see the sequence. And remember to unsubscribe: the subject's list keeps every observer in memory.

**In Spring** ([`SpringApplicationEventObserver`](src/main/java/com/org/pattern/behavioral/observer/spring/SpringApplicationEventObserver.java)). Spring keeps the list for you. A service publishes an event, and every method with [`@EventListener`][EventListener] for that type is called:

```java
// OrderService, the subject
publisher.publishEvent(new OrderPlacedEvent(this, orderId, customerId));

// EmailNotificationListener, an observer; InventoryListener is another
@EventListener
public void onOrderPlaced(OrderPlacedEvent event) { ... }
```

By default, listeners run **on the publisher's thread, one after another**. A slow listener slows down `placeOrder`, and an exception in a listener reaches it. Add [`@Async`][Async] to a listener that shouldn't hold up the caller.

Events stay inside one application. Spring Cloud Bus sends them to other instances through Kafka or RabbitMQ.

---

### <span style="color:hsl(140,80%,58%)">19. State</span>

**The problem.** What a traffic light does next depends on its colour. The first version is an `if` on the colour. Then every method gets the same `if`, and a new colour means finding all of them.

**The idea.** Make each state a class that contains the behaviour for that state. The light holds its current state object and passes the call to it. To change state, it swaps the object.

**Code:** [`behavioral/state`](src/main/java/com/org/pattern/behavioral/state) · demo: `TrafficLight.demo()`

| Role | Class |
|---|---|
| Context | `TrafficLight` |
| State | `TrafficLightState` |
| Concrete states | `RedState`, `GreenState`, `YellowState` |

```mermaid
stateDiagram-v2
    direction LR
    [*] --> RedState
    RedState --> GreenState: change()
    GreenState --> YellowState: change()
    YellowState --> RedState: change()
```

```java
// TrafficLight: no colours, no conditions
public void change() {
    state.handle(this);
}

// GreenState: does its work and names the next state
@Override
public void handle(TrafficLight light) {
    System.out.println("GREEN: Go! Switching to YELLOW.");
    light.setState(new YellowState());
}
```

**Use it when** several methods behave differently depending on the same status field.

**Don't use it** for two states and one method; an `if` is easier to read. When the states only form a table ("in state A, event X leads to B"), an enum or a map shows the whole table at a glance, while state classes spread it over many files.

**In Spring** ([`SpringStateMachineDemo`](src/main/java/com/org/pattern/behavioral/state/spring/SpringStateMachineDemo.java)). The example runs an order through its life with hand-written state classes:

```mermaid
stateDiagram-v2
    direction LR
    [*] --> PENDING
    PENDING --> PAID: PAY
    PAID --> PROCESSING: START_PROCESSING
    PROCESSING --> SHIPPED: SHIP
    SHIPPED --> DELIVERED: DELIVER
    PENDING --> CANCELLED: CANCEL
    PAID --> CANCELLED: CANCEL
```

An event that a state doesn't accept leaves the order where it is. `SHIP` in `PAID`, for example, only prints `[PAID] invalid event: SHIP`.

The Spring Statemachine library describes the same thing as configuration, one line per arrow:

```java
transitions
    .withExternal().source(PENDING).target(PAID).event(PAY)
    .and()
    .withExternal().source(PAID).target(PROCESSING).event(START_PROCESSING);
```

It is not a dependency here, and think before you add it: its open-source line ended with 4.0.x, which is built on Spring Framework 6.2, not on Boot 4 (as of 2026).

---

### <span style="color:hsl(278,80%,58%)">20. Strategy</span>

**The problem.** There are several ways to do one job: sort with one algorithm or another, pay by card or by PayPal. With a `switch` inside the class, every new way means changing and retesting that class.

**The idea.** Put each way in its own class behind a common interface. The class that needs the job done holds one of them and doesn't care which.

**Code:** [`behavioral/strategy`](src/main/java/com/org/pattern/behavioral/strategy) · demo: `Sorter.demo()`

| Role | Class |
|---|---|
| Context | `Sorter` |
| Strategy | `SortStrategy` |
| Concrete strategies | `BubbleSortStrategy`, `QuickSortStrategy`, `MergeSortStrategy` |

```mermaid
classDiagram
    class Sorter {
        -SortStrategy strategy
        +setStrategy(SortStrategy) void
        +sort(int[] array) void
    }
    class SortStrategy {
        <<interface>>
        +sort(int[] array) void
        +getName() String
    }
    Sorter o--> SortStrategy : delegates to
    SortStrategy <|.. BubbleSortStrategy
    SortStrategy <|.. QuickSortStrategy
    SortStrategy <|.. MergeSortStrategy
```

```java
Sorter sorter = new Sorter(new BubbleSortStrategy());
sorter.sort(data1);

sorter.setStrategy(new QuickSortStrategy());   // same Sorter, different algorithm
sorter.sort(data2);
```

**Strategy or state?** The classes look the same. In Strategy, someone *outside* chooses, and the strategies don't know each other. In [State](#19-state), the states *themselves* move the object from one to the next.

**Use it when** there are several ways to do the same job and the choice is made at runtime or by configuration.

**Don't use it** for one way that might someday become two. And if a strategy is a single small function, pass a lambda: `list.sort(comparator)` is this pattern without extra classes.

**In Spring** ([`SpringConditionalStrategy`](src/main/java/com/org/pattern/behavioral/strategy/spring/SpringConditionalStrategy.java)). The choice can be made in two places.

*For each request:* inject all implementations as a list and pick one by its key. A new payment type is one new bean:

```java
public PaymentService(List<PaymentStrategy> strategyList) {      // Spring passes in every one
    this.strategies = strategyList.stream()
            .collect(Collectors.toMap(PaymentStrategy::getType, Function.identity()));
}

public String processPayment(String type, double amount) {
    PaymentStrategy strategy = strategies.get(type.toUpperCase());
    if (strategy == null) throw new IllegalArgumentException("Unknown payment type: " + type);
    return strategy.pay(amount);
}
```

*Once, at startup:* [`@ConditionalOnProperty`][ConditionalOnProperty] or [`@Profile`][Profile] decides which bean exists at all. In the example, `cache.strategy=redis` creates one bean, and `caffeine` or no setting at all creates the other.

---

### <span style="color:hsl(55,80%,50%)">21. Template Method</span>

**The problem.** Reading a CSV file and reading a PDF go through the same steps: extract, parse, analyse, report. Only two of the steps differ. Two separate classes copy the rest, and the copies drift apart.

**The idea.** Write the order of the steps once, in a method of the base class, and leave the varying steps to subclasses.

**Code:** [`behavioral/templatemethod`](src/main/java/com/org/pattern/behavioral/templatemethod) · demo: `PdfDataMiner.demo()`

| Role | Class |
|---|---|
| Abstract class with the template method `mine()` | `DataMiner` |
| Concrete classes | `CsvDataMiner`, `PdfDataMiner` |

```mermaid
classDiagram
    class DataMiner {
        <<abstract>>
        +mine(String path) void
        #extractData(String path)* String
        #parseData(String rawData)* String
        #analyzeData(String data) String
        #sendReport(String analysis) void
    }
    class CsvDataMiner {
        #extractData(String path) String
        #parseData(String rawData) String
    }
    class PdfDataMiner {
        #extractData(String path) String
        #parseData(String rawData) String
        #sendReport(String analysis) void
    }
    DataMiner <|-- CsvDataMiner
    DataMiner <|-- PdfDataMiner
```

```java
public final void mine(String path) {          // final: nobody changes the order
    String rawData = extractData(path);        // abstract: every subclass must write it
    String parsedData = parseData(rawData);    // abstract
    String analysis = analyzeData(parsedData); // has a default, may be overridden
    sendReport(analysis);                      // has a default; PdfDataMiner overrides it
}
```

A step with a default that subclasses *may* override is called a **hook**.

**Use it when** several classes follow the same steps and differ only in some of them.

**Don't use it** when the steps vary independently of each other. A class can only extend one base class, so combinations don't work. Pass the varying steps in as objects instead, which is [Strategy](#20-strategy).

**In Spring** ([`SpringTemplateMethod`](src/main/java/com/org/pattern/behavioral/templatemethod/spring/SpringTemplateMethod.java)). The form with subclasses is alive in `OncePerRequestFilter`: it makes sure that a filter runs once per request, and you write `doFilterInternal()`.

The `*Template` classes keep the idea but drop the subclass. The fixed steps are in the template, and you pass the varying step in as a lambda, a **callback**:

```java
RowMapper<String> mapper = (rs, rowNum) -> rs.getString("order_id");   // the only step that is yours

List<String> orders = jdbc.query(
        "SELECT order_id FROM orders WHERE status = ?", mapper, "ACTIVE");
```

[`JdbcTemplate`][JdbcTemplate] opens the connection, runs the statement, translates the exceptions and closes everything, also when something fails. [`TransactionTemplate`][TransactionTemplate] does the same around a transaction, and [`JmsTemplate`][JmsTemplate] around a messaging session.

---

### <span style="color:hsl(193,80%,58%)">22. Visitor</span>

**The problem.** You have circles, rectangles and triangles, and keep needing new operations on them: area, perimeter, export. Adding each one as a method means changing every shape class every time, and the shapes fill up with things that have little to do with being a shape.

**The idea.** Turn it round. Each *operation* becomes a class with one method per shape. The shapes get a single method, `accept`, which lets an operation in.

**Code:** [`behavioral/visitor`](src/main/java/com/org/pattern/behavioral/visitor) · demo: `PerimeterCalculatorVisitor.demo()`

| Role | Class |
|---|---|
| Visitor, one method per shape | `ShapeVisitor` |
| Concrete visitors, one per operation | `AreaCalculatorVisitor`, `PerimeterCalculatorVisitor` |
| Element | `VisitableShape` |
| Concrete elements | `Circle`, `Rectangle`, `Triangle` |

```mermaid
sequenceDiagram
    participant Client
    participant C as Circle
    participant V as AreaCalculatorVisitor
    Client->>C: accept(visitor)
    Note over C: "I am a Circle"
    C->>V: visit(this), the Circle version
    V->>C: getRadius()
    C-->>V: 5.0
    Note over V: prints the area, 78.54
```

Why the detour through `accept`? The client only has a `VisitableShape`, and Java picks an overloaded method by the type the *compiler* sees, so `visitor.visit(shape)` wouldn't even compile. Inside `Circle`, the type of `this` is known:

```java
public class Circle implements VisitableShape {
    @Override
    public void accept(ShapeVisitor visitor) {
        visitor.visit(this);              // this is a Circle, so visit(Circle) is chosen
    }
}
```

The method that finally runs depends on two objects, the shape and the visitor. That is called **double dispatch**.

**Use it when** the set of classes is stable and the operations keep growing, as with the syntax tree in a compiler.

**Don't use it** when you often add new shapes. Each one needs a new method in *every* visitor.

Since Java 21 there is often a simpler way. Make the interface `sealed` and write the operation as a `switch` over the types. The compiler tells you if a shape is missing, and you need no `accept` method.

---

### <span style="color:hsl(330,80%,58%)">23. Interpreter</span>

**The problem.** Access rules such as "(ADMIN or MANAGER) and ACTIVE" change often, and are sometimes made by users. Written as Java conditions, each new rule needs a new release.

**The idea.** Give each element of the rule language its own class: one for a word, one for AND, one for OR. A rule is then a tree of small objects that you can put together at runtime, and evaluating the rule means asking the object at the top.

**Code:** [`behavioral/interpreter`](src/main/java/com/org/pattern/behavioral/interpreter) · demo: `InterpreterDemo.demo()`

| Role | Class |
|---|---|
| Expression | `Expression` |
| Terminal expression, a leaf: is this word present? | `TerminalExpression` |
| Non-terminal expressions, combine two others | `AndExpression`, `OrExpression` |

```mermaid
flowchart TD
    AND["canAccess<br/>AndExpression"] --> OR["hasRole<br/>OrExpression"]
    AND --> ACTIVE["isActive<br/>TerminalExpression: ACTIVE"]
    OR --> ADMIN["isAdmin<br/>TerminalExpression: ADMIN"]
    OR --> MANAGER["isManager<br/>TerminalExpression: MANAGER"]
```

```java
Expression hasRole   = new OrExpression(isAdmin, isManager);
Expression canAccess = new AndExpression(hasRole, isActive);

canAccess.interpret("ADMIN ACTIVE");      // true
canAccess.interpret("USER ACTIVE");       // false: no role
canAccess.interpret("ADMIN SUSPENDED");   // false: not active
```

`AndExpression` asks its left and right side and combines the answers. The sides may be trees themselves, so this is a [composite](#8-composite) that can be evaluated.

`TerminalExpression` compares whole words. A simple `contains("ACTIVE")` would let an `INACTIVE` user in.

The example builds the tree by hand. Turning the *text* of a rule into such a tree is the job of a parser, which the pattern doesn't cover.

**Use it when** you have a small language with few rules that are combined in many ways.

**Don't use it** for a language that grows. You get a class for every grammar rule, and still need a parser. Use an existing one, for example Spring's expression language (SpEL).

---

<a id="pattern-summary-table"></a>
## <span style="color:hsl(108,80%,58%)"><a name="h-00-pattern-summary-table"><img src="images/icons/heading/README/00-pattern-summary-table.svg" height="36" align="middle" alt="Pattern Summary Table"></a></span>

| # | Pattern | In one line | You need it when... |
|---|---|---|---|
| | **Creational** | | |
| 1 | [Singleton](#1-singleton) | one instance for everyone | two instances would be wrong |
| 2 | [Factory Method](#2-factory-method) | a subclass decides what is created | the steps are shared, the class after `new` is not |
| 3 | [Abstract Factory](#3-abstract-factory) | one factory for a matching family | products must fit together |
| 4 | [Builder](#4-builder) | named values, then `build()` | a constructor has too many parameters |
| 5 | [Prototype](#5-prototype) | copy an existing object | you need a similar object without knowing its class |
| | **Structural** | | |
| 6 | [Adapter](#6-adapter) | translate one interface into another | useful code has the wrong methods |
| 7 | [Bridge](#7-bridge) | separate *what* from *how* | two things vary and the classes multiply |
| 8 | [Composite](#8-composite) | treat a group like a single item | your data is a tree |
| 9 | [Decorator](#9-decorator) | wrap to add behaviour | extras can be combined freely |
| 10 | [Facade](#10-facade) | one simple door to many classes | every caller repeats the same steps |
| 11 | [Flyweight](#11-flyweight) | share what is equal | huge numbers of similar objects fill the memory |
| 12 | [Proxy](#12-proxy) | a stand-in that controls access | loading, caching or permissions should stay invisible |
| | **Behavioral** | | |
| 13 | [Chain of Responsibility](#13-chain-of-responsibility) | pass it on until someone handles it | the sender shouldn't pick the handler |
| 14 | [Command](#14-command) | an action as an object | you need undo, a queue or a log |
| 15 | [Iterator](#15-iterator) | step through without seeing the storage | you write your own collection |
| 16 | [Mediator](#16-mediator) | everyone talks to the middle | many objects refer to each other |
| 17 | [Memento](#17-memento) | a sealed snapshot | you must go back to an earlier state |
| 18 | [Observer](#18-observer) | sign up and be told | one change interests many |
| 19 | [State](#19-state) | one class per state | the same status `if` is in every method |
| 20 | [Strategy](#20-strategy) | interchangeable ways to do one job | a `switch` picks the algorithm |
| 21 | [Template Method](#21-template-method) | fixed steps, some left open | classes copy the same procedure |
| 22 | [Visitor](#22-visitor) | one class per operation | new operations keep coming, new types don't |
| 23 | [Interpreter](#23-interpreter) | a rule as a tree of objects | small rules are combined at runtime |

---

<a id="gof--spring-boot--spring-cloud-mapping"></a>
## <span style="color:hsl(198,80%,58%)"><a name="h-00-gof-spring-boot-spring-cloud-mapping"><img src="images/icons/heading/README/00-gof-spring-boot-spring-cloud-mapping.svg" height="36" align="middle" alt="GoF → Spring Boot / Spring Cloud Mapping"></a></span>

Where you have already used these patterns in Spring, perhaps without noticing:

| Pattern | In Spring and Spring Cloud |
|---|---|
| Singleton | the default scope of every [`@Bean`][Bean] and [`@Component`][Component], one per [`ApplicationContext`][ApplicationContext] |
| Factory Method | `@Bean` methods behind [`BeanFactory`][BeanFactory]; `AbstractFactoryBean.createInstance()` |
| Builder | [`UriComponentsBuilder`][UriComponentsBuilder], [`RestClient.Builder`][RestClient], [`WebClient.Builder`][WebClient], [`RestTemplateBuilder`][RestTemplateBuilder], [`SpringApplicationBuilder`][SpringApplicationBuilder], [`AuthenticationManagerBuilder`][AuthenticationManagerBuilder] |
| Prototype | same goal as [`@Scope("prototype")`][Scope], but Spring builds new objects instead of copying |
| Adapter | `HandlerAdapter` in Spring MVC; more loosely [`JdbcTemplate`][JdbcTemplate], [`MongoTemplate`][MongoTemplate], [`RedisTemplate`][RedisTemplate], [`KafkaTemplate`][KafkaTemplate], [`AmqpTemplate`][AmqpTemplate] |
| Composite | [`CompositePropertySource`][CompositePropertySource] |
| Decorator | Resilience4j's [`@Retry`][Retry], [`@CircuitBreaker`][CircuitBreaker], [`@RateLimiter`][RateLimiter] and [`@Bulkhead`][Bulkhead] |
| Proxy | Spring AOP: [`@Transactional`][Transactional], [`@Async`][Async], [`@Cacheable`][Cacheable], [`@Secured`][Secured]; the client that OpenFeign generates from an interface is a remote proxy |
| Chain of Responsibility | the Spring Security filter chain, Spring Cloud Gateway filters, the servlet [`Filter`][Filter] chain |
| Observer | [`ApplicationEvent`][ApplicationEvent] with [`@EventListener`][EventListener] or [`ApplicationListener`][ApplicationListener]; Spring Cloud Bus between instances |
| State | Spring Statemachine, whose open-source line has ended (as of 2026) |
| Strategy | [`@ConditionalOnProperty`][ConditionalOnProperty] and [`@Profile`][Profile] at startup; an injected `List` of implementations at runtime; Spring Security's authentication providers |
| Template Method | `OncePerRequestFilter`; with callbacks: `JdbcTemplate`, [`RestTemplate`][RestTemplate], [`TransactionTemplate`][TransactionTemplate], [`JmsTemplate`][JmsTemplate] |

<!-- Library classes mentioned above, linked to their source at the versions this project builds with. -->

[AmqpTemplate]: https://github.com/spring-projects/spring-amqp/blob/v4.1.1/spring-amqp/src/main/java/org/springframework/amqp/core/AmqpTemplate.java
[ApplicationContext]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-context/src/main/java/org/springframework/context/ApplicationContext.java
[ApplicationEvent]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-context/src/main/java/org/springframework/context/ApplicationEvent.java
[ApplicationListener]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-context/src/main/java/org/springframework/context/ApplicationListener.java
[Async]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-context/src/main/java/org/springframework/scheduling/annotation/Async.java
[AuthenticationManagerBuilder]: https://github.com/spring-projects/spring-security/blob/7.1.1/config/src/main/java/org/springframework/security/config/annotation/authentication/builders/AuthenticationManagerBuilder.java
[Autowired]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-beans/src/main/java/org/springframework/beans/factory/annotation/Autowired.java
[Bean]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-context/src/main/java/org/springframework/context/annotation/Bean.java
[BeanFactory]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-beans/src/main/java/org/springframework/beans/factory/BeanFactory.java
[Bulkhead]: https://github.com/resilience4j/resilience4j/blob/v2.3.0/resilience4j-annotations/src/main/java/io/github/resilience4j/bulkhead/annotation/Bulkhead.java
[Cacheable]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-context/src/main/java/org/springframework/cache/annotation/Cacheable.java
[CircuitBreaker]: https://github.com/resilience4j/resilience4j/blob/v2.3.0/resilience4j-annotations/src/main/java/io/github/resilience4j/circuitbreaker/annotation/CircuitBreaker.java
[Cloneable]: https://github.com/openjdk/jdk/blob/jdk-27-ga/src/java.base/share/classes/java/lang/Cloneable.java
[CloneNotSupportedException]: https://github.com/openjdk/jdk/blob/jdk-27-ga/src/java.base/share/classes/java/lang/CloneNotSupportedException.java
[Component]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-context/src/main/java/org/springframework/stereotype/Component.java
[CompositePropertySource]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-core/src/main/java/org/springframework/core/env/CompositePropertySource.java
[ConditionalOnProperty]: https://github.com/spring-projects/spring-boot/blob/v4.1.1/core/spring-boot-autoconfigure/src/main/java/org/springframework/boot/autoconfigure/condition/ConditionalOnProperty.java
[Environment]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-core/src/main/java/org/springframework/core/env/Environment.java
[EventListener]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-context/src/main/java/org/springframework/context/event/EventListener.java
[Filter]: https://github.com/apache/tomcat/blob/11.0.24/java/jakarta/servlet/Filter.java
[IllegalArgumentException]: https://github.com/openjdk/jdk/blob/jdk-27-ga/src/java.base/share/classes/java/lang/IllegalArgumentException.java
[Iterable]: https://github.com/openjdk/jdk/blob/jdk-27-ga/src/java.base/share/classes/java/lang/Iterable.java
[JdbcTemplate]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-jdbc/src/main/java/org/springframework/jdbc/core/JdbcTemplate.java
[JmsTemplate]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-jms/src/main/java/org/springframework/jms/core/JmsTemplate.java
[KafkaTemplate]: https://github.com/spring-projects/spring-kafka/blob/v4.1.1/spring-kafka/src/main/java/org/springframework/kafka/core/KafkaTemplate.java
[MongoTemplate]: https://github.com/spring-projects/spring-data-mongodb/blob/5.1.1/spring-data-mongodb/src/main/java/org/springframework/data/mongodb/core/MongoTemplate.java
[Object]: https://github.com/openjdk/jdk/blob/jdk-27-ga/src/java.base/share/classes/java/lang/Object.java
[Profile]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-context/src/main/java/org/springframework/context/annotation/Profile.java
[PropertySource]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-core/src/main/java/org/springframework/core/env/PropertySource.java
[RateLimiter]: https://github.com/resilience4j/resilience4j/blob/v2.3.0/resilience4j-annotations/src/main/java/io/github/resilience4j/ratelimiter/annotation/RateLimiter.java
[RedisTemplate]: https://github.com/spring-projects/spring-data-redis/blob/4.1.1/src/main/java/org/springframework/data/redis/core/RedisTemplate.java
[RestClient]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-web/src/main/java/org/springframework/web/client/RestClient.java
[RestTemplate]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-web/src/main/java/org/springframework/web/client/RestTemplate.java
[RestTemplateBuilder]: https://github.com/spring-projects/spring-boot/blob/v4.1.1/module/spring-boot-restclient/src/main/java/org/springframework/boot/restclient/RestTemplateBuilder.java
[Retry]: https://github.com/resilience4j/resilience4j/blob/v2.3.0/resilience4j-annotations/src/main/java/io/github/resilience4j/retry/annotation/Retry.java
[Scope]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-context/src/main/java/org/springframework/context/annotation/Scope.java
[Secured]: https://github.com/spring-projects/spring-security/blob/7.1.1/core/src/main/java/org/springframework/security/access/annotation/Secured.java
[Serializable]: https://github.com/openjdk/jdk/blob/jdk-27-ga/src/java.base/share/classes/java/io/Serializable.java
[SpringApplicationBuilder]: https://github.com/spring-projects/spring-boot/blob/v4.1.1/core/spring-boot/src/main/java/org/springframework/boot/builder/SpringApplicationBuilder.java
[Transactional]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-tx/src/main/java/org/springframework/transaction/annotation/Transactional.java
[TransactionTemplate]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-tx/src/main/java/org/springframework/transaction/support/TransactionTemplate.java
[UriComponentsBuilder]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-web/src/main/java/org/springframework/web/util/UriComponentsBuilder.java
[WebClient]: https://github.com/spring-projects/spring-framework/blob/v7.0.9/spring-webflux/src/main/java/org/springframework/web/reactive/function/client/WebClient.java
