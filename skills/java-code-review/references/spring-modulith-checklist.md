# Spring Modulith checklist

Things to look for. Severity legend and reporting rules are in review-rules.md. Items tagged
with a version, e.g. "(2.0+)", apply only when the project's Spring Modulith version matches.

Before judging module boundaries, find out how modules are detected:
- By default, each direct sub-package of the `@SpringBootApplication` package is a module.
- `spring.modulith.detection-strategy=explicitly-annotated` limits modules to packages with
  `@ApplicationModule` (or jMolecules `@Module`) in `package-info.java`.
- `@Modulithic(additionalPackages = ...)` adds more root packages.
- Nested modules (1.3+) are sub-packages with their own `@ApplicationModule`.

## Module boundaries
- [M] A type in one module referencing a type in another module's sub-package. Sub-packages are internal; the compiler doesn't catch this, only `verify()` does. It's allowed only if the target module is `Type.OPEN` or the type is exposed through a `@NamedInterface`.
- [M] A dependency cycle between modules.
- [M] A dependency missing from the module's declared `allowedDependencies`. Syntax: `"order"` (the base package), `"order :: spi"` (one named interface), `"order :: *"` (all named interfaces), `"order :: **"` (both).
- [m] A module's base package (its API) exposing implementation types as `public`: entities, repositories, internal services. In a module without sub-packages, every public type is API.
- [m] `@ApplicationModule(type = Type.OPEN)` or a new `@NamedInterface` added just to silence a violation. The docs say open modules usually hint at "sub-optimal modularization".
- [M] No test calling `ApplicationModules.of(Application.class).verify()`, or violations filtered out of `detectViolations()` without a stated reason.

## Module interaction
- [M] A `@Transactional` method calling another module's beans directly to trigger that module's side effects. The docs make events the primary means of interaction between modules. Calls that only read data from another module's API are fine.
- [M] Plain `@EventListener` for cross-module side effects. It runs synchronously in the publisher's transaction, so a listener failure fails the publishing transaction.
- [C] `@Async @TransactionalEventListener` without the Event Publication Registry. If the listener fails, the event is lost.
- [M] A `@TransactionalEventListener` that writes data with no transaction of its own. It needs `@Transactional(propagation = REQUIRES_NEW)`. `@ApplicationModuleListener` is the shortcut for `@Async` + `@Transactional(REQUIRES_NEW)` + `@TransactionalEventListener`.
- [M] Events published where no transaction is active, while the listeners are transactional. Transactional listeners don't fire then unless `fallbackExecution = true`.
- [m] Events published before the aggregate's state change is complete.
- [m] Events carrying entities or mutable objects across modules instead of ids and immutable values.

## Event Publication Registry
- [M] Transactional or async cross-module listeners, but no registry starter (`spring-modulith-starter-jpa`, `-jdbc`, `-mongodb`, or `-neo4j`).
- [M] A registry with no way to retry incomplete publications. Neither `spring.modulith.events.republish-outstanding-events-on-restart` is set, nor are `IncompleteEventPublications` or `FailedEventPublications` (2.0+) used.
- [M] Listeners that aren't idempotent. A listener that did its work but failed before its publication was marked complete runs again when the event is resubmitted.
- [m] `spring.modulith.events.completion-mode` left at the default `UPDATE` with no purge of completed entries, so the table grows. Use `DELETE` or `ARCHIVE`, or clean up with `CompletedEventPublications`.
- [m] Failed publications with no monitoring or handling of the `FAILED` state (2.0+), or of the `ABANDONED` state and `AbandonPolicy` (2.2+).

## Event externalization
- [M] Direct Kafka, AMQP, or JMS sends inside a business transaction (dual write) instead of `@Externalized` events or an outbox. The outbox mode is `spring.modulith.events.externalization.mode=outbox` with the Namastack or JobRunr starter (2.1+).
- [M] `@Externalized` events with no broker artifact (`spring-modulith-events-kafka`, `-amqp`, `-jms`, `-messaging`). AMQP also needs Spring Rabbit added explicitly.
- [m] `@Externalized` event types outside the auto-configuration packages. By default only types inside them are externalized, unless an `EventExternalizationConfiguration` selects them.

## Tests
- [m] `@SpringBootTest` for a module-level integration test where `@ApplicationModuleTest` would start only that module. Modes: `STANDALONE` (the default), `DIRECT_DEPENDENCIES`, `ALL_DEPENDENCIES`.
- [m] `ALL_DEPENDENCIES` or real beans of other modules where mocking those beans with `@MockitoBean` keeps the test isolated, as the docs recommend.
- [m] Event flows tested with sleeps or polling instead of `Scenario` (`publish`/`stimulate`, `andWaitForEventOfType`, `andWaitForStateChange`), or event assertions done without `PublishedEvents`/`AssertablePublishedEvents`.
- [m] `Scenario` stimuli without `andCleanup(...)`. They run in their own transaction, and their database changes are never rolled back.
