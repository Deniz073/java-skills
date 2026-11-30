# Java skills

[![skills.sh](https://skills.sh/b/<your-user>/java-skills)](https://skills.sh/<your-user>/java-skills)

Two agent skills for Java and Spring Boot that are designed to work together:

| Skill | What it does |
|---|---|
| `java-code-writer` | Writes and refactors Java and Spring Boot code with modern idioms (Java 25+, Spring Boot 4, Spring Modulith when present), matched to the project's actual versions, including tests. |
| `java-code-review` | Reviews Java and Spring Boot code with a dedicated reviewer subagent: bugs, OOP/SOLID design, concurrency, security, transactions and JPA, Spring Modulith boundaries, and tests. Findings are verified before they're reported. |

Both skills read the Java, Spring Boot, and Spring Modulith versions from the build file and only use or suggest APIs those versions have.

## Install

Requires Node.js 22.20 or later.

```bash
# both skills, for Claude Code, available in all projects
npx skills add <your-user>/java-skills -a claude-code -g

# a single skill
npx skills add <your-user>/java-skills --skill java-code-review -a claude-code -g
```

Leave out `-g` to install into the current project only.

Update with:

```bash
npx skills check
npx skills update
```

## Usage

```text
Using the java-code-writer skill, add an endpoint that cancels an order,
and afterwards review it with java-code-review.
```

- The writer leaves its changes uncommitted.
- With no files named, the review covers the uncommitted changes, including new untracked files.
- You can also point the review at files, a branch, or a PR: "Review PR 42 with java-code-review."

## Requirements

- **java-code-review** is designed for Claude Code: it delegates the review to a subagent. It needs `git`; the `gh` CLI is optional, for PR reviews.
- **java-code-writer** works in any agent that supports Agent Skills.
- Neither skill runs builds or tests itself unless your agent setup allows it; both give you the commands to run.

## Repository layout

```
skills/
  java-code-review/    SKILL.md + references/ (review rules and checklists)
  java-code-writer/    SKILL.md + references/ (writing rules)
evals/
  java-code-review/    test scenarios and fixture projects (not installed)
```

## Evaluations

`evals/java-code-review/evals.json` holds test scenarios for the review skill:
- a Spring Boot project with planted bugs
- a clean class that should get no invented findings
- a prompt that should not trigger the skill

Run each query in a fresh agent session from the repository root, and compare the result with `expected_behavior`. Do it once with the skill installed and once without, to see what the skill adds.

## License

MIT, see [LICENSE](LICENSE).
