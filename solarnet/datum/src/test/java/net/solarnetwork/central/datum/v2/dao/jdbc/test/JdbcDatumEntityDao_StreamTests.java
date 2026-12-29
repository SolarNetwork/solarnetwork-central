/* ==================================================================
 * JdbcDatumEntityDao_StreamTests.java - 29/12/2026 4:20:00 pm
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

package net.solarnetwork.central.datum.v2.dao.jdbc.test;

import static net.solarnetwork.central.datum.v2.dao.jdbc.test.DatumTestUtils.populateBasicDatumStream;
import static net.solarnetwork.dao.StreamDatumFilteredResultsProcessor.METADATA_PROVIDER_ATTR;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;
import java.time.Duration;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessException;
import net.solarnetwork.central.datum.dao.jdbc.test.BaseDatumJdbcTestSupport;
import net.solarnetwork.central.datum.v2.dao.BasicDatumCriteria;
import net.solarnetwork.central.datum.v2.dao.jdbc.JdbcDatumEntityDao;
import net.solarnetwork.dao.StreamDatumFilteredResultsProcessor;

/**
 * Test cases for the way {@link JdbcDatumEntityDao} starts streaming results.
 *
 * <p>
 * A processor that writes a response starts it in its {@code start()} method,
 * so an error in the query must happen before that, or it cannot be returned to
 * the client anymore.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
public class JdbcDatumEntityDao_StreamTests extends BaseDatumJdbcTestSupport {

	private static final ZonedDateTime START = ZonedDateTime.of(2020, 10, 1, 0, 0, 0, 0, ZoneOffset.UTC);

	@Mock
	private StreamDatumFilteredResultsProcessor processor;

	private JdbcDatumEntityDao dao;
	private BasicDatumCriteria filter;

	@BeforeEach
	public void setup() {
		dao = new JdbcDatumEntityDao(jdbcTemplate);
		populateBasicDatumStream(jdbcTemplate, log, 1L, "s1", "foo", START, Duration.ofMinutes(30), 4);
		filter = new BasicDatumCriteria();
		filter.setNodeId(1L);
		filter.setSourceId("s1");
		filter.setStartDate(START.toInstant());
		filter.setEndDate(START.plusDays(1).toInstant());
	}

	@Test
	public void findFilteredStream() throws Exception {
		// WHEN
		dao.findFilteredStream(filter, processor);

		// THEN
		final InOrder order = inOrder(processor);
		then(processor).should(order).start(isNull(), isNull(), isNull(),
				argThat(a -> a.containsKey(METADATA_PROVIDER_ATTR)));
		then(processor).should(order, times(4)).handleResultItem(any());
		then(processor).shouldHaveNoMoreInteractions();
	}

	@Test
	public void findFilteredStream_noResults() throws Exception {
		// GIVEN
		filter.setStartDate(START.plusDays(1).toInstant());
		filter.setEndDate(START.plusDays(2).toInstant());

		// WHEN
		dao.findFilteredStream(filter, processor);

		// THEN
		then(processor).should().start(isNull(), isNull(), isNull(),
				argThat(a -> a.containsKey(METADATA_PROVIDER_ATTR)));
		then(processor).shouldHaveNoMoreInteractions();
	}

	@Test
	public void findFilteredStream_queryFails() {
		// GIVEN
		// the metadata query works, but the datum query does not (rolled back after the test)
		jdbcTemplate.execute("ALTER TABLE solardatm.da_datm RENAME COLUMN data_i TO data_x");

		// WHEN
		// @formatter:off
		thenExceptionOfType(DataAccessException.class)
			.as("Query error thrown")
			.isThrownBy(() -> {
				dao.findFilteredStream(filter, processor);
			})
			;
		// @formatter:on

		// THEN
		then(processor).shouldHaveNoInteractions();
	}

}
