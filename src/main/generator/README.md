# FusionAuth client generator

`generate.rb` regenerates `org.lattejava.fusionauth` from `src/main/openapi.yaml` (Ruby, uses only stdlib YAML). Deterministic; safe to re-run.

```
ruby src/main/generator/generate.rb enums    # domain enums
ruby src/main/generator/generate.rb records  # domain records + unions
ruby src/main/generator/generate.rb client   # FusionAuthClient methods (between markers)
ruby src/main/generator/generate.rb all
```

## Merging a newer upstream spec
`merge-spec.rb BASE OURS THEIRS OUT` does a three-way merge of the parsed YAML: BASE is pristine upstream at our current version, OURS is `src/main/openapi.yaml`, THEIRS is pristine upstream at the target version. It prints a report of new operations, upstream removals, and conflicts, and exits 1 when there are conflicts. The full procedure is in `.claude/skills/sync-fusionauth-spec/SKILL.md`.

## Outputs
- **Domain** (`…domain`): one `record` per schema (+ nested `Builder`, `@JSON`, `toJSON`/`fromJSON` companions) and one bare `enum` per enum schema. `IdentityProviderField` is the sealed `oneOf` interface; its 16 subtypes get `@JSONSubtype` from `discriminator.mapping` and drop the `type` property. `ZonedDateTime` is mapped to `Instant`, never emitted.
- **Client** (`FusionAuthClient.java`): one method per operation, injected between `// ===== GENERATED METHODS START/END =====`. Hand-written helpers (`execute`, `executeVoid`, `send`, `encode`, `query`, `queryList`, `error`, constructors) are the contract — generated around, never over.

## Method rules
- Name = `operationId`. Params: path → query → body record → `xFusionAuthTenantId`.
- `xFusionAuthTenantId`: type `UUID`, **always last**. Each method that takes it also gets an overload omitting it (delegates with `null`).
- Body operations return the `200` record. Empty-body operations return `int` (status code): `return executeVoid(...)`.
- All query params fold into one `query(name, value, …)` call (the helper takes `Object...`, expands `Iterable` values into repeated params, `.toString()`s scalars). Array params (spec `type: array`) are typed `List<String>`.
- A form body (`application/x-www-form-urlencoded`) takes a request record too. The spec declares these inline, so the record is synthesized and named after the operation: `createToken` takes `CreateTokenRequest`, `createDevice_authorize` takes `CreateDeviceAuthorizeRequest`. The method sends one form pair per non-null component through `executeForm`/`executeFormVoid`.
- `security: []` on an operation means the request is sent without the API key. The OAuth endpoints that authenticate the client read the `Authorization` header as client credentials and reject an API key there. Only form operations honor it.
- `x-deprecated-aliases: [oldId]` on an operation emits a `@Deprecated` method per old id, with the same signatures, delegating to the current one. `merge-spec.rb` adds these when upstream renames an operation.
- Path params via `encode(...)`. `execute` returns `null` on 404; `executeVoid` returns the status (no throw on 404).

## Type mapping (beyond CLAUDE.md defaults)
- An enum schema with a value that is not a Java identifier (`GrantType`) is emitted as a final class of `String` constants, named by the value's last colon-separated segment, and every reference to it is typed `String`.
- An integer enum schema (`CoseAlgorithmIdentifier`) names its values in `x-enum-varnames`. It is emitted as a value record with one constant per name and an `of(Integer)` factory that returns the constant for a listed value. Every reference to it is typed `Integer`, so a value the spec does not list still reads. A record with such a member also gets an accessor and a builder method named after the type (`coseAlgorithmIdentifier()`) that convert through it. The JSON processor binds only record components, so it never sees them.
- `format: uuid` → `UUID`; everything else per the rulebook in `docs/implementation/2026-06-10-fusionauth-domain-models.md`, with json `0.4.0` allowing `Map<String, List/Set<X>>` for `additionalProperties: {type: array}`.
- `additionalProperties: {type: integer}` → `Map<String, Integer>` (`LocalizedIntegers`).
- Non-identifier JSON keys (e.g. `x5t#S256`) → sanitized Java field + `@JSONField(name = "<key>")`.
- Path/query id params stay `String` (only `xFusionAuthTenantId` is `UUID`) — matches the current client.

## Note
**Unions.** A schema with `oneOf` and a `discriminator` becomes a sealed interface (`@JSONTypeInfo` on the discriminator property) and each mapped schema a record that implements it (`@JSONSubtype` with its wire value, discriminator property dropped). The interface declares an accessor for every component all subtypes share. There are four: `IdentityProviderField`, `BaseMessengerConfiguration`, `BaseConnectorConfiguration`, `MessageTemplate`. The last three are ours; upstream declares them as plain objects holding only the common fields.

**Map schemas.** An object schema with no properties and a typed `additionalProperties` (`LocalizedStrings`, `HTTPHeaders`) is not emitted; references to it are typed as the map.

**Epoch seconds.** An integer property marked `x-epoch-seconds: true` is an `Instant` read and written as seconds (`InstantFormat.EPOCH_SECONDS`). A `ZonedDateTime` reference stays epoch milliseconds.

**Catch-all.** A `Map<String, Object>` property marked `x-catch-all: true` gets `@JSONCatchAll`: it holds every JSON key no other component claims and writes its entries back at the same level. A property declared with `oneOf` (a value of more than one JSON shape, such as a JWT's `aud`) gets no component, because the JSON processor has no member type for an arbitrary value; its value lands in the catch-all under its own key. A schema with such a property and no catch-all aborts the build.

**Bearer operations.** An operation whose `security` is `BearerAuth` takes a leading `String encodedJWT` and calls `executeBearer`, which sends `Authorization: Bearer <jwt>`, or the API key when the JWT is null.

A clean regeneration is consistent but will **not** byte-match the current tree (the records were authored with varied formatting, the spec was fixed without regenerating the domain layer, and the client was partly hand-edited). `generate.rb enums` reproduces the committed enums exactly; `records`/`client` compile but diverge in formatting and some types/signatures, and the existing tests assume the current hand-edited client API.
