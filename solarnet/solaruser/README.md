# SolarUser

This app provides both an administrative web-based UI for users to manage their SolarNetwork
account and a REST API for user-level administration functions.

# Dependencies

This app depends on the following projects:

 * [solarnet-common][solarnet-common]
 * [solarnet-datum][solarnet-datum]
 * [solarnet-instructor][solarnet-instructor]
 * [solarnet-ocpp][solarnet-ocpp]
 * [solarnet-oscp][solarnet-oscp]
 * [solarnet-user][solarnet-user]
 * [solarnet-user-billing][solarnet-user-billing]
 * [solarnet-user-datum][solarnet-user-datum]
 * [solarnet-user-datum-input][solarnet-user-datum-input]
 * [solarnet-user-instructor-input][solarnet-user-instructor-input]
 * [solarnet-user-ocpp][solarnet-user-ocpp]
 * [solarnet-user-oscp][solarnet-user-oscp]

# Runtime profiles

The following Spring runtime profiles are available:

| Profile | Description |
|:--------|:------------|
| `audit-api` | Enables API auditing, if the `user-service-auditor` profile is also enabled. |
| `aws-secrets` | Enables AWS Secrets Manager persistence for some credentials, like OAuth for OSCP. |
| `datum-import-s3-resource-storage` | Store datum import resources in S3. See [S3ResourceStorageConfig][S3ResourceStorageConfig]. |
| `devmode` | Enable some developer-only services. |
| `c2c` | Enable Cloud Integrations support. |
| `din` | Datum Input support. See [SolarNetUserDatumInputConfiguration][SolarNetUserDatumInputConfiguration]. |
| `dogtag` | Node PKI support via Dogtag. See [PkiDogtagConfig][PkiDogtagConfig]. |
| `inin` | Instruction Input support. See [SolarNetUserInstructionInputConfiguration][SolarNetUserInstructionInputConfiguration]. |
| `mqtt` | Enables publishing aggregates to SolarFlux. See [SolarFluxPublishingConfig][SolarFluxPublishingConfig]. |
| `node-service-auditor` | Enables auditing node service events like instruction counts. See [InstructorBizConfig][InstructorBizConfig], [JdbcNodeServiceAuditorConfig][JdbcNodeServiceAuditorConfig].|
| `no-solarflux` | Disable SolarFlux MQTT integration when `mqtt` profile is active. |
| `ocpp-v16` | Enables OCPP v1.6 integration. See references to [SolarNetOcppConfiguration][SolarNetOcppConfiguration]. |
| `ocpp-v201` | Enables OCPP v2.0.1 integration. See references to [SolarNetOcppConfiguration][SolarNetOcppConfiguration]. |
| `oscp-v20`    | Enable OSCP v2.0 integration. See references to [SolarNetOscpConfiguration][SolarNetOscpConfiguration]. |
| `rate-limit` | Enables rate-limiting API access. See [RateLimitConfig][RateLimitConfig]. |
| `snf-billing` | Enable SNF billing. See [SnfBillingConfig][SnfBillingConfig]. |
| `sqs-user-event-appender` | Enable the SQS-backed user event queue processor. :warning: By default reading from SQS is disabled, under the assumption that the SolarJobs app will process SQS messages. |
| `user-event-sqs` | Enable the SQS destination for node event hooks. See [UserEventServiceSqsConfig][UserEventServiceSqsConfig]. |
| `user-instr` | Enable user instructions. |
| `user-secrets` | Enable user secrets. |
| `user-service-auditor` | Enable user service auditing. |

For example, in a production deployment the `SPRING_PROFILES_ACTIVE` environment variable can be
configured as

```
SPRING_PROFILES_ACTIVE="production,datum-import-s3-resource-storage,din,dogtag,inin,mqtt,ocpp-v16,snf-billing,user-event-sqs"
```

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

The build produces an executable JAR at `build/libs/solaruser-x.y.z.jar`.

# OpenAPI document

The app serves an [OpenAPI][openapi] document describing its web API at `/solaruser/api-docs`.
The document is generated from the code's OpenAPI annotations by [Springdoc][springdoc], which runs
in the tests only, and committed as [api-docs.json][api-docs]: the app serves that file, so it needs
no OpenAPI library at runtime. It covers the `/api` paths only, not the paths of the browser UI.

Every API method must be documented, and every tag must be in one of the `TAG_GROUPS` of
[SpringdocConfig][SpringdocConfig]. To leave a method out, annotate it with
`@Operation(hidden = true)`, and add it to the `UNDOCUMENTED_OPERATIONS` of
[SpringdocConfig_OperationsTests][SpringdocConfig_OperationsTests], which fails otherwise.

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
[SpringdocConfig]: src/test/java/net/solarnetwork/central/reg/config/SpringdocConfig.java
[SpringdocConfig_OperationsTests]: src/test/java/net/solarnetwork/central/reg/config/test/SpringdocConfig_OperationsTests.java
[WebConfig_OpenApiDocsTests]: src/test/java/net/solarnetwork/central/reg/config/test/WebConfig_OpenApiDocsTests.java
[solarnet-common]: ../common/
[solarnet-datum]: ../datum/
[solarnet-instructor]: ../instructor/
[solarnet-ocpp]: ../ocpp/
[solarnet-oscp]: ../oscp/
[solarnet-user]: ../user/
[solarnet-user-billing]: ../user-billing/
[solarnet-user-datum]: ../user-datum/
[solarnet-user-datum-input]: ../user-datum-input/
[solarnet-user-instructor-input]: ../user-instructor-input/
[solarnet-user-ocpp]: ../user-ocpp/
[solarnet-user-oscp]: ../user-oscp/
[InstructorBizConfig]: ../instructor/src/main/java/net/solarnetwork/central/instructor/config/InstructorBizConfig.java
[JdbcNodeServiceAuditorConfig]: ../common/src/main/java/net/solarnetwork/central/common/config/JdbcNodeServiceAuditorConfig.java
[PkiDogtagConfig]: ../user/src/main/java/net/solarnetwork/central/user/config/PkiDogtagConfig.java
[RateLimitConfig]: src/main/java/net/solarnetwork/central/reg/config/RateLimitConfig.java
[S3ResourceStorageConfig]: ../datum-import/src/main/java/net/solarnetwork/central/datum/imp/config/S3ResourceStorageConfig.java
[SnfBillingConfig]: src/main/java/net/solarnetwork/central/reg/config/SnfBillingConfig.java
[SolarFluxPublishingConfig]: src/main/java/net/solarnetwork/central/reg/config/SolarFluxPublishingConfig.java
[SolarNetOcppConfiguration]: ../ocpp/src/main/java/net/solarnetwork/central/ocpp/config/SolarNetOcppConfiguration.java
[SolarNetOscpConfiguration]: ../oscp/src/main/java/net/solarnetwork/central/oscp/config/SolarNetOscpConfiguration.java
[SolarNetUserDatumInputConfiguration]: ../user-datum-input/src/main/java/net/solarnetwork/central/user/din/config/SolarNetUserDatumInputConfiguration.java
[SolarNetUserInstructionInputConfiguration]: ../user-instructor-input/src/main/java/net/solarnetwork/central/user/inin/config/SolarNetUserInstructionInputConfiguration.java
[UserEventServiceSqsConfig]: ../user-datum/src/main/java/net/solarnetwork/central/user/datum/event/config/UserEventServiceSqsConfig.java
