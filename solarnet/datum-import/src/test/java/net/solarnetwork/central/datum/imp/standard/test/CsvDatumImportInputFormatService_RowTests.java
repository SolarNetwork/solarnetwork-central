/* ==================================================================
 * CsvDatumImportInputFormatService_RowTests.java - 29/12/2026 4:35:12 pm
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

package net.solarnetwork.central.datum.imp.standard.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.stream.Collectors.joining;
import static net.solarnetwork.central.domain.EntityConstants.SOURCE_ID_MAX_LENGTH;
import static org.assertj.core.api.BDDAssertions.catchThrowableOfType;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.core.io.ByteArrayResource;
import net.solarnetwork.central.datum.domain.GeneralNodeDatum;
import net.solarnetwork.central.datum.imp.biz.DatumImportInputFormatService;
import net.solarnetwork.central.datum.imp.biz.DatumImportInputFormatService.ImportContext;
import net.solarnetwork.central.datum.imp.biz.DatumImportValidationException;
import net.solarnetwork.central.datum.imp.domain.BasicInputConfiguration;
import net.solarnetwork.central.datum.imp.standard.BasicCsvDatumImportInputFormatService;
import net.solarnetwork.central.datum.imp.standard.SimpleCsvDatumImportInputFormatService;
import net.solarnetwork.central.datum.imp.support.BasicDatumImportResource;

/**
 * Test cases for rows with missing or broken values in the CSV input formats.
 *
 * @author matt
 * @version 1.0
 */
public class CsvDatumImportInputFormatService_RowTests {

	private static final List<DatumImportInputFormatService> SERVICES = List.of(
			new BasicCsvDatumImportInputFormatService(), new SimpleCsvDatumImportInputFormatService());

	private static final String HEADER = "node,source,date,v,,,t\n";

	private static final String GOOD_ROW = "1,a,2026-12-01 01:00:00,{}\n";

	private static List<GeneralNodeDatum> read(DatumImportInputFormatService service, String data,
			Map<String, Object> props) throws IOException {
		final var config = new BasicInputConfiguration(-1L);
		config.setTimeZoneId("UTC");
		final var allProps = new HashMap<String, Object>(props);
		allProps.put("instantaneousDataColumns", "4");
		allProps.put("tagDataColumns", "7");
		config.setServiceProps(allProps);

		final List<GeneralNodeDatum> result = new ArrayList<>(2);
		try (ImportContext ctx = service.createImportContext(config,
				new BasicDatumImportResource(new ByteArrayResource(data.getBytes(UTF_8)), "text/csv"),
				null)) {
			ctx.forEach(result::add);
		}
		return result;
	}

	private static void thenRefused(String data, Map<String, Object> props, String expected,
			@Nullable Long lineNumber, @Nullable String line) {
		for ( DatumImportInputFormatService service : SERVICES ) {
			// WHEN
			final DatumImportValidationException result = catchThrowableOfType(
					DatumImportValidationException.class, () -> read(service, data, props));

			// THEN
			// @formatter:off
			then(result)
				.as("Row refused by %s", service.getId())
				.isNotNull()
				.hasMessage(expected)
				.hasNoCause()
				.as("Row given")
				.returns(lineNumber, from(DatumImportValidationException::getLineNumber))
				.returns(line, from(DatumImportValidationException::getLine))
				;
			// @formatter:on
		}
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
			,a,2026-12-01 01:00:00      | The node ID in column 1 is missing.
			 ,a,2026-12-01 01:00:00     | The node ID in column 1 is missing.
			1                           | The source ID in column 2 is missing.
			1,,2026-12-01 01:00:00      | The source ID in column 2 is missing.
			1,"",2026-12-01 01:00:00    | The source ID in column 2 is missing.
			1," ",2026-12-01 01:00:00   | The source ID in column 2 is missing.
			1,a                         | The date in column 3 is missing.
			1,a,,{}                     | The date in column 3 is missing.
			""")
	public void missingValue(String row, String expected) {
		final String line = Arrays.stream(row.split(",", -1)).map(v -> v.replace("\"", "").trim())
				.collect(joining(","));
		thenRefused(HEADER + GOOD_ROW + row + "\n", Map.of(), expected, 3L, line);
	}

	@Test
	public void missingDate_severalColumns() {
		thenRefused(HEADER + "1,a\n", Map.of("dateColumnsValue", "3,4", "instantaneousDataColumn", "0"),
				"The date in columns 3,4 is missing.", 2L, "1,a");
	}

	@Test
	public void sourceId_tooLong() {
		final String sourceId = "s".repeat(SOURCE_ID_MAX_LENGTH + 1);
		thenRefused(HEADER + "1," + sourceId + ",2026-12-01 01:00:00\n", Map.of(),
				"The source ID in column 2 is longer than 64 characters.", 2L,
				"1," + sourceId + ",2026-12-01 01:00:00");
	}

	@Test
	public void sourceId_maximumLength() throws IOException {
		// the 2nd has characters that take two Java characters, and one in the database
		for ( String sourceId : new String[] { "s".repeat(SOURCE_ID_MAX_LENGTH),
				"\uD83D\uDE00".repeat(SOURCE_ID_MAX_LENGTH) } ) {
			for ( DatumImportInputFormatService service : SERVICES ) {
				then(read(service, HEADER + "1," + sourceId + ",2026-12-01 01:00:00\n", Map.of()))
						.as("Source ID accepted by %s", service.getId())
						.extracting(GeneralNodeDatum::getSourceId).containsExactly(sourceId);
			}
		}
	}

	@Test
	public void notCsv() {
		thenRefused(HEADER + GOOD_ROW + "1,a,2026-12-01 01:00:00,{\"w\":1,\"v\":2}\n", Map.of(),
				"The row is not valid CSV: Unexpected character after closing quote: ':' (0x3a).", 3L,
				null);
	}

	@Test
	public void notCsv_header() {
		thenRefused("node,\"source\"x,date\n" + GOOD_ROW, Map.of(),
				"The row is not valid CSV: Unexpected character after closing quote: 'x' (0x78).", 1L,
				null);
	}

	@Test
	public void onlyTags() throws IOException {
		for ( DatumImportInputFormatService service : SERVICES ) {
			// WHEN
			final List<GeneralNodeDatum> result = read(service,
					HEADER + "1,a,2026-12-01 01:00:00,,,,\"x,y\"\n", Map.of());

			// THEN
			then(result).as("Row read by %s", service.getId()).hasSize(1);
			then(result.getFirst().getSamples()).as("Tags kept by %s", service.getId()).isNotNull()
					.satisfies(s -> then(s.getTags()).containsExactlyInAnyOrder("x", "y"));
		}
	}

	@Test
	public void noValues() throws IOException {
		for ( DatumImportInputFormatService service : SERVICES ) {
			then(read(service, HEADER + "1,a,2026-12-01 01:00:00\n", Map.of()))
					.as("Row without values is a datum for %s", service.getId()).hasSize(1).first()
					.satisfies(d -> then(d.getSamples().isEmpty()).isTrue());
		}
	}

}
