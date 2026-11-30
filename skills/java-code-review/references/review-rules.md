# Review rules

## Process

1. Read every file in scope in full, not only the diff hunks. If the PR isn't checked out,
   review from the diff only. Open collaborators (callers, interfaces, entities, config) when
   a finding depends on them.
2. Go through the checklists. A checklist line is a prompt to look, not a finding. Report only
   what the code shows.
3. With a diff, tag each finding `[new]` or `[pre-existing]`. Untracked files don't appear in
   the diff; they are entirely new, so review them in full and tag their findings `[new]`.
   Report pre-existing issues only when they are Critical or Major.
4. Apply version-tagged items, e.g. "(Java 16+)" or "(Boot 3.2+)", only when the baseline
   confirms that version. If the version is unknown, skip them. Never suggest an API the
   project's versions don't have.
5. Before finishing, re-check each finding: the quoted code is at the cited line and the
   problem holds in context.

## What not to report

- Formatting, import order, unused imports, or brace style. A formatter handles those.
- A style convention (naming, layout, idioms) the codebase follows consistently. Checklist
  items about bugs, design, and security still apply even when a pattern is used everywhere.
- Speculative problems that depend on code you haven't seen. Read that code, or leave the finding out.
- Extra abstraction, interfaces, or patterns for a single current use (YAGNI).
- Code that only looks similar but changes for different reasons. Suggest extracting shared
  code only from the third real copy on.
- Several findings for one root cause. Report it once and list the other locations.

## Severities

Checklist brackets give the usual severity: **[C]** Critical, **[M]** Major, **[m]** Minor.
Adjust each to the actual impact. Use **Nit** for optional polish. When unsure between two
levels, pick the lower.

| Severity | Meaning |
|---|---|
| **Critical** | Wrong behavior, data loss or corruption, a security hole, or a production outage risk |
| **Major** | Likely bugs, serious performance problems, or design that blocks change |
| **Minor** | A maintainability or clarity problem with a clear, cheap fix |
| **Nit** | Optional polish |

## Report format

Return exactly this structure in Markdown. Leave out empty severity sections.

~~~markdown
## Java code review: <scope in a few words>

**Baseline:** Java <v> · Spring Boot <v> · <key starters>
**Verdict:** <Approve | Approve with suggestions | Changes requested> (<n> critical, <n> major, <n> minor, <n> nit)

### Critical
1. **<Short title>** [new|pre-existing] · `<path/File.java:line>`
   ```java
   <the offending line or lines, max 5>
   ```
   **Why:** <one or two sentences on the concrete consequence>
   **Fix:** <concrete change; a short snippet if it helps>

### Major
...

### Minor
...

### Nit
...

### Done well
- <one to three specific things worth keeping, optional>

### Suggested checks
- <commands or tests the user should run to confirm; optional>
~~~

Leave out the `[new|pre-existing]` tag when there is no diff.

**Verdict:** any Critical, or any Major not tagged `[pre-existing]`, means **Changes
requested**. Otherwise use **Approve with suggestions**, or **Approve** when nothing is
above Nit.
