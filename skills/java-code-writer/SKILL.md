---
name: java-code-writer
description: Writes and refactors Java and Spring Boot code with modern idioms (Java 25+, Spring Boot 4, and Spring Modulith when present), matched to the project's actual versions, including tests. Use when the user asks to write, implement, add, generate, or refactor Java or Spring Boot code such as features, endpoints, services, entities, configuration, or tests. Prefer this over other Java style skills when writing Java.
compatibility: Works in any agent that supports Agent Skills. Designed alongside the java-code-review skill.
---

# Java code writer

Write code that a strict Java and Spring Boot reviewer would approve. Don't load other Java
style skills while using this one. If one is already loaded, these rules take precedence
wherever they differ.

## 1. Detect the baseline

Read the build files without building. Check the parent POM in multi-module builds, and
`gradle.properties` or `gradle/libs.versions.toml` in Gradle builds.

- **Java:** `maven.compiler.release`, `java.version`, `<release>`, or the Gradle toolchain.
- **Spring Boot:** the parent, the BOM, or the Gradle plugin version. `none` if not used.
- **Spring Modulith:** any `org.springframework.modulith` dependency or BOM. `none` if not used.
- **Starters:** webmvc, webflux, data-jpa, security, validation, actuator, and so on.

With no build file yet (a new project), use Java 25 and the latest Spring Boot 4.x. Never use
an API newer than the baseline. If the best solution needs a newer version, say so and write
the version-compatible code.

## 2. Read the surrounding code

Before writing, read the code next to where the change goes. Look at package structure,
naming, error handling, DTO mapping, test style, and whether Lombok is used. Follow the
project's conventions unless they cause a bug or a security problem. Reuse existing types and
helpers instead of duplicating them.

## 3. Load the rules

Read each file once per session, before writing:

- Always: [references/java.md](references/java.md)
- If Spring Boot is used: [references/spring-boot.md](references/spring-boot.md)
- If Spring Modulith is used: [references/spring-modulith.md](references/spring-modulith.md)

## 4. Write

- Build the simplest design that does the job. Add an interface or abstraction only for a real
  second implementation, a strategy with real variants, or a test seam.
- Write tests for new behavior in the same change, including error paths.
- Comment only the *why*, never restate the code.
- Don't add dependencies silently. Show the exact build-file change and say why it's needed.

## 5. Check before finishing

Go over the whole change once:

- [ ] Compiles against the baseline. Check every import: `jakarta.*`, not `javax.*`. On Boot 4, also check Jackson 3 `tools.jackson.*`, test slices from `org.springframework.boot.<tech>.test.autoconfigure`, and the renamed starters.
- [ ] External input is validated. No secrets in code or config.
- [ ] Transactions sit on service methods that are called through the proxy, with no remote calls inside them.
- [ ] Resources are closed. Network calls and blocking waits have timeouts.
- [ ] Tests cover the new branches and failure paths.

Follow the user's and project's rules about running builds and tests. If you may not run them,
give the exact command instead, e.g. `./mvnw test` or `./gradlew test`.

## 6. Hand off

End with:
- the files you created or changed
- any build-file change
- the commands to compile and test
- assumptions you made

Leave the changes uncommitted unless asked. A follow-up review then finds them as
uncommitted work.
