# Writing Spring Boot code

Targets Spring Boot 4 (Spring Framework 7, Spring Security 7, Jackson 3, Hibernate 7). Tags
such as "(Boot 3.2+)" give the minimum version. On Boot 3, follow "Boot 3 fallbacks" at the end.

Sections: Structure and beans · Configuration · Web and errors · JSON · Data and transactions ·
HTTP clients · Resilience and async · Security · Null safety · Tests · Boot 3 fallbacks

## Structure and beans
- Package by feature. Thin `@RestController` → `@Service` → repository.
- Constructor injection with `final` fields. No request or user state in singleton beans.
- Keep proxied beans (`@Transactional`, `@Async`, `@Cacheable`, `@Retryable`) non-sealed and non-final. JDK proxies can't implement sealed interfaces, and CGLIB can't subclass `final` classes. Seal data types, not beans.
- When adding dependencies on Boot 4, use the new starter names: `spring-boot-starter-webmvc` (not `-web`), `spring-boot-starter-restclient`, `spring-boot-starter-flyway`/`-liquibase`, and test starters named `spring-boot-starter-<tech>-test`.

## Configuration
- Group settings in a validated `@ConfigurationProperties` record, registered with `@ConfigurationPropertiesScan` or `@EnableConfigurationProperties`, instead of scattered `@Value` fields:

  ```java
  @Validated
  @ConfigurationProperties("payment.gateway")
  public record PaymentGatewayProperties(@NotNull URI baseUrl, @DefaultValue("5s") Duration timeout) {}
  ```
- Secrets come from the environment or a secret store, never from `application*.yml`.
- Expose only the actuator endpoints that are needed. The default web exposure is `health` only.
- Use Flyway or Liquibase for schema changes, never `ddl-auto=update`.

## Web and errors
- Request and response bodies are records. Never expose entities. Validate with `@Valid @RequestBody`.
- `201 Created` with a `Location` header for creation. `4xx` for client errors.
- Paginate collection endpoints and cap the page size.
- Handle errors in one `@RestControllerAdvice` that returns RFC 9457 `ProblemDetail`. Set `spring.mvc.problemdetails.enabled=true` so built-in exceptions use the same format.
- No CORS `*` origins together with credentials.
- **API versioning (Boot 4+):** use `@GetMapping(version = "1.1")` (or `"1.2+"` for that version and later). Pick the strategy in `WebMvcConfigurer#configureApiVersioning`, e.g. `configurer.useRequestHeader("API-Version")`. Once versioning is on, requests without a version are rejected. When adding it to an existing API, set a default version or make the version optional.

## JSON
- **Boot 4+:** Jackson 3. Import `tools.jackson.*`; annotations stay in `com.fasterxml.jackson.annotation`. Never mix in Jackson 2 `com.fasterxml.jackson.databind` types.
- Customize the auto-configured `JsonMapper` with `JsonMapperBuilderCustomizer` or `JacksonModule` beans. Define your own `JsonMapper` bean only to replace it entirely.
- Write custom serializers in a `@JacksonComponent`, extending `ValueSerializer`/`ValueDeserializer`.

## Data and transactions
- **JPA entities:**
  - non-final classes with a protected no-argument constructor
  - `FetchType.LAZY` on `@ManyToOne`/`@OneToOne`
  - helper methods that set both sides of a bidirectional association
  - `equals`/`hashCode` on the id with null handling, or on a business key
  - no Lombok `@Data`, `@EqualsAndHashCode`, or `@ToString`
  - no cascade on `@ManyToMany`
- Records for `@Embeddable` types and projections, never for entities. On Boot 4, `@EntityScan` lives in `org.springframework.boot.persistence.autoconfigure`.
- **Avoid N+1:** fetch joins, `@EntityGraph`, or DTO projections for the associations you read.
- **Bound every query** with `Pageable` or a limit. Never combine a collection fetch join or `@EntityGraph` with `Pageable`, because Hibernate pages in memory. Page the ids first, then fetch, or use a projection.
- `@Modifying(clearAutomatically = true)` on bulk update and delete queries.
- Set `spring.jpa.open-in-view=false` in new projects.
- `JdbcClient` (Boot 3.2+) for plain SQL mapped to records.
- **Transactions:**
  - `@Transactional` on public service methods called from other beans, never on private methods or through self-invocation
  - `readOnly = true` for queries, `rollbackFor` when a checked exception must roll back
  - don't catch exceptions inside a transaction in a way that lets partial work commit
  - no remote calls or long work inside a transaction

## HTTP clients
- Write clients as `@HttpExchange` interfaces. **Boot 4+:** register them with `@ImportHttpServices` and configure each group in properties:

  ```java
  public interface StockClient {
      @GetExchange("/stock/{sku}")
      StockLevel stockFor(@PathVariable String sku);
  }

  @Configuration(proxyBeanMethods = false)
  @ImportHttpServices(group = "stock", types = StockClient.class)
  class HttpClientsConfig {}
  ```
  ```properties
  spring.http.serviceclient.stock.base-url=https://stock.example.com
  spring.http.serviceclient.stock.connect-timeout=2s
  spring.http.serviceclient.stock.read-timeout=5s
  ```
  Inject `StockClient` through the constructor.
- Otherwise, build a `RestClient` from the injected `RestClient.Builder` (Boot 3.2+).
- No `RestTemplate` in new code; it's deprecated for removal (Boot 4.2+). `WebClient` only in reactive applications.

## Resilience and async
- **Boot 4+:** retry idempotent operations with `@Retryable` and limit concurrency with `@ConcurrencyLimit`, both from `org.springframework.resilience.annotation`. Enable them with `@EnableResilientMethods`. `@Retryable` retries every exception by default, so always set `includes`:

  ```java
  @Retryable(includes = TransientDataAccessException.class, maxRetries = 3, multiplier = 2)
  ```
- **Virtual threads (Java 21+):** set `spring.threads.virtual.enabled=true` for blocking-I/O applications.
- `@Async` methods return `CompletableFuture` when the caller needs the result or the failure.

## Security
Write each `SecurityFilterChain` with the lambda DSL. Use one chain per security concern, each with a `securityMatcher` and `@Order` when there are several. End the rules with `.anyRequest().authenticated()` or `.denyAll()`:

```java
@Bean
SecurityFilterChain api(HttpSecurity http) throws Exception {
    http
        .authorizeHttpRequests(authorize -> authorize
            .requestMatchers("/actuator/health").permitAll()
            .requestMatchers("/admin/**").hasRole("ADMIN")
            .anyRequest().authenticated())
        .httpBasic(Customizer.withDefaults());
    return http.build();
}
```

- Security 7 removed `.and()`, `authorizeRequests`, `AntPathRequestMatcher`, and `MvcRequestMatcher`. Use string patterns, or `PathPatternRequestMatcher` for rules that span several servlets.
- `@EnableMethodSecurity` and `@PreAuthorize` for role and ownership checks on service methods. Method security is off by default.
- Keep CSRF on for browser or session apps. Disable it only for stateless token APIs.
- Hash passwords with a `PasswordEncoder`, e.g. `PasswordEncoderFactories.createDelegatingPasswordEncoder()`.

## Null safety
- **Boot 4+:** if the project uses JSpecify, put `@NullMarked` in `package-info.java` for new packages. Mark nullable types with `org.jspecify.annotations.Nullable` directly before the type (`private @Nullable String note;`). Don't use the deprecated `org.springframework.lang.Nullable`.

## Tests
- **Services:** plain unit tests without Spring.
- **Controllers:** `@WebMvcTest` with an injected `MockMvcTester` and `@MockitoBean` collaborators (Boot 3.4+; `@MockBean` is removed in Boot 4):

  ```java
  import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest; // Boot 4 package
  import org.springframework.test.context.bean.override.mockito.MockitoBean;
  import org.springframework.test.web.servlet.assertj.MockMvcTester;

  @WebMvcTest(OrderController.class)
  class OrderControllerTests {

      @Autowired
      MockMvcTester mvc;

      @MockitoBean
      OrderService orders;

      @Test
      void returnsNotFoundForUnknownOrder() {
          given(orders.find(any())).willReturn(Optional.empty());
          assertThat(mvc.get().uri("/orders/{id}", UUID.randomUUID())).hasStatus(HttpStatus.NOT_FOUND);
      }
  }
  ```
- **On Boot 4, test slices moved** to `org.springframework.boot.<tech>.test.autoconfigure` packages, provided by the `spring-boot-starter-<tech>-test` starters. Don't use the Boot 3 `org.springframework.boot.test.autoconfigure.*` imports.
- **Repositories:** test against the real database engine with Testcontainers and `@ServiceConnection` (`spring-boot-testcontainers`).
- **Full-application tests:** `@SpringBootTest`, plus `@AutoConfigureMockMvc` for `MockMvcTester` or `@AutoConfigureRestTestClient` for `RestTestClient` (Boot 4+). Don't use `TestRestTemplate`; it's deprecated (Boot 4.2+).

## Boot 3 fallbacks
- **HTTP interfaces:** create the client in a `@Bean` with `HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient)).build().createClient(StockClient.class)`.
- **Retries:** Spring Retry with an explicit version.
- **Flyway:** the `flyway-core` dependency.
- **Tests:** `MockMvcTester` (Boot 3.4+) or `TestRestTemplate` instead of `RestTestClient`. `@MockBean` before 3.4.
- **JSON:** Jackson 2 (`com.fasterxml.jackson.*`) with `Jackson2ObjectMapperBuilderCustomizer` and `@JsonComponent`.
- **API versioning:** there's no built-in support.
- **Null safety:** skip JSpecify unless the project already uses it.
