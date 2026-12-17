# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

A FusionAuth API client library for Java 25, **generated clean-room from `src/main/openapi.yaml`** (the official FusionAuth OpenAPI spec, API version 1.72.0). Almost nothing under `src/main/java` is hand-written — it is generated from the spec. Treat `src/main/openapi.yaml` as the source of truth and do not reference any external/prior FusionAuth client. See `README.md` for the consumer-facing overview.

## Build & test

Built with **Latte** (`project.latte`), not Maven/Gradle. Requires **Java 25** on the PATH. Targets run via the `latte` CLI from the repo root:

- `latte build` — compile + JAR (runs the annotation processor; no tests)
- `latte test` — the tests that need no server (depends on `build`)
- `latte test --test=ModelRoundTripTest` — run a single test class (the flag matches by class name)
- `latte functional` — every test that needs a FusionAuth server, on a throwaway one it starts and removes (see below)
- `latte clean` — remove `build/`
- `latte int` — local integration publish (depends on `test`)
- `latte release` — full release (depends on `clean` + `test` + `functional`, so it needs Docker)
- `latte idea` — regenerate the IntelliJ `.iml`

The library's only dependency is the compile-time `org.lattejava:json` annotation processor. Consumers depend solely on `org.lattejava:fusionauth` — there is no runtime JSON dependency (see below).

### No test depends on a server you start by hand

`latte test` runs only tests that need no server (the model round-trip tests). Everything that talks to FusionAuth is in the functional suite, which starts its own server. There is nothing to skip silently, so a green run means the tests ran. (Note: the TestNG plugin only discovers test classes whose names end in `Test`.)

`src/main/fusionauth/` holds a separate Docker Compose + kickstart stack on port 9014 for poking at FusionAuth by hand (`cd src/main/fusionauth && docker compose up -d fusionauth`). No build target starts, stops or uses it.

Both compose files (`src/main/fusionauth/` and `src/test/fusionauth/`) default the FusionAuth image to the spec's API version and set `pull_policy: always`, so starting either needs Docker Hub. `FUSIONAUTH_VERSION=<tag>` (e.g. `latest`) overrides the version. The 9014 stack keeps its database volume and FusionAuth migrates it forward on a newer version; run `docker compose down --volumes` before switching back to an older one.

### Functional suite

`latte functional` starts a throwaway FusionAuth from `src/test/fusionauth/` (port 9015, seeded by `kickstart/kickstart.json`), runs the TestNG group `functional`, checks every response against the spec with `responses.rb`, prints method coverage from `coverage.rb`, and removes the stack. `FUSIONAUTH_VERSION=latest` (or any tag) runs it against another release instead of the spec version. `FUSIONAUTH_FUNCTIONAL_KEEP=1` leaves it up; `src/test/fusionauth/run-one.sh <Class>` then runs one class without rebuilding. `latte test` excludes the group. The aim is one real call per client method: is the route right and is the answer reasonable.

The client in `BaseFunctionalTest` sends through `ResponseRecorder`, which writes every successful response to `build/functional-responses.tsv`. After the tests pass, `responses.rb` matches each one to its operation in the spec and fails the build on a value of the wrong JSON type, a key the spec does not declare, an enum value the spec does not list, or a body on an operation that declares none. It catches what a test does not assert on, since the client drops undeclared keys without an error. The report is in `build/functional-responses.txt`. Fix what it finds in the spec, the same as any other discrepancy.

The tests live in `src/test/java/org/lattejava/fusionauth/functional/tests/`. Rules for writing one:

- Extend `BaseFunctionalTest`. Call the client directly with its own builders, the way an application would. The harness only sets up and asserts: `fixtures.user()`, `fixtures.application()` and friends for data the test is not about, `expect(record)` (`hasValue`, `hasElement`, `hasNoElement`, `isEmpty`, `isNotEmpty`, `doesNotHaveValue`, `equalTo`) for what came back, and `expectError(() -> ...)` (`hasStatus`, `hasFieldError`, `hasGeneralError`) for a refusal.
- Call methods as `client.<method>(...)`. Coverage is counted from that text.
- Do not clean up; the server is discarded and every name and Id is unique (`unique("prefix")`). Two exceptions: restore any global setting in a `finally`, and delete any tenant you create and wait until it is gone, because while a second tenant exists the server refuses every call that carries no tenant Id.
- For about fifteen seconds after an application or tenant is deleted, the login and OAuth APIs work from stale data. `fixtures.application()` waits that out. Logins should name an application.
- A method that authenticates with a JWT takes it as its first argument (`encodedJWT`); `null` sends the API key.
- Wrap the first call to a licensed feature in `licensed(() -> ...)` so the test skips without a license.
- When a method cannot be called correctly, fix the spec (and note it in `docs/fusionauth-openapi-spec-discrepancies.md`) instead of working around it in the test.

## Architecture

Two layers, both generated from the spec:

1. **Domain models** — `org.lattejava.fusionauth.domain` (flat package, ~650 records + 96 enums + four sealed unions: `IdentityProviderField`, `BaseMessengerConfiguration`, `BaseConnectorConfiguration`, `MessageTemplate`). Each model is a `record` with a nested fluent `Builder` and instance/static `toJSON()` / `toJSONBytes()` / `fromJSON(...)` / `fromJSONBytes(...)` convenience methods.
2. **HTTP client** — `org.lattejava.fusionauth.FusionAuthClient` (root package), a single class with one synchronous method per OpenAPI operation (366), built on the JDK `java.net.http.HttpClient`. Methods are named by the spec's `operationId`; params are ordered path → query (`String`) → request body (a domain record) → the optional `xFusionAuthTenantId` header, which is a `UUID` and always the **last** parameter. Each method that takes `xFusionAuthTenantId` also has a convenience overload that omits it (passing `null`). A method returns its `200` response record for body operations (or `null` when the API returns `404`), or the HTTP **status code** as an `int` for empty-body operations (so callers can distinguish e.g. reindex-status `202` vs `404`); it throws `FusionAuthException` (carrying `status`, parsed `Errors`, and `rawBody`) on any other non-2xx or transport failure.

### Latte JSON processor — why there's no runtime JSON dependency

The `@JSON` annotation (and `@JSONField`, `@JSONTypeInfo`, `@JSONSubtype`, `@JSONCatchAll`) is **`SOURCE`-retention**. At compile time the processor generates a `<Type>JSON` companion into `org.lattejava.fusionauth.domain.internal` and the runtime helper set into the module's `.internal` package — **all emitted into this module**. So `module-info.java` declares `requires static org.lattejava.json` (compile-only) and exports both `...domain` and `...domain.internal`. The model `toJSON()`/`fromJSON()` methods and the client delegate to these generated companions directly (method references, never reflection).

### How the code is generated (regeneration workflow)

Generation tooling lives under `build/gen/` (gitignored) and is described in `docs/design/` and `docs/implementation/` (dated specs + plans — read these before regenerating):

- **Enums**: produced deterministically from the spec's `enum:` lists.
- **Records**: produced by parsing each schema and applying a fixed type-mapping rulebook (documented in the domain-models design doc). Key mappings: `$ref ZonedDateTime` → `Instant` + `@JSONField(instant = InstantFormat.EPOCH_MILLIS)` (FusionAuth sends epoch-millis); `LocalDate` → `LocalDate`; `Locale`/`ZoneId` → `String`; `uuid` → `UUID`; `int64` → `Long`; free-form `additionalProperties` objects → `Map<String, Object>`; `oneOf` and untyped properties → `Object`; component types are always boxed.
- **Client methods**: `build/gen/extract-ops.awk` turns the spec's `paths:` into a TSV manifest; `build/gen/gen-methods.awk` turns the manifest into the client methods, injected between the `// ===== GENERATED METHODS START/END =====` markers in `FusionAuthClient.java` (the constructors and private `execute`/`executeVoid`/`send`/`query`/`encode`/`error` helpers around those markers are hand-written and are the contract the generator targets).

### Spec-vs-reality divergences

FusionAuth's published OpenAPI spec has known inaccuracies. `src/main/openapi.yaml` has been audited and corrected against the live API in several places, so the local spec now leads reality rather than lagging it:

- `Errors.fieldErrors` is modeled as a `Map<String, List<Error>>` keyed by field path (`type: object` + `additionalProperties` array of `Error`), not the bare `type: array` the upstream spec ships.
- Entity id parameters (path and query) that carry FusionAuth UUIDs now declare `format: uuid` (the upstream spec left them as formatless `type: string`). Genuinely opaque ids are deliberately left as plain strings: change-password ids, two-factor ids/trust ids, WebAuthn credential/protocol ids, external `identityProviderUserId`, OAuth `client_id`/`user_code`. `keyId` (both crypto keys and API keys) and webhook-event-log ids **are** UUIDs.
- List-style query params are arrays: `searchUsersByIdsWithId`/`searchEntitiesByIdsWithId` `ids` and `deleteUserBulk` `userId` are `type: array` (form/explode → repeated `ids=a&ids=b`), matching `loginIdTypes`/`excludes`.
- Audit-log and event-log ids are `type: integer, format: int64` (they are numeric, not UUIDs).

- The OAuth form endpoints (`createToken`, `createIntrospect`, `createDeviceApprove`, `createDevice_authorize`) declare `security: []`, so the client sends them without the API key. They reject a non-Basic `Authorization` header. `createDeviceUserCode` keeps the key, which is one of its two documented ways to authenticate.
- Operations whose id upstream changed carry the old id in `x-deprecated-aliases` and get a `@Deprecated` delegating method.

- `GrantType`'s device grant value is `urn:ietf:params:oauth:grant-type:device_code`, not the `device_code` upstream lists. The JSON processor maps enums by constant name only, so an enum schema with a value that is not a Java identifier is generated as a class of `String` constants (`GrantType.device_code`) and the members that refer to it are `String`s (`Set<String> enabledGrants`).

When a model still doesn't match live responses, verify against the running server and prefer reality over the spec.

### Moving to a newer FusionAuth release

Use the `sync-fusionauth-spec` skill (`.claude/skills/sync-fusionauth-spec/SKILL.md`). It merges the newer upstream spec into ours with `src/main/generator/merge-spec.rb`, a three-way merge on the parsed YAML that keeps the corrections above. Never overwrite `src/main/openapi.yaml` with the upstream file or merge it line by line.

## Conventions

Authoritative code conventions live in `.claude/rules/` (auto-loaded for the files they target) — notably `java-code-conventions.md` (2-space indent / 4-space continuation, 120-col lines, **acronyms fully uppercase** e.g. `JSONWebKey`/`HTTPHeaders`, member ordering), `java-error-messages.md` (wrap runtime values in `[brackets]`), and `java-copyright.md` (every `.java` starts with the exact SPDX header). Don't duplicate or contradict these.

## Gotchas

- **Spurious `@JSON ... is not @JSON-annotated` errors** after a dependency/version bump come from a stale prior JAR on the build classpath (the `@JSON` annotation isn't in compiled `.class` files). Run `latte clean` then `latte build`.
- **`Error` name collision**: the domain type `org.lattejava.fusionauth.domain.Error` clashes with `java.lang.Error`. Inside the `domain` package it resolves by same-package; **anywhere else**, add an explicit `import org.lattejava.fusionauth.domain.Error;` (an explicit single-type import overrides the implicit `java.lang` import).
- **FusionAuth soft-deletes by default** — e.g. `deleteApplicationWithId` deactivates rather than removes; pass `hardDelete="true"` to get a 404 on a subsequent retrieve.
