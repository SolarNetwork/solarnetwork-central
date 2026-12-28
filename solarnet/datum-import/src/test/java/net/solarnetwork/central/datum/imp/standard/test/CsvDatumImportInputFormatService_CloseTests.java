/* ==================================================================
 * CsvDatumImportInputFormatService_CloseTests.java - 29/12/2026 1:32:51 pm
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
import java.io.ByteArrayInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.core.io.ByteArrayResource;
import net.solarnetwork.central.datum.imp.biz.DatumImportInputFormatService;
import net.solarnetwork.central.datum.imp.biz.DatumImportInputFormatService.ImportContext;
import net.solarnetwork.central.datum.imp.domain.BasicInputConfiguration;
import net.solarnetwork.central.datum.imp.standard.BasicCsvDatumImportInputFormatService;
import net.solarnetwork.central.datum.imp.standard.SimpleCsvDatumImportInputFormatService;
import net.solarnetwork.central.datum.imp.support.BasicDatumImportResource;

/**
 * Test cases for closing the data the CSV input formats read.
 *
 * @author matt
 * @version 1.0
 */
public class CsvDatumImportInputFormatService_CloseTests {

	private static final byte[] DATA = """
			node,source,date,w
			1,a,2026-12-01 01:00:00,{}
			1,a,2026-12-01 02:00:00,{}
			""".getBytes(UTF_8);

	private static Stream<DatumImportInputFormatService> services() {
		return Stream.of(new BasicCsvDatumImportInputFormatService(),
				new SimpleCsvDatumImportInputFormatService());
	}

	@ParameterizedTest
	@MethodSource("services")
	public void dataClosedWithContext(DatumImportInputFormatService service) throws IOException {
		// GIVEN
		final var open = new AtomicInteger();
		final var data = new ByteArrayResource(DATA) {

			@Override
			public InputStream getInputStream() throws IOException {
				open.incrementAndGet();
				return new FilterInputStream(new ByteArrayInputStream(DATA)) {

					private boolean closed = false;

					@Override
					public void close() throws IOException {
						if ( !closed ) {
							closed = true;
							open.decrementAndGet();
						}
					}
				};
			}
		};

		final var config = new BasicInputConfiguration(-1L);
		config.setTimeZoneId("UTC");
		config.setServiceProps(Map.of("instantaneousDataColumns", "4"));

		// WHEN
		try (ImportContext ctx = service.createImportContext(config,
				new BasicDatumImportResource(data, "text/csv"), null)) {
			// read only the first datum, twice
			ctx.iterator().next();
			ctx.iterator().next();
			then(open).as("Data opened for each iterator").hasValue(2);
		}

		// THEN
		then(open).as("Data closed with context").hasValue(0);
	}

}
