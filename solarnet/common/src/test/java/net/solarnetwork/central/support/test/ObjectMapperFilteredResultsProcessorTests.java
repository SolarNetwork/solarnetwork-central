/* ==================================================================
 * ObjectMapperFilteredResultsProcessorTests.java - 25/12/2026 11:20:14 am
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

package net.solarnetwork.central.support.test;

import static org.assertj.core.api.BDDAssertions.then;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.util.MimeType;
import net.solarnetwork.central.support.ObjectMapperFilteredResultsProcessor;
import net.solarnetwork.codec.jackson.CborUtils;
import net.solarnetwork.codec.jackson.JsonUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Test cases for the {@link ObjectMapperFilteredResultsProcessor} class.
 *
 * @author matt
 * @version 1.0
 */
public class ObjectMapperFilteredResultsProcessorTests {

	private static Stream<Arguments> mappers() {
		// @formatter:off
		return Stream.of(
				arguments(named("JSON", JsonUtils.JSON_OBJECT_MAPPER), "application/json"),
				arguments(named("CBOR", CborUtils.CBOR_OBJECT_MAPPER), "application/cbor")
			);
		// @formatter:on
	}

	/**
	 * Write results, and read back what was written.
	 */
	private JsonNode process(ObjectMapper mapper, String mimeType, @Nullable Long totalResultCount,
			@Nullable Integer startingOffset, @Nullable Integer expectedResultCount,
			List<Map<String, Object>> items) throws IOException {
		final var out = new ByteArrayOutputStream();
		try (var processor = new ObjectMapperFilteredResultsProcessor<Map<String, Object>>(
				mapper.createGenerator(out), mapper._serializationContext(), MimeType.valueOf(mimeType),
				null)) {
			processor.start(totalResultCount, startingOffset, expectedResultCount, null);
			for ( Map<String, Object> item : items ) {
				processor.handleResultItem(item);
			}
		}
		return mapper.readTree(out.toByteArray());
	}

	@ParameterizedTest
	@MethodSource("mappers")
	public void results(ObjectMapper mapper, String mimeType) throws IOException {
		// GIVEN
		final List<Map<String, Object>> items = List.of(Map.of("a", "one"), Map.of("a", "two"));

		// WHEN
		JsonNode result = process(mapper, mimeType, null, null, null, items);

		// THEN
		// @formatter:off
		then(result)
			.as("Success and all results written")
			.isEqualTo(mapper.valueToTree(Map.of("success", true, "data", items)))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("mappers")
	public void results_withCounts(ObjectMapper mapper, String mimeType) throws IOException {
		// GIVEN
		final List<Map<String, Object>> items = List.of(Map.of("a", "one"));

		// WHEN
		JsonNode result = process(mapper, mimeType, 3L, 1, 1, items);

		// THEN
		// @formatter:off
		then(result.propertyNames())
			.as("Success, counts, and results written")
			.containsExactly("success", "returnedResultCount", "startingOffset", "totalResultCount",
					"data")
			;
		then(result.path("data"))
			.as("All results written")
			.isEqualTo(mapper.valueToTree(items))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("mappers")
	public void noResults(ObjectMapper mapper, String mimeType) throws IOException {
		// WHEN
		JsonNode result = process(mapper, mimeType, null, null, null, List.of());

		// THEN
		// @formatter:off
		then(result)
			.as("Success written, without data")
			.isEqualTo(mapper.valueToTree(Map.of("success", true)))
			;
		// @formatter:on
	}

}
