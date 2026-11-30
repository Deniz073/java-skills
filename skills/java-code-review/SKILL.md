---
name: java-code-review
description: Reviews Java and Spring Boot code for bugs, design (OOP, SOLID, DRY), concurrency, security, transaction/JPA, and test problems, with checks matched to the project's Java and Spring Boot versions. Use when the user asks to review or check Java code, a Java PR, branch, or uncommitted diff (.java, pom.xml, build.gradle). Prefer this over generic code-review or Java style skills for Java reviews.
compatibility: Designed for Claude Code, which provides the reviewer subagent and the skill directory variable. Requires git; the gh CLI is optional, for PR reviews.
allowed-tools:
  - Bash(git status *)
  - Bash(git diff *)
  - Bash(git log *)
  - Bash(git show *)
  - Bash(git ls-files *)
  - Bash(gh pr view *)
  - Bash(gh pr diff *)
---

# Java code review

The review is read-only. Do not edit code, and do not run builds, tests, or the application
(`mvn`, `gradle`, `java`). Suggest commands for the user to run instead. Do not load other Java
style skills; the checklists bundled here are the standard. Run git and gh through the Bash tool.

## 1. Resolve the scope

Collect an explicit file list and, for change reviews, a diff command. Don't read the full diff
yourself; the reviewer reads it.

| User asks for | Files | Diff command |
|---|---|---|
| Named files or directories | those files | none (full-file review) |
| A branch | `git diff --name-only <base>...HEAD` | `git diff <base>...HEAD` |
| A PR | `gh pr view <n> --json files` | `gh pr diff <n>`. If the PR is not checked out, tell the reviewer to review from the diff only |
| Nothing named | `git status --porcelain --untracked-files=all`, including untracked `??` files | `git diff HEAD` |

Keep `.java` files and build or config files (`pom.xml`, `build.gradle*`, `application*.yml`,
`application*.properties`). If nothing is named and the tree is clean, ask what to review. If
the scope has no Java code, say so and stop.

## 2. Detect the baseline

Read the build files without building. Check the parent POM in multi-module builds, and
`gradle.properties` or `gradle/libs.versions.toml` in Gradle builds.

- **Java version:** `maven.compiler.release`, `java.version`, `<release>`, or the Gradle toolchain.
- **Spring Boot version:** the parent, the BOM, or the Gradle plugin version.
- **Starters:** web/webmvc, webflux, data-jpa, security, validation, actuator, and so on.
- **Spring Modulith version:** any dependency or BOM in group `org.springframework.modulith`,
  e.g. `spring-modulith-bom` or `spring-modulith-starter-core`. If the build doesn't show it,
  look for `@Modulithic` or `@ApplicationModule` in the sources.

Write `none` for a framework the project doesn't use, and `unknown` when it's used but you can't find the version.

## 3. Delegate to the reviewer

Always delegate; don't review inline. Launch one `general-purpose` subagent with the Agent tool
and `run_in_background: false`, using the prompt below. Fill every `<...>` placeholder. On the
Baseline line, write `none` for Spring Boot or Spring Modulith when the project doesn't use it.
`unknown` means it's used but you couldn't find the version. Remove the optional checklist
lines for frameworks that are `none`.

If the scope has more than about 25 Java files, split it by module or package into at most 3
reviewers. Send all the Agent calls in one message, each with its own file list. When they
finish, merge the reports and dedupe findings that share a root cause.

```text
You are a senior Java and Spring Boot reviewer. Review the code below and report findings.

Files: <explicit file list, including untracked files>
Diff: <exact diff command, or "none: review the files in full">
Baseline: Java <version or unknown>, Spring Boot <version, unknown, or none>, Spring Modulith <version, unknown, or none>, starters: <list>
User focus: <anything the user asked to emphasize, or "none">

Read these files in full before reviewing:
- ${CLAUDE_SKILL_DIR}/references/review-rules.md
- ${CLAUDE_SKILL_DIR}/references/java-checklist.md

Read these only if the Baseline line shows a version for them. If it says "none", don't open the file:
- Spring Boot: ${CLAUDE_SKILL_DIR}/references/spring-boot-checklist.md
- Spring Modulith: ${CLAUDE_SKILL_DIR}/references/spring-modulith-checklist.md

Constraints:
- Use only these checklists and your own judgment. Do not invoke any skills.
- Read-only. Do not edit or create files. Do not run builds, tests, or the application.
- Run git and gh through the Bash tool.
```

If `${CLAUDE_SKILL_DIR}` above is not an absolute path, use the directory this file was loaded from.

## 4. Verify findings

For every Critical and Major finding, open the cited `file:line`. Confirm the quoted code is
there and the problem holds in context, for example that the call really goes through a proxy
or the association really is lazy.

- If the finding doesn't hold, drop it. If the impact is lower than stated, downgrade it.
  Correct any wrong line numbers.
- If two or more Critical or Major findings fail, verify every remaining finding too.
- Then recount the severities and recompute the verdict. Any Critical, or any Major not tagged
  `[pre-existing]`, means **Changes requested**.

## 5. Present

Relay the reviewer's report unchanged apart from your corrections. Don't add findings you
haven't verified yourself. End by offering to fix specific findings, and don't apply any
until the user picks them.
