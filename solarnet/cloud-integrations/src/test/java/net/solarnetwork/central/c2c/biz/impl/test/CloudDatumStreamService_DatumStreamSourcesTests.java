/* ==================================================================
 * CloudDatumStreamService_DatumStreamSourcesTests.java - 26/12/2026 1:15:00 pm
 *
 * Copyright 2026 SolarNetwork.net Dev Team
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License as
 * published by the Free Software Foundation; either version 2 of
 * the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place, Suite 330, Boston, MA
 * 02111-1307 USA
 * ==================================================================
 */

package net.solarnetwork.central.c2c.biz.impl.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import net.solarnetwork.central.c2c.biz.CloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.fixed.FixedIntervalCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.AlsoEnergyCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.EgaugeCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.EnphaseCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.FroniusCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.LocusEnergyCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.OpenWeatherMapDayCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.OpenWeatherMapForecastCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.OpenWeatherMapWeatherCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.SmaCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.SolarEdgeV1CloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.SolcastIrradianceCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.SolrenViewCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.solaredge.SolarEdgeV2CloudDatumStreamService;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamSources;
import net.solarnetwork.domain.datum.ObjectDatumKind;

/**
 * Test cases for the
 * {@link CloudDatumStreamService#datumStreamSources(CloudDatumStreamConfiguration)}
 * implementations.
 *
 * @author matt
 * @version 1.0
 */
public class CloudDatumStreamService_DatumStreamSourcesTests {

	private static final Map<String, String> SOURCE_ID_MAP = Map.of("/1/2", "/map/1", "/1/3", "/map/2");

	private static List<Class<? extends CloudDatumStreamService>> singleSourceServices() {
		return List.of(EgaugeCloudDatumStreamService.class, FixedIntervalCloudDatumStreamService.class,
				LocusEnergyCloudDatumStreamService.class, OpenWeatherMapDayCloudDatumStreamService.class,
				OpenWeatherMapForecastCloudDatumStreamService.class,
				OpenWeatherMapWeatherCloudDatumStreamService.class,
				SolcastIrradianceCloudDatumStreamService.class);
	}

	/** Device services, and the source ID prefix used in upper case mode. */
	private static Stream<Arguments> deviceServices() {
		// @formatter:off
		return Stream.of(
				Arguments.of(AlsoEnergyCloudDatumStreamService.class, "/base/a"),
				Arguments.of(EnphaseCloudDatumStreamService.class, "/BASE/A"),
				Arguments.of(FroniusCloudDatumStreamService.class, "/BASE/A"),
				Arguments.of(SmaCloudDatumStreamService.class, "/BASE/A"),
				Arguments.of(SolarEdgeV1CloudDatumStreamService.class, "/base/a"),
				Arguments.of(SolarEdgeV2CloudDatumStreamService.class, "/base/a"),
				Arguments.of(SolrenViewCloudDatumStreamService.class, "/base/a")
				);
		// @formatter:on
	}

	private static Stream<Class<?>> allServices() {
		return Stream.concat(singleSourceServices().stream(),
				deviceServices().map(a -> (Class<?>) a.get()[0]));
	}

	private static CloudDatumStreamSources sources(Class<?> serviceClass, String sourceId,
			Map<String, Object> props) {
		final var service = (CloudDatumStreamService) mock(serviceClass, CALLS_REAL_METHODS);
		final var conf = new CloudDatumStreamConfiguration(randomLong(), randomLong(), Instant.now(),
				randomString(), randomString(), ObjectDatumKind.Node);
		conf.setSourceId(sourceId);
		conf.setServiceProps(props);
		return service.datumStreamSources(conf);
	}

	private static void thenSources(CloudDatumStreamSources result, Set<String> sourceIds,
			Set<String> prefixes) {
		// @formatter:off
		then(result)
			.as("Exact source IDs resolved")
			.returns(sourceIds, from(CloudDatumStreamSources::sourceIds))
			.as("Prefixes of generated source IDs resolved")
			.returns(prefixes, from(CloudDatumStreamSources::sourceIdPrefixes))
			.as("Empty only without any sources")
			.returns(sourceIds.isEmpty() && prefixes.isEmpty(), from(CloudDatumStreamSources::isEmpty))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("singleSourceServices")
	public void singleSource(Class<?> serviceClass) {
		thenSources(sources(serviceClass, "/base/a", null), Set.of("/base/a"), Set.of());
	}

	@ParameterizedTest
	@MethodSource("singleSourceServices")
	public void singleSource_unsupportedSettings(Class<?> serviceClass) {
		// a source ID mapping and upper case are not supported, so the source ID is still used as it is
		thenSources(
				sources(serviceClass, "/base/a",
						Map.of("sourceIdMap", SOURCE_ID_MAP, "upperCaseSourceId", true)),
				Set.of("/base/a"), Set.of());
	}

	@ParameterizedTest
	@MethodSource("deviceServices")
	public void devices(Class<?> serviceClass, String upperCasePrefix) {
		thenSources(sources(serviceClass, "/base/a", null), Set.of(), Set.of("/base/a"));
		thenSources(sources(serviceClass, "/base/a", Map.of("upperCaseSourceId", true)), Set.of(),
				Set.of(upperCasePrefix));
	}

	@ParameterizedTest
	@MethodSource("deviceServices")
	public void devices_sourceIdMap(Class<?> serviceClass, String upperCasePrefix) {
		// the datum stream source ID is not used
		thenSources(
				sources(serviceClass, "/base/a",
						Map.of("sourceIdMap", SOURCE_ID_MAP, "upperCaseSourceId", true)),
				Set.of("/map/1", "/map/2"), Set.of());
		thenSources(
				sources(serviceClass, "/base/a", Map.of("sourceIdMap", "/1/2 = /map/1, /1/3 = /map/2")),
				Set.of("/map/1", "/map/2"), Set.of());
	}

	@ParameterizedTest
	@MethodSource("allServices")
	public void virtualSourceIds(Class<?> serviceClass) {
		// GIVEN
		final Map<String, Object> props = Map.of("virtualSourceIds", List.of("/{site}/v/1", "/v/2"),
				"placeholders", Map.of("site", "abc"));

		// WHEN
		final CloudDatumStreamSources result = sources(serviceClass, "/base/a", props);

		// THEN
		// @formatter:off
		then(result.sourceIds())
			.as("Virtual source IDs included, with placeholders resolved")
			.contains("/abc/v/1", "/v/2")
			;
		then(Stream.concat(result.sourceIds().stream(), result.sourceIdPrefixes().stream()))
			.as("Datum stream source ID included, along with virtual source IDs")
			.containsExactlyInAnyOrder("/base/a", "/abc/v/1", "/v/2")
			;
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("allServices")
	public void virtualSourceIds_list(Class<?> serviceClass) {
		then(sources(serviceClass, "/base/a", Map.of("virtualSourceIds", "/v/1, /v/2")).sourceIds())
				.as("Virtual source IDs included from comma-delimited list").contains("/v/1", "/v/2");
	}

	@ParameterizedTest
	@MethodSource("allServices")
	public void noSources(Class<?> serviceClass) {
		thenSources(sources(serviceClass, null, null), Set.of(), Set.of());
		thenSources(sources(serviceClass, "", null), Set.of(), Set.of());
	}

	@ParameterizedTest
	@MethodSource("allServices")
	public void nullValues(Class<?> serviceClass) {
		// GIVEN
		final Map<String, Object> map = new HashMap<>(SOURCE_ID_MAP);
		map.put("/1/4", null);

		// THEN
		then(sources(serviceClass, "/base/a", Map.of("sourceIdMap", map)).isEmpty())
				.as("Missing source ID in mapping ignored").isFalse();
	}

}
