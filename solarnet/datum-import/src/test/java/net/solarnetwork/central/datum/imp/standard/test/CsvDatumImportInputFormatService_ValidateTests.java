/* ==================================================================
 * CsvDatumImportInputFormatService_ValidateTests.java - 29/12/2026 8:20:14 am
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
import static org.assertj.core.api.BDDAssertions.catchThrowable;
import static org.assertj.core.api.BDDAssertions.then;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;
import net.solarnetwork.central.datum.domain.GeneralNodeDatum;
import net.solarnetwork.central.datum.imp.biz.DatumImportInputFormatService;
import net.solarnetwork.central.datum.imp.biz.DatumImportInputFormatService.ImportContext;
import net.solarnetwork.central.datum.imp.domain.BasicInputConfiguration;
import net.solarnetwork.central.datum.imp.domain.InputConfiguration;
import net.solarnetwork.central.datum.imp.standard.BasicCsvDatumImportInputFormatService;
import net.solarnetwork.central.datum.imp.standard.SimpleCsvDatumImportInputFormatService;
import net.solarnetwork.central.datum.imp.support.BasicDatumImportResource;

/**
 * Test cases for the validation of the settings of the CSV input formats.
 *
 * @author matt
 * @version 1.0
 */
public class CsvDatumImportInputFormatService_ValidateTests {

	private static final Long TEST_USER_ID = -1L;

	private static final String BASIC = "basic";

	private static final String TIME_ZONE = "Pacific/Auckland";

	private static DatumImportInputFormatService service(String name) {
		return (BASIC.equals(name) ? new BasicCsvDatumImportInputFormatService()
				: new SimpleCsvDatumImportInputFormatService());
	}

	private static BasicInputConfiguration config(String name, @Nullable String timeZoneId,
			@Nullable String key, @Nullable Object value) {
		final Map<String, Object> props = new HashMap<>(4);
		if ( !BASIC.equals(name) ) {
			// has no default data columns
			props.put("instantaneousDataColumns", "4");
		}
		if ( key != null ) {
			props.put(key, value);
		}
		final var result = new BasicInputConfiguration(TEST_USER_ID);
		result.setTimeZoneId(timeZoneId);
		result.setServiceProps(props);
		return result;
	}

	private static List<String> validate(String name, InputConfiguration config) {
		final Errors errors = new BeanPropertyBindingResult(config, "import");
		service(name).validate(config, errors);
		return errors.getAllErrors().stream().map(DefaultMessageSourceResolvable::getDefaultMessage)
				.toList();
	}

	private static List<GeneralNodeDatum> read(String name, InputConfiguration config, String date)
			throws Exception {
		final String data = BASIC.equals(name)
				? "node,source,date,i,a\n1,/a,%s,\"{\"\"w\"\":1}\",\"{\"\"wh\"\":2}\"\n".formatted(date)
				: "node,source,date,w,wh\n1,/a,%s,1,2\n".formatted(date);
		final var resource = new BasicDatumImportResource(new ByteArrayResource(data.getBytes(UTF_8)),
				"text/csv;charset=utf-8");
		final List<GeneralNodeDatum> result = new ArrayList<>(1);
		try (ImportContext ctx = service(name).createImportContext(config, resource, null)) {
			ctx.forEach(result::add);
		}
		return result;
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`', nullValues = "-",
			textBlock = """
					basic  | Pacific/Auckland | dateFormat              | ``                      | The Date Format setting is required.
					basic  | Pacific/Auckland | dateFormat              | yyyy-MM-ddTHH:mm:ss     | The Date Format setting [yyyy-MM-ddTHH:mm:ss] is not valid.
					basic  | Pacific/Auckland | dateFormat              | yyyy-MM-dd              | The Date Format setting [yyyy-MM-dd] must have a date and a time.
					basic  | -                | dateFormat              | HH:mm:ss                | The Date Format setting [HH:mm:ss] must have a date and a time.
					basic  | -                | -                       | -                       | The time zone is required, as the Date Format setting [yyyy-MM-dd HH:mm:ss] has no time zone or offset.
					basic  | ``               | -                       | -                       | The time zone is required, as the Date Format setting [yyyy-MM-dd HH:mm:ss] has no time zone or offset.
					basic  | -                | dateFormat              | yyyy-MM-dd'T'HH:mm:ss'Z' | The time zone is required, as the Date Format setting [yyyy-MM-dd'T'HH:mm:ss'Z'] has no time zone or offset.
					basic  | Foo/Bar          | -                       | -                       | The time zone [Foo/Bar] is not supported.
					basic  | ` `              | -                       | -                       | The time zone [ ] is not supported.
					basic  | Pacific/Auckland | nodeIdColumn            | ``                      | The Node Column setting is required.
					basic  | Pacific/Auckland | nodeIdColumn            | 0                       | The Node Column setting [0] is not valid.
					basic  | Pacific/Auckland | nodeIdColumn            | 1,2                     | The Node Column setting [1,2] is not valid.
					basic  | Pacific/Auckland | sourceIdColumn          | ``                      | The Source Column setting is required.
					basic  | Pacific/Auckland | sourceIdColumn          | #2                      | The Source Column setting [#2] is not valid.
					basic  | Pacific/Auckland | dateColumnsValue        | ``                      | The Date Columns setting is required.
					basic  | Pacific/Auckland | dateColumnsValue        | 0                       | The Date Columns setting [0] is not valid.
					simple | Pacific/Auckland | dateFormat              | yyyy-MM-dd              | The Date Format setting [yyyy-MM-dd] must have a date and a time.
					simple | -                | -                       | -                       | The time zone is required, as the Date Format setting [yyyy-MM-dd HH:mm:ss] has no time zone or offset.
					simple | Foo/Bar          | -                       | -                       | The time zone [Foo/Bar] is not supported.
					simple | Pacific/Auckland | nodeIdColumn            | -1                      | The Node Column setting [-1] is not valid.
					simple | Pacific/Auckland | headerRowCount          | 0                       | The Skip Rows setting must be at least 1, as the first row has the names of the properties.
					simple | Pacific/Auckland | instantaneousDataColumns | -                      | At least one Instantaneous, Accumulating, or Status Data Columns setting is required.
					simple | Pacific/Auckland | instantaneousDataColumns | 0                      | At least one Instantaneous, Accumulating, or Status Data Columns setting is required.
					""")
	public void invalid(String name, @Nullable String timeZoneId, @Nullable String key,
			@Nullable String value, String expected) {
		// GIVEN
		final var config = config(name, timeZoneId, key, value);

		// WHEN
		final List<String> messages = validate(name, config);

		// THEN
		then(messages).as("Setting rejected").containsExactly(expected);
		then(catchThrowable(() -> read(name, config, "2026-12-01 01:00:00")))
				.as("Import does not work with the setting").isNotNull();
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`', nullValues = "-",
			textBlock = """
					basic  | Pacific/Auckland | -                       | -                          | 2026-12-01 01:00:00
					basic  | Pacific/Auckland | dateFormat              | -                          | 2026-12-01 01:00:00
					basic  | +05:00           | -                       | -                          | 2026-12-01 01:00:00
					basic  | -                | dateFormat              | yyyy-MM-dd HH:mm:ssX       | 2026-12-01 01:00:00+13
					basic  | ``               | dateFormat              | yyyy-MM-dd'T'HH:mm:ssXXX   | 2026-12-01T01:00:00Z
					basic  | -                | dateFormat              | yyyy-MM-dd HH:mm VV        | 2026-12-01 01:00 America/New_York
					basic  | Pacific/Auckland | dateFormat              | yyyy-MM-dd HH:mm:ssX       | 2026-12-01 01:00:00+13
					basic  | Pacific/Auckland | dateFormat              | yyyy-MM-dd[ HH:mm]         | 2026-12-01 01:00
					basic  | Pacific/Auckland | dateFormat              | yyyyMMddHHmm               | 202612010100
					basic  | Pacific/Auckland | dateFormat              | yyyy-MM-dd HH:mm:ss.SSS    | 2026-12-01 01:00:00.123
					basic  | Pacific/Auckland | dateFormat              | uuuu-DDD HH                | 2026-335 01
					basic  | Pacific/Auckland | dateFormat              | EEE MMM d HH:mm:ss yyyy    | Tue Dec 1 01:00:00 2026
					basic  | Pacific/Auckland | headerRowCount          | ``                         | 2026-12-01 01:00:00
					basic  | Pacific/Auckland | nodeIdColumn            | A                          | 2026-12-01 01:00:00
					basic  | Pacific/Auckland | dateColumnsValue        | C                          | 2026-12-01 01:00:00
					basic  | Pacific/Auckland | instantaneousDataColumn | 0                          | 2026-12-01 01:00:00
					basic  | Pacific/Auckland | statusDataColumn        | ``                         | 2026-12-01 01:00:00
					basic  | Pacific/Auckland | foo                     | bar                        | 2026-12-01 01:00:00
					simple | Pacific/Auckland | -                       | -                          | 2026-12-01 01:00:00
					simple | Pacific/Auckland | instantaneousDataColumns | D-E                       | 2026-12-01 01:00:00
					simple | Pacific/Auckland | accumulatingDataColumns | 5                          | 2026-12-01 01:00:00
					simple | -                | dateFormat              | yyyy-MM-dd HH:mm:ssX       | 2026-12-01 01:00:00Z
					""")
	public void valid(String name, @Nullable String timeZoneId, @Nullable String key,
			@Nullable String value, String date) throws Exception {
		// GIVEN
		final var config = config(name, timeZoneId, key, value);

		// WHEN
		final List<String> messages = validate(name, config);

		// THEN
		then(messages).as("Nothing rejected").isEmpty();
		then(read(name, config, date)).as("Import works").hasSize(1);
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', nullValues = "-", textBlock = """
			Pacific/Auckland | M/d/yy h:mm a
			Pacific/Auckland | d MMMM yyyy HH:mm
			-                | yyyy-MM-dd HH:mm z
			-                | EEE MMM dd HH:mm:ss zzz yyyy
			-                | yyyy-MM-dd HH:mm OOOO
			""")
	public void valid_dateFormatWithText(@Nullable String timeZoneId, String dateFormat) {
		// the text in the data depends on the locale, so do not read any here
		then(validate(BASIC, config(BASIC, timeZoneId, "dateFormat", dateFormat)))
				.as("Date format supported").isEmpty();
	}

	@ParameterizedTest
	@CsvSource(textBlock = """
			basic
			simple
			""")
	public void headerRowCount_notNumber(String name) {
		// GIVEN
		final var config = config(name, TIME_ZONE, "headerRowCount", "abc");

		// WHEN
		final List<String> messages = validate(name, config);

		// THEN
		then(messages).as("Setting rejected, instead of using the default value")
				.containsExactly("The Skip Rows setting [abc] is not valid.");
	}

	@Test
	public void dateColumns_onePartInvalid() {
		// GIVEN
		final var config = config(BASIC, TIME_ZONE, "dateColumnsValue", "4,#");

		// WHEN
		final List<String> messages = validate(BASIC, config);

		// THEN
		then(messages).as("Setting rejected, instead of using the default value")
				.containsExactly("The Date Columns setting [4,#] is not valid.");
	}

	@Test
	public void basic_noDataColumns() {
		// GIVEN
		final var config = config(BASIC, TIME_ZONE, "instantaneousDataColumn", "0");
		config.getServiceProps().put("accumulatingDataColumn", "0");
		config.getServiceProps().put("statusDataColumn", "0");

		// WHEN
		final List<String> messages = validate(BASIC, config);

		// THEN
		then(messages).as("A data column is required").containsExactly(
				"At least one Instantaneous, Accumulating, or Status Data Column setting is required.");
	}

	@Test
	public void severalProblems() {
		// GIVEN
		final var config = config(BASIC, "Foo/Bar", "nodeIdColumn", "0");
		config.getServiceProps().put("sourceIdColumn", "");

		// WHEN
		final List<String> messages = validate(BASIC, config);

		// THEN
		// @formatter:off
		then(messages)
			.as("All problems reported")
			.containsExactlyInAnyOrder(
				  "The Node Column setting [0] is not valid."
				, "The Source Column setting is required."
				, "The time zone [Foo/Bar] is not supported."
			)
			;
		// @formatter:on
	}

	@Test
	public void noSettings() {
		// GIVEN
		final var config = new BasicInputConfiguration(TEST_USER_ID);
		config.setTimeZoneId(TIME_ZONE);

		// THEN
		then(validate(BASIC, config)).as("Defaults are valid").isEmpty();
	}

}
