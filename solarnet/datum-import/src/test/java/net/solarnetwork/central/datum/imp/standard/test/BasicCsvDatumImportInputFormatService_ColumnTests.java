/* ==================================================================
 * BasicCsvDatumImportInputFormatService_ColumnTests.java - 29/12/2026 3:30:09 pm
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
import static org.assertj.core.api.BDDAssertions.catchThrowableOfType;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.core.io.ByteArrayResource;
import net.solarnetwork.central.datum.domain.GeneralNodeDatum;
import net.solarnetwork.central.datum.imp.biz.DatumImportInputFormatService.ImportContext;
import net.solarnetwork.central.datum.imp.biz.DatumImportValidationException;
import net.solarnetwork.central.datum.imp.domain.BasicInputConfiguration;
import net.solarnetwork.central.datum.imp.standard.BasicCsvDatumImportInputFormatService;
import net.solarnetwork.central.datum.imp.support.BasicDatumImportResource;
import net.solarnetwork.domain.datum.DatumSamples;

/**
 * Test cases for the JSON and tag columns of the
 * {@link BasicCsvDatumImportInputFormatService} class.
 *
 * @author matt
 * @version 1.0
 */
public class BasicCsvDatumImportInputFormatService_ColumnTests {

	/**
	 * Read one row.
	 *
	 * @param values
	 *        the values of the instantaneous, accumulating, status, and tag
	 *        columns
	 * @return the samples of the datum
	 * @throws IOException
	 *         if any IO error occurs
	 */
	private static @Nullable DatumSamples read(@Nullable String... values) throws IOException {
		final var data = new StringBuilder("node,source,date,i,a,s,t\n1,a,2026-12-01 01:00:00");
		for ( String value : values ) {
			data.append(',');
			if ( value != null ) {
				data.append('"').append(value.replace("\"", "\"\"")).append('"');
			}
		}
		return read(data.append('\n').toString());
	}

	private static @Nullable DatumSamples read(String data) throws IOException {
		final var config = new BasicInputConfiguration(-1L);
		config.setTimeZoneId("UTC");
		try (ImportContext ctx = new BasicCsvDatumImportInputFormatService().createImportContext(config,
				new BasicDatumImportResource(new ByteArrayResource(data.getBytes(UTF_8)), "text/csv"),
				null)) {
			final GeneralNodeDatum d = ctx.iterator().next();
			return d.getSamples();
		}
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`', nullValues = "-", textBlock = """
			["a"]            | a
			["a","b"]        | a;b
			[ "a" , "b" ]    | a;b
			["a, b","c"]     | a, b;c
			["a","","b"]     | a;b
			["a",null]       | a
			a                | a
			a,b              | a;b
			`  a , b,,c `    | a;b;c
			a b,c            | a b;c
			-                | -
			``               | -
			` `              | -
			[]               | -
			null             | -
			,                | -
			""")
	public void tags(@Nullable String value, @Nullable String expected) throws IOException {
		// WHEN
		final DatumSamples result = read("{\"w\":1}", null, null, value);

		// THEN
		then(result).as("Other values read").returns(Map.of("w", 1),
				from(DatumSamples::getInstantaneous));
		if ( expected == null ) {
			then(result.getTags()).as("No tags").isNullOrEmpty();
		} else {
			then(result.getTags()).as("Tags read").containsExactlyInAnyOrder(expected.split(";"));
		}
	}

	@Test
	public void emptyColumns() throws IOException {
		for ( String empty : new String[] { null, "", " ", "null", "{}" } ) {
			// WHEN
			final DatumSamples result = read(empty, "{\"wh\":2.5}", empty, null);

			// THEN
			// @formatter:off
			then(result)
				.as("Empty column value [%s] is not a problem", empty)
				.returns(null, from(DatumSamples::getInstantaneous))
				.returns(Map.of("wh", new BigDecimal("2.5")), from(DatumSamples::getAccumulating))
				.returns(null, from(DatumSamples::getStatus))
				;
			// @formatter:on
		}
	}

	private static void thenRefused(int column, String type, String... values) {
		// WHEN
		final DatumImportValidationException result = catchThrowableOfType(
				DatumImportValidationException.class, () -> read(values));

		// THEN
		// @formatter:off
		then(result)
			.as("Row with %s refused", List.of(values))
			.isNotNull()
			.hasMessageStartingWith("Unable to parse JSON %s from column %d: ", type, column)
			.as("Message is one sentence without details of the parser")
			.hasMessageNotContainingAny("java.", "\n", "Source:")
			.as("Row given")
			.returns(2L, from(DatumImportValidationException::getLineNumber))
			.returns("1,a,2026-12-01 01:00:00," + String.join(",", values),
					from(DatumImportValidationException::getLine))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
			foo
			5
			"foo"
			[1]
			{"w":1
			{w:1}
			{'w':1}
			{"w":1} x
			""")
	public void notJsonObject(String value) {
		thenRefused(4, "object", value, "", "", "");
		thenRefused(5, "object", "", value, "", "");
		thenRefused(6, "object", "", "", value, "");
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
			["a"
			[a]
			{"a":1}
			["a",["b"]]
			""")
	public void notTags(String value) {
		thenRefused(7, "array", "", "", "", value);
	}

}
