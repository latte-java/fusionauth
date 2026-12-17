# FusionAuth Java Client [![test](https://github.com/latte-java/fusionauth/actions/workflows/test.yml/badge.svg?branch=main)](https://github.com/latte-java/fusionauth/actions/workflows/test.yml)

A zero-dependency Java client for the [FusionAuth](https://fusionauth.io) API, generated clean-room from the FusionAuth OpenAPI specification (API version 1.72.0).

The library has two layers:

- **Domain models** (`org.lattejava.fusionauth.domain`) — a Java `record` for every schema in the spec (~650 records plus enums and four sealed type hierarchies: identity providers, messengers, connectors and message templates). Each record has a fluent `Builder` and `toJSON()` / `fromJSON(...)` methods. JSON is handled at compile time by the [Latte JSON](https://github.com/latte-java/json) annotation processor — there is no runtime JSON dependency and no reflection.
- **HTTP client** (`org.lattejava.fusionauth.FusionAuthClient`) — one synchronous method per API operation (366 in total), built on the JDK's `java.net.http.HttpClient`.

## Requirements

- Java 25
- [Latte](https://lattejava.org) build tool

## Install

Add the dependency in `project.latte`:

```groovy
dependencies {
  group(name: "compile") {
    dependency(id: "org.lattejava:fusionauth:0.5.1")
  }
}
```

This is the only dependency you need. The JSON serialization is generated into this library at build time (via the Latte JSON annotation processor) and ships inside it, so your application does **not** depend on `org.lattejava:json` or any other runtime library.

In a modular project, require the module:

```java
module your.app {
  requires org.lattejava.fusionauth;
}
```

## Usage

Construct a client with an [API key](https://fusionauth.io/docs/v1/tech/apis/authentication) and your FusionAuth base URL, then call one method per API operation. Methods are named after the spec's `operationId` (e.g. `retrieveApplicationWithId`, `createApplicationWithId`). Parameters are typed (`UUID` for FusionAuth ids) and come in this order: path parameters, query parameters, then the request body. Pass `null` for any optional query parameter you don't need. Operations that accept the `X-FusionAuth-TenantId` header have a second overload that takes it as a trailing `UUID`.

```java
import module java.base;
import module org.lattejava.fusionauth;

FusionAuthClient client = new FusionAuthClient("your-api-key", "http://localhost:9011");

// Retrieve an application by id.
ApplicationResponse response = client.retrieveApplicationWithId(UUID.fromString("3c219e58-ed0e-4b18-ad48-f4f92793ae32"));
System.out.println(response.application().name());

// Create an application. Request/response bodies are domain records built with their Builder.
Application application = Application.builder()
    .name("My App")
    .build();

ApplicationResponse created = client.createApplicationWithId(
    UUID.randomUUID(),
    ApplicationRequest.builder().application(application).build());

System.out.println("Created: " + created.application().id());

// The same call scoped to a tenant through the X-FusionAuth-TenantId header.
UUID tenantId = UUID.fromString("30663132-6464-6665-3032-326466613934");
client.createApplicationWithId(UUID.randomUUID(), ApplicationRequest.builder().application(application).build(), tenantId);
```

### Return values and errors

A method with a response body returns its response record, or `null` when FusionAuth answers `404`. A method without one returns the HTTP status as an `int`, which is `404` when the resource doesn't exist. Any other non-2xx response, or a transport failure, throws `FusionAuthException`:

```java
ApplicationResponse missing = client.retrieveApplicationWithId(UUID.randomUUID());   // null

try {
  client.createApplicationWithId(UUID.randomUUID(), ApplicationRequest.builder().build());
} catch (FusionAuthException e) {
  System.out.println("HTTP status: " + e.status);   // 400, or 0 for a transport failure
  System.out.println("Errors: " + e.errors);         // parsed Errors body (may be null)
  System.out.println("Raw body: " + e.rawBody);
}
```

### Working with models directly

Every domain record can serialize and deserialize itself:

```java
String json = application.toJSON();
Application parsed = Application.fromJSON(json);
```

`FusionAuthClient` uses these same methods internally, so request bodies and responses are converted without any reflection.

## Build

```
latte build      # compile + jar
latte test       # run the tests that need no server
latte functional # run the tests that need a FusionAuth server (starts and removes its own, needs Docker)
latte clean      # remove build outputs
```

`latte release` runs both `test` and `functional`.

A Docker Compose + kickstart setup in `src/main/fusionauth/` runs a FusionAuth on `http://localhost:9014` for trying things by hand. No build target uses it.

```
cd src/main/fusionauth && docker compose up -d fusionauth                            # the version the spec describes
cd src/main/fusionauth && FUSIONAUTH_VERSION=latest docker compose up -d fusionauth  # the newest release
```

Both compose files (this one and the functional suite's in `src/test/fusionauth/`) default to the FusionAuth version the spec describes and pull the image on every start, so starting either needs access to Docker Hub. `FUSIONAUTH_VERSION` takes any image tag. This stack keeps its database between runs, and FusionAuth migrates the database when it starts on a newer version, so run `docker compose down --volumes` before going back to an older one.

### Functional tests

The functional suite calls every client method against a real FusionAuth. It needs Docker, so it is not part of `latte test`, but a release runs it.

```
latte functional                                # start a throwaway FusionAuth, run the suite, remove it
FUSIONAUTH_FUNCTIONAL_KEEP=1 latte functional   # same, but leave the server running on port 9015
FUSIONAUTH_VERSION=latest latte functional      # run against the newest FusionAuth release instead of the spec version
src/test/fusionauth/run-one.sh GroupTest        # run one class against the server left running
```

The run ends with a count of client methods the tests call; the full list is written to `build/functional-coverage.txt`. Tests for features that need a paid license are skipped unless `FUSIONAUTH_FUNCTIONAL_LICENSE_KEY` is set.

With `FUSIONAUTH_VERSION` set, failures show what a sync to that release would need to fix. The suite's stack is removed after every run, so switching versions needs no cleanup.

## License

MIT — see [LICENSE](LICENSE).
