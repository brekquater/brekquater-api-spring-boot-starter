---
title: "BQ-SEC-001: Operation declares security"
description: "Every operation has effective security, or is marked public on purpose with x-brekquater-public: true. An operation's own security replaces the document-wide security. A list that is empty, or that contains an empty entry ({}, meaning anonymous access is allowed), counts as no security."
slug: /rules/BQ-SEC-001
rule_id: BQ-SEC-001
severity: BLOCKER
category: SECURITY
reads: OPENAPI
---

**Checks:** Every operation has effective security, or is marked public on purpose with `x-brekquater-public: true`. An operation's own `security` replaces the document-wide `security`. A list that is empty, or that contains an empty entry (`{}`, meaning anonymous access is allowed), counts as no security.

## Why it matters when you scale

An operation that declares no security is either public on purpose or an accident, and the document cannot tell which. Broken authentication is one of the most common API security failures. This rule makes every open endpoint a visible decision.

## Example

Fails:

```yaml
paths:
  /orders/{id}:
    get:
      responses: {'200': {description: OK}}
```

Passes:

```yaml
security: [{bearer: []}]
paths:
  /orders/{id}:
    get:
      responses: {'200': {description: OK}}
  /health:
    get:
      x-brekquater-public: true
      responses: {'200': {description: OK}}
components:
  securitySchemes:
    bearer: {type: http, scheme: bearer}
```

## How to fix it in Spring

Document the security your application already enforces. For the whole API:

```java
@Bean
OpenAPI ordersApi() {
    return new OpenAPI()
            .components(new Components().addSecuritySchemes("bearer",
                    new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer")))
            .addSecurityItem(new SecurityRequirement().addList("bearer"));
}
```

For one operation, use `@SecurityRequirement(name = "bearer")`. For an endpoint that is public on purpose:

```java
@Operation(extensions = @Extension(properties =
        @ExtensionProperty(name = "x-brekquater-public", value = "true", parseValue = true)))
```

### A webhook checked by a signature

Some callers carry no token: a payment or ad network signs each request, and your handler checks the signature. OpenAPI has no security scheme type for that. Do not describe the signature as an `apiKey` in the query string to satisfy this rule; [BQ-SEC-004](BQ-SEC-004.md) reports that, and it is not an API key.

Mark the operation public, and say in the document that it is not open to anyone:

```java
@Operation(
        summary = "Reward callback from the ad network",
        description = "No access token. The request is signed by the ad network; an unsigned one gets 403.",
        extensions = @Extension(properties =
                @ExtensionProperty(name = "x-brekquater-public", value = "true", parseValue = true)))
@ApiResponse(responseCode = "403", description = "The signature is missing or wrong")
```

The starter cannot tell that the signature is checked, so test that an unsigned request is refused.

### One list for Spring Security and the document

Keep the public endpoints in one list, and let it drive both, so that the two cannot drift apart:

```java
record Endpoint(HttpMethod method, String path) {}

static final List<Endpoint> PUBLIC = List.of(new Endpoint(HttpMethod.POST, "/auth/challenges"));

@Bean
SecurityFilterChain api(HttpSecurity http) throws Exception {
    http.authorizeHttpRequests(requests -> {
        PUBLIC.forEach(open -> requests.requestMatchers(open.method(), open.path()).permitAll());
        requests.anyRequest().authenticated();
    });
    return http.build();
}

@Bean
OpenApiCustomizer markPublicEndpoints() {
    return document -> PUBLIC.forEach(open -> {
        Operation operation = document.getPaths().get(open.path())
                .readOperationsMap().get(PathItem.HttpMethod.valueOf(open.method().name()));
        operation.setSecurity(List.of());
        operation.addExtension("x-brekquater-public", true);
    });
}
```

A path in the list that the document does not have stops the document from being built, so a mistyped path is noticed.

This rule checks the document, not your `SecurityFilterChain`. It cannot tell whether the security you document is really enforced.

## How to suppress it

For one operation, add `x-brekquater-ignore` with the value `["BQ-SEC-001"]` to the operation (see [BQ-DOC-001](BQ-DOC-001.md#how-to-suppress-it) for the annotation).

For the whole application:

```yaml
brekquater:
  api:
    rules:
      disabled: [BQ-SEC-001]
```

## Based on

- OWASP API Security Top 10 2023, [API2: Broken Authentication](https://owasp.org/API-Security/editions/2023/en/0xa2-broken-authentication/) (cited, not copied).

The wording and the implementation of this rule are original.
