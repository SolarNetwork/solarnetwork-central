# SolarOCPP

This app provides APIs for the ingestion of data from OCPP devices.

# Dependencies

This app depends on the following projects:

 * [solarnet-common][solarnet-common]
 * [solarnet-datum][solarnet-datum]
 * [solarnet-instructor][solarnet-instructor]
 * [solarnet-ocpp][solarnet-ocpp]
 * [solarnet-user][solarnet-user]

# Runtime profiles

The following Spring runtime profiles are available:

| Profile | Description |
|:--------|:------------|
| `mqtt` | Enables handling OCPP instructions over MQTT, and publishing to SolarFlux. See [OcppV16MqttConfig][OcppV16MqttConfig], [OcppV201MqttConfig][OcppV201MqttConfig], [SolarFluxPublishingConfig][SolarFluxPublishingConfig]. |
| `no-solarflux` | Disable SolarFlux MQTT integration when `mqtt` profile is active. |
| `ocpp-charge-session` | Enable OCPP charge session support. See [OcppChargeSessionManagerConfig][OcppChargeSessionManagerConfig]. |
| `ocpp-v16` | Enables OCPP v1.6 integration. See references to [SolarNetOcppConfiguration][SolarNetOcppConfiguration]. |
| `ocpp-v201` | Enables OCPP v2.0.1 integration. See references to [SolarNetOcppConfiguration][SolarNetOcppConfiguration]. |
| `sqs-user-event-appender` | Enable the SQS-backed user event queue processor. :warning: By default reading from SQS is disabled, under the assumption that the SolarJobs app will process SQS messages. |

For example, in a production deployment the `SPRING_PROFILES_ACTIVE` environment variable can be
configured as

```
SPRING_PROFILES_ACTIVE="production,mqtt,ocpp-charge-session,ocpp-v16"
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

The build produces an executable JAR at `build/libs/solarocpp-x.y.z.jar`.


[app-config]: src/main/resources/application.yml
[solarnet-common]: ../common/
[solarnet-datum]: ../datum/
[solarnet-instructor]: ../instructor/
[solarnet-ocpp]: ../ocpp/
[solarnet-user]: ../user/
[OcppChargeSessionManagerConfig]: ../ocpp/src/main/java/net/solarnetwork/central/ocpp/config/OcppChargeSessionManagerConfig.java
[OcppV16MqttConfig]: src/main/java/net/solarnetwork/central/in/ocpp/config/OcppV16MqttConfig.java
[OcppV201MqttConfig]: src/main/java/net/solarnetwork/central/in/ocpp/config/OcppV201MqttConfig.java
[SolarFluxPublishingConfig]: src/main/java/net/solarnetwork/central/in/ocpp/config/SolarFluxPublishingConfig.java
[SolarNetOcppConfiguration]: ../ocpp/src/main/java/net/solarnetwork/central/ocpp/config/SolarNetOcppConfiguration.java
