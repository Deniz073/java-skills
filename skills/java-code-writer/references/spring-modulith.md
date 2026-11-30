# Writing Spring Modulith code

Tags such as "(2.0+)" give the minimum Spring Modulith version.

## Module structure
- Find out how modules are detected before adding code:
  - By default, each direct sub-package of the `@SpringBootApplication` package is a module.
  - `spring.modulith.detection-strategy=explicitly-annotated` limits modules to packages with `@ApplicationModule` in `package-info.java`.
  - `@Modulithic(additionalPackages = ...)` adds more root packages.
- A module's base package is its API. Put implementation types (entities, repositories, internal services) in sub-packages such as `order.internal`.
- Never reference another module's sub-packages. Expose what others need in the base package, or through a `@NamedInterface` on a dedicated package.
- Keep module dependencies acyclic. If the module declares `@ApplicationModule(allowedDependencies = ...)`, stay within it, or extend it deliberately and say so.
- Don't add `Type.OPEN` or a new `@NamedInterface` just to get around a boundary.
- Create a new module's package directly under the main package, with a `package-info.java` if the project declares modules explicitly.

## Interaction between modules
- Trigger another module's side effects by publishing an event, not by calling its beans. Calling another module's API only to read data is fine.
- Publish with `ApplicationEventPublisher` inside the transactional service method, after the state change is complete.
- Events are records in the publishing module's API package, carrying ids and immutable values, never entities.
- Listen in other modules with `@ApplicationModuleListener`. It's the shortcut for `@Async` + `@Transactional(propagation = REQUIRES_NEW)` + `@TransactionalEventListener`.
- Make listeners idempotent. A listener that did its work but failed before its publication was marked complete runs again when the event is resubmitted.

## Event Publication Registry
- With async or transactional listeners, the project needs a registry starter: `spring-modulith-starter-jpa`, `-jdbc`, `-mongodb`, or `-neo4j`. If it's missing, propose the one matching the persistence technology.
- Make sure incomplete publications get retried. Set `spring.modulith.events.republish-outstanding-events-on-restart=true`, or resubmit with `IncompleteEventPublications` or `FailedEventPublications` (2.0+).
- Purge completed publications: set `spring.modulith.events.completion-mode` to `DELETE` or `ARCHIVE`, or clean up with `CompletedEventPublications`.

## Externalizing events
- To send an event to a broker, annotate it with `@Externalized("target")`.
  - Add the matching artifact: `spring-modulith-events-kafka`, `-amqp`, `-jms`, or `-messaging`. AMQP also needs Spring Rabbit.
  - Keep the event type inside the auto-configuration packages, or select it with an `EventExternalizationConfiguration`.
- Never send to Kafka, AMQP, or JMS directly inside a business transaction.
- For an outbox (2.1+), set `spring.modulith.events.externalization.mode=outbox` and add `spring-modulith-starter-namastack` (relational databases only) or `spring-modulith-starter-jobrunr`.

## Tests
- Keep a test that calls `ApplicationModules.of(Application.class).verify()`.
- Write module integration tests with `@ApplicationModuleTest`. The default `STANDALONE` mode starts only that module. Mock other modules' beans with `@MockitoBean`.
- Test event flows with `Scenario` instead of sleeps:

  ```java
  @ApplicationModuleTest
  class OrderIntegrationTests {

      @Autowired
      OrderService orders;

      @Test
      void publishesOrderCompleted(Scenario scenario) {
          var orderId = UUID.randomUUID();
          scenario.stimulate(() -> orders.complete(orderId))
                  .andWaitForEventOfType(OrderCompleted.class)
                  .matching(event -> event.orderId().equals(orderId))
                  .toArrive();
      }
  }
  ```
- `Scenario` stimuli run in their own transaction and are never rolled back. Clean up with `andCleanup(...)`.
- For simple assertions on published events, inject `AssertablePublishedEvents` as a test method parameter.
