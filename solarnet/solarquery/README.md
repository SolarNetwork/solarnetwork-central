# SolarQuery

This app provides read-only web API access to SolarNetwork data.

# Dependencies

This app depends on the [solarnet-common][solarnet-common] and [solarnet-datum][solarnet-datum]
projects.

# Runtime profiles

The following Spring runtime profiles are available:

| Profile | Description |
|:--------|:------------|
| `query-auditor` | Enables auditing datum query access using a second write-access JDBC connection. See [DatumQueryBizConfig][DatumQueryBizConfig], [JdbcQueryAuditorConfig][JdbcQueryAuditorConfig].|
| `rate-limit` | Enables rate-limiting API access. See [RateLimitConfig][RateLimitConfig]. |


# Runtime configuration

See the [application.yml][app-config] file for the available runtime configuration properties, and
their default values. You can override any property by creating an `application.yml` file in the
working directory of the application, or via profile-specific files like 
`application-production.yml` when the `production` profile is active.


# Building

The build is managed by Gradle, and requires a Java Development Kit version 25+ to build (and run).

```sh
# Unix-like OS:
../gradlew build

# Build without running tests:
../gradlew build -x test

# Windows:
../gradlew.bat build
```

The build produces an executable JAR at `build/libs/solarquery-x.y.z.jar`.


# OpenAPI document

The app serves an [OpenAPI][openapi] document describing its web API at `/solarquery/api-docs`.
The document is generated from the code's OpenAPI annotations by [Springdoc][springdoc], which runs
in the tests only, and committed as [api-docs.json][api-docs]: the app serves that file, so it needs
no OpenAPI library at runtime.

The [WebConfig_OpenApiDocsTests][WebConfig_OpenApiDocsTests] test fails when the committed document
differs from the one the code generates. After changing the web API or its annotations, update the
document by running that test with the `openapi.update` property, then commit the changed file:

```sh
../gradlew test --tests '*.WebConfig_OpenApiDocsTests' -Popenapi.update=true
```


[app-config]: src/main/resources/application.yml
[api-docs]: src/main/resources/openapi/api-docs.json
[openapi]: https://www.openapis.org/
[springdoc]: https://springdoc.org/
[WebConfig_OpenApiDocsTests]: src/test/java/net/solarnetwork/central/query/config/test/WebConfig_OpenApiDocsTests.java
[solarnet-common]: ../common/
[solarnet-datum]: ../datum/
[DatumQueryBizConfig]: src/main/java/net/solarnetwork/central/query/config/DatumQueryBizConfig.java
[JdbcQueryAuditorConfig]: ../datum/src/main/java/net/solarnetwork/central/datum/config/JdbcQueryAuditorConfig.java
[RateLimitConfig]: src/main/java/net/solarnetwork/central/query/config/RateLimitConfig.java
