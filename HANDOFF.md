# Handoff: setting up the Ralph loop for mortgage-tracker

Context for a fresh Claude session running inside the Ralph sandbox container. Read this fully before doing anything.

## Goal

The user is learning **loop engineering** using Geoffrey Huntley's Ralph technique (https://ghuntley.com/ralph/):
a bash loop that repeatedly runs `claude -p` with the same `PROMPT.md`. Each iteration has a fresh context, so all
memory lives in files (specs, plan, git history). The build and tests provide backpressure.

The project being built is **mortgage-tracker**, the user's personal learning project. What it does is not decided yet.

## Your job in this session

1. **Interview the user** about what mortgage-tracker should do. Ask follow-up questions until requirements are concrete.
   Also ask about code conventions (architecture style, error handling, testing style) rather than assuming.
2. Write **`specs/*.md`**: one file per topic. Each spec should be specific enough that a fresh-context agent can implement
   it without asking questions. The user will review and edit them.
3. Write **`fix_plan.md`**: a prioritised task list derived from comparing specs to the current code. Small, independently
   buildable items, most important first.
4. Write **`PROMPT.md`**: the instructions fed to every loop iteration (see "Ralph principles" below).
5. Write **`AGENT.md`**: how to build/test/run the project, and a place for the loop to record learnings about the build.

Do **not** write `loop.sh`. It lives in the sandbox image, outside the repo, and will be added separately.
The user's own `plan.md` is gitignored and personal. Don't read or use it; Ralph's files are separate.

## Ralph principles to encode in PROMPT.md

- **One task per iteration**: pick the most important item from `fix_plan.md`, implement it, stop.
- **Study before changing**: read the relevant `specs/` and search the code before implementing. Never assume something
  is unimplemented without searching.
- **Backpressure**: run `./gradlew build` before committing. If it fails, fix it. Never commit a failing build or
  delete/skip tests to make it pass.
- **Keep state in files**: update `fix_plan.md` (mark done, add discovered work/bugs), and add build learnings to `AGENT.md`.
- **Write tests** for every behaviour implemented, as described in the specs.
- **Git flow per iteration**: work on a `ralph/<short-name>` branch, commit, push, open a PR with `gh pr create`,
  wait for CI with `gh pr checks --watch`, merge with `gh pr merge --squash --delete-branch` only if green,
  then `git checkout master && git pull`.
- Keep PROMPT.md short and directive; it is read every iteration.

## Environment (the sandbox container)

- **Running as user `ralph`**: no sudo, no Linux capabilities. You cannot change the firewall or install system packages.
- **Workspace**: `/home/ralph/workspace`, a clone of `github.com/aconcan/mortgage-tracker` stored in a Docker volume.
  Nothing from the host machine is mounted.
- **Network**: default-deny egress firewall. Only reachable: Bedrock (eu-west-1), GitHub, Maven Central, the Gradle plugin
  portal and the Gradle distribution servers. Anything else (other websites, npm, pip, etc.) will fail. Design specs that
  need no other network access.
- **No Docker**: there is no Docker daemon or socket. Testcontainers, `docker compose` and the Gradle `dbReset` task will
  not work here (`dbReset` is for the user's host machine only).
- **Postgres 18 runs inside the container** on `localhost:5432`, database `app`, user `app`, password `app`
  (also exposed as `DB_URL`, `DB_USER`, `DB_PASSWORD`). The user has `CREATEDB`.
  Run `db-reset` (on PATH) to drop and recreate the database.
- Postgres data is lost when the container is recreated; the workspace and Gradle cache volumes persist.
- **Limits**: 5 GB memory, 4 CPUs.
- **Git**: pushing over HTTPS works via `GH_TOKEN` and `gh`. The token is a fine-grained PAT for this repo only, with
  Contents and Pull requests read/write and **no Workflows permission**, so changes under `.github/workflows/` cannot be
  pushed.

## Repo state

- **Stack**: Kotlin 2.3, Java 21, Gradle 9.7 (Kotlin DSL), Spring Boot 4.1 (webmvc, validation), jOOQ 3.21, Flyway 12.4,
  Arrow 2.2, Kotest 6.0, Spotless with ktlint. Package root: `mortgageTracker`, main class `MortgageTracker`.
- **Build chain** (`build.gradle.kts`): `flywayMigrate` → `jooqCodegen` → `compileKotlin`, so schema changes go:
  migration SQL → live DB → generated jOOQ classes → compiled Kotlin. A bad migration fails the build before tests run.
  - Migrations: `src/main/resources/db/migration/` (currently empty, Flyway `V<n>__<desc>.sql` naming).
  - jOOQ generates into package `mortgageTracker.jooq` from schema `public`, excluding `flyway_schema_history`.
  - DB connection for Flyway/jOOQ reads `DB_URL`/`DB_USER`/`DB_PASSWORD`.
- **Commands**: `./gradlew build` (spotless check + migrate + codegen + compile + tests), `./gradlew spotlessApply` (format).
- **Not done yet (deliberately deferred)**: the app has no Spring Boot jOOQ/Flyway starters and no `spring.datasource.*`
  settings, so the *running* app does not connect to the database. Only the Gradle build does. This will likely be one of
  the first fix_plan items (add `spring-boot-starter-jooq`, `spring-boot-starter-flyway`, datasource properties).
- **CI**: `.github/workflows/ci.yml` runs `./gradlew build` on PRs and pushes to `master` against a Postgres 18 service.
  The required check is named `test`. Do not try to modify CI.
- **Branch protection**: a ruleset on `master` requires PRs and a passing `test` check; enforcement depends on the user's
  GitHub plan upgrade. Always work via PRs regardless.

## How the user works

- Be succinct; use bullet points.
- When the user asks several questions, answer each one explicitly before doing any work.
- The user is learning: when they ask "why", explain from basics.
