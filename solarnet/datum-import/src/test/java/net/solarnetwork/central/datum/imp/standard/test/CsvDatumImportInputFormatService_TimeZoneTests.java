/* ==================================================================
 * CsvDatumImportInputFormatService_TimeZoneTests.java - 29/12/2026 2:41:33 pm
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
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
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
 * Test cases for the time zone of the dates the CSV input formats read.
 *
 * @author matt
 * @version 1.0
 */
public class CsvDatumImportInputFormatService_TimeZoneTests {

	private static final List<DatumImportInputFormatService> SERVICES = List.of(
			new BasicCsvDatumImportInputFormatService(), new SimpleCsvDatumImportInputFormatService());

	private static Instant read(DatumImportInputFormatService service, @Nullable String timeZoneId,
			String dateFormat, String date) throws IOException {
		final var config = new BasicInputConfiguration(-1L);
		config.setTimeZoneId(timeZoneId);
		config.setServiceProps(Map.of("dateFormat", dateFormat, "instantaneousDataColumns", "4"));

		final var data = "node,source,date,w\n1,a,%s,{}\n".formatted(date).getBytes(UTF_8);
		try (ImportContext ctx = service.createImportContext(config,
				new BasicDatumImportResource(new ByteArrayResource(data), "text/csv"), null)) {
			final GeneralNodeDatum d = ctx.iterator().next();
			return d.getCreated();
		}
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`', nullValues = "-",
			textBlock = """
					# date without a time zone
					Pacific/Auckland | yyyy-MM-dd HH:mm:ss         | 2026-12-01 01:00:00                  | 2026-11-30T12:00:00Z
					+05:00           | yyyy-MM-dd HH:mm:ss         | 2026-12-01 01:00:00                  | 2026-11-30T20:00:00Z
					Pacific/Auckland | yyyy-MM-dd'T'HH:mm:ss'Z'    | 2026-12-01T01:00:00Z                 | 2026-11-30T12:00:00Z

					# date with an offset or time zone, with and without a time zone for the job
					-                | yyyy-MM-dd HH:mm:ssXXX      | 2026-12-01 01:00:00+00:00            | 2026-12-01T01:00:00Z
					Pacific/Auckland | yyyy-MM-dd HH:mm:ssXXX      | 2026-12-01 01:00:00+00:00            | 2026-12-01T01:00:00Z
					Pacific/Auckland | yyyy-MM-dd HH:mm:ssXXX      | 2026-12-01 01:00:00Z                 | 2026-12-01T01:00:00Z
					Pacific/Auckland | yyyy-MM-dd HH:mm:ssXXX      | 2026-12-01 01:00:00+13:00            | 2026-11-30T12:00:00Z
					Pacific/Auckland | yyyy-MM-dd HH:mm:ssxx       | 2026-12-01 01:00:00-0500             | 2026-12-01T06:00:00Z
					+05:00           | yyyy-MM-dd HH:mm:ssXXX      | 2026-12-01 01:00:00-05:00            | 2026-12-01T06:00:00Z
					-                | yyyy-MM-dd HH:mm:ss VV      | 2026-12-01 01:00:00 America/New_York | 2026-12-01T06:00:00Z
					Pacific/Auckland | yyyy-MM-dd HH:mm:ss VV      | 2026-12-01 01:00:00 America/New_York | 2026-12-01T06:00:00Z

					# optional offset
					Pacific/Auckland | yyyy-MM-dd HH:mm:ss[XXX]    | 2026-12-01 01:00:00                  | 2026-11-30T12:00:00Z
					Pacific/Auckland | yyyy-MM-dd HH:mm:ss[XXX]    | 2026-12-01 01:00:00+00:00            | 2026-12-01T01:00:00Z

					# daylight saving time ends, so 01:30 is there twice and 02:30 does not exist in March
					America/New_York | yyyy-MM-dd HH:mm:ssXXX      | 2026-11-01 01:30:00-04:00            | 2026-11-01T05:30:00Z
					America/New_York | yyyy-MM-dd HH:mm:ssXXX      | 2026-11-01 01:30:00-05:00            | 2026-11-01T06:30:00Z
					America/New_York | yyyy-MM-dd HH:mm:ssXXX      | 2026-03-08 02:30:00+00:00            | 2026-03-08T02:30:00Z
					""")
	public void date(@Nullable String timeZoneId, String dateFormat, String date, Instant expected)
			throws IOException {
		for ( DatumImportInputFormatService service : SERVICES ) {
			then(read(service, timeZoneId, dateFormat, date)).as("Date read by %s", service.getId())
					.isEqualTo(expected);
		}
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', nullValues = "-",
			textBlock = """
					America/New_York | yyyy-MM-dd HH:mm:ss      | 2026-03-08 02:30:00       | Date that cannot exist
					America/New_York | yyyy-MM-dd HH:mm:ss[XXX] | 2026-03-08 02:30:00       | Date that cannot exist
					America/New_York | yyyy-MM-dd HH:mm:ssXXX   | 2026-12-01 01:00:00       | Error parsing date from column 3.
					-                | yyyy-MM-dd HH:mm:ss[XXX] | 2026-12-01 01:00:00       | Error parsing date from column 3.
					America/New_York | yyyy-MM-dd HH:mm:ssXXX   | 2026-13-01 01:00:00+00:00 | Error parsing date from column 3.
					""")
	public void date_invalid(@Nullable String timeZoneId, String dateFormat, String date,
			String expected) {
		for ( DatumImportInputFormatService service : SERVICES ) {
			thenThrownBy(() -> read(service, timeZoneId, dateFormat, date))
					.as("Date refused by %s", service.getId())
					.isInstanceOf(DatumImportValidationException.class).hasMessageStartingWith(expected);
		}
	}

}
