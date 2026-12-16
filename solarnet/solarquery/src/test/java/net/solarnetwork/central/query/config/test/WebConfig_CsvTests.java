/* ==================================================================
 * WebConfig_CsvTests.java - 16/12/2026 5:40:12 pm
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

package net.solarnetwork.central.query.config.test;

import static net.solarnetwork.domain.Result.success;
import static org.assertj.core.api.BDDAssertions.then;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.MediaType;
import org.springframework.mock.http.MockHttpOutputMessage;
import net.solarnetwork.central.datum.domain.GeneralLocationDatum;
import net.solarnetwork.central.datum.domain.GeneralLocationDatumMatch;
import net.solarnetwork.central.datum.domain.GeneralNodeDatum;
import net.solarnetwork.central.datum.domain.NodeSourcePK;
import net.solarnetwork.central.datum.domain.ReportingGeneralLocationDatum;
import net.solarnetwork.central.datum.domain.ReportingGeneralNodeDatum;
import net.solarnetwork.central.query.config.WebConfig;
import net.solarnetwork.dao.BasicFilterResults;
import net.solarnetwork.domain.Identity;
import net.solarnetwork.domain.datum.DatumSamples;
import net.solarnetwork.web.jakarta.support.SimpleCsvHttpMessageConverter;

/**
 * Test cases for the CSV output configured by {@link WebConfig}.
 *
 * @author matt
 * @version 1.0
 */
public class WebConfig_CsvTests {

	private static final Instant CREATED = Instant.parse("2026-12-15T00:00:00Z");
	private static final LocalDateTime LOCAL_DATE_TIME = LocalDateTime.parse("2026-12-15T13:00");

	private static DatumSamples samples() {
		DatumSamples s = new DatumSamples();
		s.putInstantaneousSampleValue("temp", new BigDecimal("15.5"));
		s.putStatusSampleValue("sky", "Clear");
		return s;
	}

	private static <T extends GeneralLocationDatum> T locationDatum(T datum) {
		datum.setSamples(samples());
		return datum;
	}

	private static <T extends GeneralNodeDatum> T nodeDatum(T datum) {
		datum.setSamples(samples());
		return datum;
	}

	private static ReportingGeneralLocationDatum reportingLocationDatum() {
		ReportingGeneralLocationDatum d = new ReportingGeneralLocationDatum(1L, CREATED, "/w");
		d.setLocalDateTime(LOCAL_DATE_TIME);
		return locationDatum(d);
	}

	private static ReportingGeneralNodeDatum reportingNodeDatum() {
		ReportingGeneralNodeDatum d = new ReportingGeneralNodeDatum(2L, CREATED, "/m");
		d.setLocalDateTime(LOCAL_DATE_TIME);
		return nodeDatum(d);
	}

	private static Stream<Arguments> datum() {
		// @formatter:off
		return Stream.of(
				Arguments.of("location raw", locationDatum(new GeneralLocationDatum(1L, CREATED, "/w")),
						"created,locationId,sourceId,temp,sky",
						"2026-12-15T00:00:00Z,1,/w,15.5,Clear"),
				Arguments.of("location match", locationDatum(new GeneralLocationDatumMatch(1L, CREATED, "/w")),
						"created,locationId,sourceId,temp,sky",
						"2026-12-15T00:00:00Z,1,/w,15.5,Clear"),
				Arguments.of("location reporting", reportingLocationDatum(),
						"created,localDate,localTime,locationId,sourceId,temp,sky",
						"2026-12-15T00:00:00Z,2026-12-15,13:00,1,/w,15.5,Clear"),
				Arguments.of("node reporting", reportingNodeDatum(),
						"created,localDate,localTime,nodeId,sourceId,temp,sky",
						"2026-12-15T00:00:00Z,2026-12-15,13:00,2,/m,15.5,Clear")
				);
		// @formatter:on
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	@ParameterizedTest(name = "{0}")
	@MethodSource("datum")
	public void datumListCsv(String desc, Identity<?> datum, String header, String row)
			throws Exception {
		// GIVEN
		SimpleCsvHttpMessageConverter csv = new SimpleCsvHttpMessageConverter();
		csv.setPropertySerializerRegistrar(new WebConfig().propertySerializerRegistrar());
		MockHttpOutputMessage out = new MockHttpOutputMessage();

		// WHEN
		csv.write(success(new BasicFilterResults(List.of(datum))), MediaType.parseMediaType("text/csv"),
				out);

		// THEN
		List<String> lines = Arrays.stream(out.getBodyAsString(StandardCharsets.UTF_8).split("\r?\n"))
				.filter(Predicate.not(String::isEmpty)).toList();
		// @formatter:off
		then(lines)
			.as("Datum written with its sample properties as columns")
			.containsExactly(header, row)
			;
		// @formatter:on
	}

	@Test
	public void nodeSourcesCsv() throws Exception {
		// GIVEN
		SimpleCsvHttpMessageConverter csv = new SimpleCsvHttpMessageConverter();
		csv.setPropertySerializerRegistrar(new WebConfig().propertySerializerRegistrar());
		MockHttpOutputMessage out = new MockHttpOutputMessage();
		Set<NodeSourcePK> sources = new LinkedHashSet<>(
				List.of(new NodeSourcePK(1L, "/m"), new NodeSourcePK(2L, "/m/2")));

		// WHEN
		csv.write(success(sources), MediaType.parseMediaType("text/csv"), out);

		// THEN
		List<String> lines = Arrays.stream(out.getBodyAsString(StandardCharsets.UTF_8).split("\r?\n"))
				.filter(Predicate.not(String::isEmpty)).toList();
		// @formatter:off
		then(lines)
			.as("Node sources written without the key's internal id and objectId properties")
			.containsExactly("nodeId,sourceId", "1,/m", "2,/m/2")
			;
		// @formatter:on
	}

}
