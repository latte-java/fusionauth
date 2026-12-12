---
name: sync-fusionauth-spec
description: Bring src/main/openapi.yaml and the generated client up to a newer FusionAuth release. Use when asked whether the client is current with FusionAuth, to sync or upgrade to a FusionAuth version, or to pull in the latest upstream OpenAPI spec.
---

# Sync the client with a FusionAuth release

`src/main/openapi.yaml` is a corrected fork of FusionAuth's published spec. Syncing means merging a newer upstream spec into the fork without losing the corrections, regenerating, and proving the result against a live server of that version.

Never copy the upstream file over ours, and never merge it by lines (`git merge-file`, `diff3`, `patch`). The spec is thousands of near-identical blocks; line tools misalign and either report dozens of false conflicts or apply a hunk to the wrong operation without complaint. Use `src/main/generator/merge-spec.rb`, which merges the parsed tree.

## 1. Find the versions

```
grep -m1 'version:' src/main/openapi.yaml
gh api repos/FusionAuth/fusionauth-openapi/tags --jq '.[0:5][].name'
```

Target the newest tag, not `main`. Upstream `main` carries the next unreleased version. Confirm a Docker image exists for the target: `docker manifest inspect fusionauth/fusionauth-app:<version>`.

If the versions match, the client is current. Say so and stop.

## 2. Branch

Follow `.claude/rules/git.md`: a feature branch from an up-to-date `main`, named `<username>/sync-openapi-<version>`.

## 3. Fetch the three inputs

Work in a temp directory outside the repo. BASE is pristine upstream at the version our spec says it is. THEIRS is pristine upstream at the target.

```
fetch() { gh api "repos/FusionAuth/fusionauth-openapi/contents/openapi.yaml?ref=$1" -H 'Accept: application/vnd.github.raw' > "$TMP/$1.yaml"; }
fetch <current>; fetch <target>
cp src/main/openapi.yaml "$TMP/ours.yaml"
```

## 4. Merge

```
ruby src/main/generator/merge-spec.rb "$TMP/<current>.yaml" "$TMP/ours.yaml" "$TMP/<target>.yaml" src/main/openapi.yaml > "$TMP/report.md"
```

Exit status 1 means the report lists conflicts. The output file is written either way, with our side in each conflicted node.

Keep `ours.yaml` untouched so the merge can be rerun. Rerunning overwrites hand edits, so record the edits from step 5 in a script or redo them.

## 5. Settle the report

Read every section. The script decides nothing that needs judgement.

- Renamed operations. Method names follow upstream's `operationId`. When upstream renames an operation, or adopts a route we added first under a different id, the script takes upstream's id and lists ours under `x-deprecated-aliases` on the operation. The generator emits each alias as a `@Deprecated` method that delegates, so callers keep compiling. Nothing to settle; check that each pair in the list is the same route.
- Conflicts. Both sides changed the same node. For parameter and property types, keep whichever is more specific and matches the live server (`integer` over `string` for `numberOfResults` and `startRow`, `boolean` for flags, arrays for repeated parameters).
- Descriptions where upstream's wording replaced ours. Upstream wins by default. Restore ours only where it recorded a verified fact that upstream gets wrong, such as a status code.
- Upstream removals marked "we had changed it". A removed parameter is often a rename (`userIds` became `userId`). Find the new name in the same operation and reapply our correction to it.
- New operations with bare string parameters. Upstream types nearly everything as `string`. Check each against the live server (step 6) and fix it in our spec. Entity ids get `format: uuid` unless they are opaque (see the list in `CLAUDE.md`).
- Operations upstream removed. The route and verb are gone from the spec, so the method goes too. Confirm on the live server before reporting it; a removed route answers `405` or `404`.
- Duplicate operation ids and aliases. Must be zero.
- New form-encoded operations. An operation with an `application/x-www-form-urlencoded` body gets a request record generated from its inline schema. Call each new one with and without the `Authorization` API key header. If the server answers `invalid_client_authentication_scheme` with the key, add `security: []` to the operation so the client leaves the key off. Declare the `200` response schema if upstream left it out.

Edit `src/main/openapi.yaml` by hand for these. Match the surrounding formatting exactly: the file is a plain Psych dump below the header, and keeping it that way keeps the next merge's diff clean.

## 6. Run the target version locally

Change the default in `${FUSIONAUTH_VERSION:-<version>}` in `src/main/fusionauth/docker-compose.yml` to the target version, then start only FusionAuth and what it depends on. The compose file defines many optional services that bind common ports.

```
cd src/main/fusionauth && docker compose up -d fusionauth
curl -s -H "Authorization: <API_KEY from FusionAuthClientTest>" localhost:9014/api/system/version
```

If the stack already exists from an older version, remove it with its volumes first so kickstart runs again.

To learn whether an id parameter is a UUID, pass a non-UUID. `400` with a `[couldNotConvert]` field error means UUID. `404` means the server took it as an opaque string.

A newly created application can take over ten seconds to work as an OAuth client if another application was hard deleted just before. An `invalid_client_id` answer for an application that exists is that delay, not a spec problem.

## 7. Regenerate, build, test

```
latte clean build
latte test
```

The build regenerates everything from the spec. The test run must report zero skips. Skips mean the server was not reachable and nothing was verified.

Then change the same default in `src/test/fusionauth/docker-compose.yml` and run the functional suite, which calls every client method against that version:

```bash
latte functional
```

It must report no failures and call every client method; the only skips allowed are licensed features. Write a test for each new operation (see "Functional suite" in `CLAUDE.md`), and fix the spec when a method cannot be called correctly.

## 8. Find breaking changes

Compare public method signatures before and after:

```
sig() { grep -E '^  public [A-Za-z<>, ]+ [a-zA-Z0-9]+\(' | sed -E 's/ (throws.*)?\{$//' | sort; }
f=src/main/java/org/lattejava/fusionauth/FusionAuthClient.java
comm -23 <(git show main:$f | sig) <(sig < $f)
```

Every line printed is a method that existing callers can no longer call. Explain each one: an upstream removal or a parameter rename. A renamed operation should not appear here, because its old name survives as a deprecated alias; if one does, the alias is missing from the spec. A changed parameter order with no upstream reason is a merge mistake; fix the spec. If anything is listed, the commit is `feat!`.

Aliases are never removed by a sync. Dropping them is a separate, deliberate breaking release.

## 9. Update the docs

- The API version in `README.md`, `CLAUDE.md`, and the operation, record and enum counts printed by the generator.
- `docs/fusionauth-openapi-spec-discrepancies.md`: note which of our fixes upstream now ships (the report lists them) and add any new inaccuracy found in step 5.
- The "Spec-vs-reality divergences" list in `CLAUDE.md` if a parameter it names changed.

## 10. Report

Give the user: the version moved from and to, the count of new operations and schemas, every breaking change from step 8 with its cause, each judgement call made in step 5, and the test command that passed.
