# Java checklist

Things to look for. Severity legend and reporting rules are in review-rules.md.

Sections: Correctness · Exceptions · Null handling and Optional · State and immutability ·
Equality and comparison · Collections and streams · Concurrency · Resources and I/O ·
Design (OOP and SOLID) · Type modelling · Simplicity · Security · Tests · Version-specific

## Correctness
- [C] `==` on `String` or boxed numbers.
- [C] `double`/`float` for money or exact decimals. `BigDecimal` compared with `equals` (scale-sensitive) or built with `new BigDecimal(double)`.
- [M] Integer overflow in size, id, or time arithmetic.
- [M] `Date`/`Calendar`, or zone-less `LocalDateTime` where an instant is meant. `now()` without an injectable `Clock` in logic that tests must control.
- [M] Case conversion of identifiers without `Locale.ROOT`. Below Java 18: `getBytes()`, `new String(bytes)`, or `FileReader` without an explicit charset (the default became UTF-8 in 18).
- [M] An enum `switch` statement that silently ignores constants added later. An enum `switch` expression with a `default` loses the compiler's exhaustiveness check (Java 14+).

## Exceptions
- [C] Empty `catch`, or a `catch` that logs and carries on as if the operation succeeded.
- [M] `catch (Exception e)` or `catch (Throwable t)` where the specific types are known.
- [M] Wrapping an exception without passing the cause.
- [M] Exceptions used for normal control flow.
- [M] `InterruptedException` swallowed without restoring the interrupt flag.
- [m] Log-and-rethrow, so the same failure is logged several times.
- [m] Raw `RuntimeException`/`Exception` thrown. Messages without identifying context, or with sensitive data.

## Null handling and Optional
- [M] Nullable returns that callers don't check. `null` returned for a collection or array.
- [M] `Optional.get()` without a guaranteed value.
- [m] `Optional` as a field, a parameter, or a collection element.
- [m] `isPresent()` followed by `get()`. `orElse(expensiveCall())` where the fallback should be lazy.
- [m] Public constructors or APIs that accept `null` where it must be rejected.

## State and immutability
- [M] Internal mutable collections or arrays exposed through getters.
- [M] Mutable `static` state.
- [m] Fields never reassigned after construction but not `final`. Mutable value or DTO classes where a record fits (Java 16+).
- [m] Mutable objects used as map keys or set elements.

## Equality and comparison
- [M] `equals` without `hashCode`, or the reverse. Either based on mutable fields of objects stored in hash collections.
- [M] A comparator inconsistent with `equals` in `TreeSet`/`TreeMap`. A subtraction comparator (`a - b`) that can overflow.

## Collections and streams
- [M] `List.contains` or nested loops for lookups on data that can grow, where a `Set`/`Map` belongs.
- [M] A collection modified while being iterated.
- [M] Stream lambdas that mutate external state (`forEach(list::add)`, counters).
- [M] `Collectors.toMap` without a merge function where keys can repeat. `groupingBy` where the key can be `null`.
- [M] `parallelStream()` without CPU-heavy stateless work, or with blocking I/O.
- [m] `count() > 0` or `collect(...).isEmpty()` used as an existence check. `sorted().findFirst()` used for a min or max.
- [m] Multi-statement lambdas, or a stream that a plain loop would make clearer.

## Concurrency
- [C] Shared mutable state used from several threads without synchronization. Check-then-act on a non-concurrent map. `SimpleDateFormat`, `HashMap`, or `StringBuilder` fields in shared objects.
- [M] An executor created per call and never shut down. Unbounded pools or queues.
- [M] `CompletableFuture` chains without exception handling. Blocking `get()`/`join()` without a timeout on request threads.
- [M] Locks held during I/O. Locks taken in different orders on different paths.
- [M] Java 21–23 with virtual threads enabled: `synchronized` around blocking I/O pins the carrier thread (fixed in Java 24).
- [m] `ThreadLocal` values not removed in pooled threads. On Java 25+, prefer `ScopedValue` for passing context to virtual threads.

## Resources and I/O
- [C] `AutoCloseable` resources not closed on every path.
- [M] Files or responses that can be large loaded fully into memory.
- [M] Network calls without connect and read timeouts.
- [m] `System.out` or `printStackTrace` instead of a logger. String concatenation in log calls. Exceptions logged without the exception object.

## Design (OOP and SOLID)
- [M] A class or method with several reasons to change (SRP). Very large classes and methods are a signal.
- [M] An `if`/`switch` on a type code that every new variant must edit (OCP). Fix with polymorphism, or a sealed type with an exhaustive `switch` (Java 21+).
- [M] Overrides that throw `UnsupportedOperationException` or weaken the parent's guarantees (LSP).
- [M] Business logic that creates its own dependencies with `new` (DIP), which blocks testing.
- [M] Inheritance used for code reuse without a real is-a relationship.
- [m] Domain invariants enforced outside the class that owns the data. This doesn't apply to JPA entities or DTOs.
- [m] Wide interfaces whose implementers leave methods empty (ISP).
- [m] Visibility wider than needed. Long `a.getB().getC()` chains. Raw `String`/`long` for ids or money that a small type would protect.

## Type modelling
Suggest these only where they remove real complexity. Skip them when there is a single
variant, or when the hierarchy is meant to stay open (plugins, implementations added by other
modules).
- [m] A class with a `type`/`kind` field plus fields that only some kinds use. Model each variant as a record implementing a sealed interface (Java 17+); an exhaustive `switch` over it needs Java 21+.
- [m] Outcomes encoded as flags or nullable fields (`success`, `error`, `value`). Use a sealed result type with `Success`/`Failure` variants.
- [m] `instanceof` chains ending in `else throw`. A sealed type with an exhaustive `switch` (Java 21+) makes the compiler report a missing case.
- [m] An interface with a fixed, known set of implementations that callers branch on. Seal it.
- [m] The same `switch` over an enum repeated in several places. Move the value or the behavior into the enum constants.
- [m] Sibling classes that repeat the same sequence of steps and differ in one or two of them. Use an abstract base class with a template method, or a strategy passed in through the constructor. Prefer the strategy unless the subclasses share state and invariants.
- [m] Behavior chosen by a config string or flag in `if`/`switch` blocks. Use a strategy interface with one implementation per option.

## Simplicity (DRY, KISS, YAGNI)
- [m] The same business rule in several places. Literals that must change together.
- [m] Unused parameters, hooks, or flags. Single-implementation interfaces with no stated reason.
- [m] Deep nesting where guard clauses would flatten it. Clever code. Dead or commented-out code.
- [m] Unclear names. More than about 4 parameters. Boolean flag parameters. Magic numbers.

## Security
- [C] SQL, JPQL, LDAP, or shell commands built by concatenating external input.
- [C] Secrets hard-coded or logged.
- [C] Untrusted data deserialized with Java serialization or polymorphic JSON typing.
- [M] File paths built from user input without normalization and a base-directory check.
- [M] `Random` used for tokens or ids that must be unguessable.
- [M] Sensitive data in logs, exception messages, or `toString`.

## Tests
- [M] New or changed logic without tests, especially branches and error paths.
- [M] Tests without meaningful assertions.
- [m] Tests that depend on order, wall-clock time, or the network. Copy-pasted tests that should be parameterized. Mocks of value objects or of the class under test.

## Version-specific
Suggest a newer feature only when the baseline has it and it clearly simplifies the code.
- Java 10+: `var` where the type is obvious. `List.copyOf` for defensive copies.
- Java 14+: switch expressions. Java 15+: text blocks.
- Java 16+: records, `instanceof` patterns, `Stream.toList()` where an unmodifiable result is fine.
- Java 17+: sealed types for closed hierarchies.
- Java 21+: pattern matching in `switch`, record patterns, virtual threads for blocking I/O, `getFirst()`/`getLast()` on sequenced collections.
- Java 22+: `_` for unused variables and catch parameters.
- Java 23+: Markdown doc comments (`///`) are available. Don't flag `/** */`.
- Java 24+: stream gatherers (`Stream.gather`) for stateful stream steps instead of external state.
- Java 25+: statements before `super(...)`/`this(...)` (flexible constructor bodies) for validating arguments. `ScopedValue`. Module imports in scripts and compact source files; don't flag single-type imports in application code.
- Java 26+: reflection that mutates `final` fields (some test utilities and mappers) is restricted (JEP 500) [m]. `HttpClient` supports HTTP/3.
- Don't suggest preview features (structured concurrency, lazy constants, primitive patterns) unless the build enables `--enable-preview`.
