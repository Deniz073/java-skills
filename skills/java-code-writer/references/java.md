# Writing Java

Use a feature only when the baseline has it. Tags such as "(21+)" give the minimum Java version.

Sections: Modern Java · Types and state · Nulls and Optional · Exceptions · Collections and
streams · Concurrency · Resources and I/O · Design · Security · Tests

## Modern Java
- Use these where they fit: `var` for obvious types (10+), switch expressions (14+), text blocks (15+), `instanceof` patterns (16+).
- **Records (16+)** for DTOs, value objects, events, and query results. Validate in the compact constructor.
- **Sealed interfaces with records (17+)** for a closed set of variants. Consume them with pattern-matching `switch` and record patterns (21+), exhaustive and without `default`, so the compiler reports a missing case. Enum `switch` expressions also get no `default`.
- **Sequenced collections (21+):** `getFirst()`/`getLast()`.
- **Unnamed variables (22+):** `_` for unused lambda parameters, catch parameters, and pattern components.
- **Markdown doc comments (23+):** `///` when the project has no other Javadoc convention.
- **Stream gatherers (24+):** `Stream.gather(...)` for stateful steps such as windowing, instead of mutating outside state.
- **Flexible constructor bodies (25+):** validate or prepare arguments before `super(...)`/`this(...)`.
- **Scoped values (25+):** `ScopedValue` instead of `ThreadLocal` for your own context passed down a call, especially with virtual threads. Don't replace framework context such as Spring's `SecurityContextHolder` or the logging MDC.
- **Module imports and compact source files (25+)** suit scripts and prototypes. Use single-type imports in application code.
- **Reflection:** don't mutate `final` fields through reflection; it's restricted from 26 (JEP 500). `HttpClient` supports HTTP/3 from 26.
- No preview features (structured concurrency, lazy constants, primitive patterns) unless the build already enables `--enable-preview`.

## Types and state
- Fields `final` by default. Don't expose mutable internals; copy with `List.copyOf` (10+).
- Money and exact decimals in `BigDecimal`, compared with `compareTo`. Time in `java.time`: store `Instant`, and inject a `Clock` where tests need to control "now".
- Small value types for ids and amounts that are easy to mix up: `record OrderId(UUID value)`.
- Case conversion of identifiers with `Locale.ROOT`.
- **Type modelling:**
  - A fixed set of values with behavior: an enum with per-constant fields or methods, instead of a `switch` repeated in several places.
  - Behavior chosen by a config value: a strategy interface with one implementation per option.
  - Composition over inheritance. An abstract base class only when subclasses share state and invariants.
- `equals` and `hashCode` together (records do this). Comparators via `Comparator.comparing`, never `a - b`.

## Nulls and Optional
- Return `Optional` for a single result that may be absent. Return empty collections, never `null`.
- No `Optional` fields, parameters, or collection elements. Consume with `map`/`orElseThrow`/`orElseGet`, not `isPresent()` plus `get()`.
- Reject `null` at public boundaries with `Objects.requireNonNull(value, "name")`.

## Exceptions
- Throw specific unchecked exceptions whose messages carry the identifying context (ids, inputs), never secrets.
- Keep the cause when wrapping: `new OrderFailedException("order " + id, e)`.
- Catch only what you handle. Never leave a `catch` empty. Log once, at the boundary that handles the error, never log-and-rethrow.
- On `InterruptedException`, restore the flag with `Thread.currentThread().interrupt()` or rethrow.

## Collections and streams
- `List.of`/`Set.of`/`Map.of` for fixed data. `Stream.toList()` (16+) when an unmodifiable result is fine.
- Lambdas are one expression or a method reference, and they don't mutate outside state. Use a loop when it reads better.
- `anyMatch`/`noneMatch` for existence. `toMap` with a merge function when keys can repeat. `Set`/`Map` for lookups.
- `parallelStream()` only for measured, CPU-heavy, stateless work.

## Concurrency
- Prefer immutable objects and `java.util.concurrent` types over `synchronized` and shared mutable state.
- **Virtual threads (21+)** for blocking I/O: `Executors.newVirtualThreadPerTaskExecutor()` in try-with-resources (`ExecutorService` is `AutoCloseable` from 19).
- On 21–23 with virtual threads, guard blocking I/O with `ReentrantLock`, not `synchronized`.
- Timeouts on every blocking wait: `future.get(timeout, unit)`, `orTimeout(...)`.
- Handle exceptions in every `CompletableFuture` chain.

## Resources and I/O
- try-with-resources for every `AutoCloseable`, including `Files.lines(...)`.
- Stream large files and responses instead of loading them whole.
- `HttpClient` with `connectTimeout` and a per-request `timeout`.
- Below Java 18, pass an explicit charset.

## Design
- One responsibility per class, named for what it does.
- Collaborators come in through the constructor. Package-private by default.
- Guard clauses, at most about 4 parameters, no boolean flag parameters, named constants.
- Logging through the project's facade (SLF4J in Spring Boot) with `{}` placeholders and the exception as the last argument.

## Security
- Parameterized queries only. Never concatenate input into SQL, JPQL, shell, or LDAP.
- No Java serialization of untrusted data. No polymorphic JSON typing on external input.
- No secrets in code. `SecureRandom` for tokens.
- Normalize user-supplied paths and check them against a base directory.
- Records print every component in `toString()`. Override it for records that hold secrets or personal data.

## Tests
- JUnit Jupiter with AssertJ. One behavior per test, with exact expected values (`isEqualTo`, `containsExactly`).
- `@ParameterizedTest` for variations of the same behavior. Name tests after behavior: `rejectsOrderWithoutLines()`.
- No sleeps, wall-clock time, or real network in unit tests. Inject a `Clock`. Mock only collaborators you own.
