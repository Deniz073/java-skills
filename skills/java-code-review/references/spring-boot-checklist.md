# Spring Boot checklist

Things to look for. Severity legend and reporting rules are in review-rules.md.

## Contents
1. Beans and dependency injection
2. Layering
3. Transactions and proxies
4. JPA and Hibernate
5. REST, validation, and errors
6. Configuration
7. Security
8. HTTP clients, async, and reactive
9. Tests
10. Version-specific

## 1. Beans and dependency injection
- [C] Request- or user-specific state in fields of singleton beans (`@Service`, `@Component`, `@RestController`).
- [M] Circular dependencies, or `@Lazy`/setter injection used to hide one.
- [M] `ApplicationContext.getBean(...)` used as a service locator in business code.
- [m] Field injection (`@Autowired` on fields) instead of constructor injection.
- [m] More than about 5 to 7 constructor dependencies, a sign of too many responsibilities.
- [M] Sealed types on beans that get proxied (`@Transactional`, `@Async`, `@Cacheable`, and so on). JDK dynamic proxies can't implement a sealed interface, and CGLIB can't subclass a `final` class, which includes records and `final` permitted subclasses. Seal data types, not beans.

## 2. Layering
- [M] Business logic in controllers, or controllers calling repositories directly for non-trivial work.
- [M] Service or domain code depending on web types (`HttpServletRequest`, `ResponseEntity`, request DTOs).
- [m] Package-by-layer sprawl where package-by-feature would allow package-private visibility.

## 3. Transactions and proxies
These also apply to `@Async`, `@Cacheable`, `@Retryable`, and other proxy-based annotations.
- [C] Self-invocation: a call from inside the same class bypasses the proxy, so the annotation does nothing.
- [C] `@Transactional` on a `private` method, or on a non-public method behind an interface-based (JDK) proxy. It has no effect.
- [C] Rollback expected on a checked exception. By default only unchecked exceptions and `Error` roll back, unless `rollbackFor` is set, or `@EnableTransactionManagement(rollbackOn = ALL_EXCEPTIONS)` (Spring 6.2+).
- [C] A caught exception inside a `@Transactional` method that lets partial work commit. Or an inner `REQUIRED` call that already marked the transaction rollback-only (`UnexpectedRollbackException`).
- [M] Multi-step writes that must be atomic, with no transaction boundary.
- [M] Remote calls, messaging, or long computation inside a database transaction.
- [M] `@Transactional` on controllers instead of the service layer.
- [m] Read paths that could be `@Transactional(readOnly = true)`. `REQUIRES_NEW` without a clear reason.

## 4. JPA and Hibernate
- [M] N+1 queries: lazy associations accessed in loops or in mapping code.
- [M] `FetchType.EAGER` on collections, or the default eager `@ManyToOne`/`@OneToOne` pulling large graphs.
- [M] Open-in-view left at its default (enabled in web apps), so lazy loading runs during JSON rendering.
- [M] `findAll()` or other unbounded queries on tables that grow.
- [M] Fetch join on a collection combined with pagination (Hibernate paginates in memory).
- [M] Entity `equals`/`hashCode` over all fields, on a generated id without null handling, or from Lombok `@Data`/`@EqualsAndHashCode`. `@Data`/`@ToString` on bidirectional associations recurses infinitely.
- [M] `CascadeType.ALL`/`REMOVE` on `@ManyToMany`, or on associations to shared entities. Children saved without a cascade or explicit save.
- [M] Bidirectional associations updated on one side only.
- [M] `spring.jpa.hibernate.ddl-auto=update`/`create` outside local profiles, instead of Flyway or Liquibase.
- [M] Bulk `@Modifying` queries that leave stale entities in the persistence context.
- [m] Whole entities loaded to read a few fields, where a projection would do.
- [M] Records as entities, or a sealed entity hierarchy with `final` subclasses. Entities must be non-`final` classes, so permitted entity subclasses need to be `non-sealed`. Records work as `@Embeddable` types.

## 5. REST, validation, and errors
- [M] JPA entities used as request or response bodies. They leak the schema, allow mass assignment of privileged fields, and trigger lazy loading.
- [M] `@RequestBody` without `@Valid`/`@Validated`, or external input without constraints.
- [M] Wrong status codes: `200` for creation instead of `201` with `Location`, `200` with an error body, or `500` for client errors. A success response returned after a failure was swallowed.
- [M] Collection endpoints without pagination or a maximum page size.
- [M] Exceptions handled per controller instead of a central `@RestControllerAdvice`. Error bodies that leak stack traces, SQL, or class names.
- [m] Inconsistent error format. Spring 6+ has RFC 9457 `ProblemDetail`.
- [m] `ResponseEntity<?>` or `Object` return types that hide the contract.

## 6. Configuration
- [C] Secrets in `application*.yml`/`.properties` or in code.
- [M] Many scattered `@Value` fields for one concern instead of a `@ConfigurationProperties` class with `@Validated`.
- [M] Environment-specific URLs, hosts, or flags hard-coded instead of configured.
- [m] Profile names checked in business code instead of profile-specific beans or properties.

## 7. Security
Apply when `spring-boot-starter-security` is present or auth is handled by hand.
- [C] `permitAll()` or broad matchers exposing protected endpoints. Matcher order that lets a broad rule shadow a stricter one.
- [C] CSRF disabled for browser or session-based apps. Disabling it is fine for stateless token APIs.
- [C] Passwords stored or compared without a `PasswordEncoder`.
- [C] Missing ownership or method-level checks (`@PreAuthorize`) on sensitive operations (IDOR).
- [M] CORS allowing `*` origins together with credentials.
- [M] Actuator web exposure widened (`management.endpoints.web.exposure.include=*`; the default is `health` only) without securing the endpoints.

## 8. HTTP clients, async, and reactive
- [M] HTTP clients without connect and read timeouts.
- [M] Clients created with `new` or a static factory in business code, instead of the auto-configured builder beans, which lose shared config, metrics, and tracing.
- [M] Retries on non-idempotent calls, or retries without backoff and a limit.
- [C] Blocking calls (JDBC, blocking HTTP, `Thread.sleep`, `.block()`) inside WebFlux/Reactor pipelines.
- [M] `@Async` methods returning `void` whose failure the caller must react to. Exceptions are only logged by default; return `CompletableFuture`.
- [m] Custom thread pools without bounded queues or thread names.
- [M] Personal data, tokens, or full request bodies in logs.

## 9. Tests
- [M] Repository tests on H2 when production uses another database with dialect-specific SQL. Prefer Testcontainers.
- [m] `@SpringBootTest` for logic that a unit test or a slice (`@WebMvcTest`, `@DataJpaTest`, `@JsonTest`) covers.
- [m] Routine `@DirtiesContext`, or many different mock-bean combinations, each forcing a new application context.
- [m] Controller tests that don't assert status codes, error bodies, and validation failures.

## 10. Version-specific
Apply only when the detected Spring Boot version matches.
- **Boot 2.x:** note the upgrade path. Boot 3 needs Java 17+ and moves Jakarta EE packages (`javax.persistence`, `.validation`, `.servlet`, `.annotation`, `.inject`) to `jakarta.*`. JDK packages such as `javax.sql` and `javax.crypto` stay.
- **Boot 3+:** a Jakarta EE `javax.*` import is a broken migration [C]. Security config uses a `SecurityFilterChain` bean; `WebSecurityConfigurerAdapter` no longer exists.
- **Boot 3.2+:** prefer `RestClient` over `RestTemplate` for new synchronous clients. `JdbcClient` is available for simple JDBC. Virtual threads via `spring.threads.virtual.enabled=true` on Java 21+.
- **Boot 3.4.x:** `@MockBean`/`@SpyBean` are deprecated; use `@MockitoBean`/`@MockitoSpyBean`.
- **Boot 4.0+** (Spring Framework 7, Spring Security 7, Hibernate 7, Jackson 3, Jakarta EE 11, still Java 17+):
  - `@MockBean`/`@SpyBean` are removed [C]. `@MockitoBean` can't be used in `@Configuration` classes.
  - `@SpringBootTest` no longer provides `MockMvc` or `TestRestTemplate` on its own; tests need `@AutoConfigureMockMvc` or `@AutoConfigureTestRestTemplate`.
  - Jackson 3 uses `tools.jackson.*` packages. The annotations stay in `com.fasterxml.jackson.annotation`. Mixing Jackson 2 `com.fasterxml.jackson.databind` code with the Jackson 3 mapper is a bug [M]. Customize the auto-configured `JsonMapper` with `JsonMapperBuilderCustomizer`, or replace it entirely with a `JsonMapper` bean; an `ObjectMapper` bean is not enough. `@JsonComponent` is now `@JacksonComponent`.
  - Spring Security 7 removed `.and()`, `authorizeRequests`, `AntPathRequestMatcher`, and `MvcRequestMatcher`. Use the lambda DSL, `authorizeHttpRequests`, and `PathPatternRequestMatcher`.
  - `@javax.annotation.Resource` and `@javax.inject.Inject` are no longer honored, so those fields stay null [C]. `ListenableFuture` is removed.
  - Nullability uses JSpecify (`org.jspecify.annotations.Nullable`); `org.springframework.lang` annotations are deprecated.
  - Built-in `@Retryable`/`@ConcurrencyLimit` (enabled with `@EnableResilientMethods`) replace the Spring Retry library, which Boot no longer manages.
  - Built-in API versioning (`spring.mvc.apiversion.*`) instead of hand-rolled version parsing. `@HttpExchange` interface clients instead of hand-written client classes.
  - `spring-boot-starter-web` is deprecated for `spring-boot-starter-webmvc` [m]. Flyway and Liquibase need `spring-boot-starter-flyway`/`-liquibase`. JUnit 4 support (`SpringRunner`) is deprecated.
- **Boot 4.2+** (Spring Framework 7.1): `RestTemplate` and `TestRestTemplate` are deprecated. Use `RestClient` and `RestTestClient` [m]. `server.forward-headers-strategy` is deprecated for `server.request.header.forwarded.strategy`.
