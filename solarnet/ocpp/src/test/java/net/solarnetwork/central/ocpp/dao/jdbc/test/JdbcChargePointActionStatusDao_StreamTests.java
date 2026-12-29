/* ==================================================================
 * JdbcChargePointActionStatusDao_StreamTests.java - 29/12/2026 4:20:00 pm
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

package net.solarnetwork.central.ocpp.dao.jdbc.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;
import java.sql.Timestamp;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessException;
import net.solarnetwork.central.ocpp.dao.BasicOcppCriteria;
import net.solarnetwork.central.ocpp.dao.jdbc.JdbcChargePointActionStatusDao;
import net.solarnetwork.central.ocpp.domain.ChargePointActionStatus;
import net.solarnetwork.central.test.AbstractJUnit5JdbcDaoTestSupport;
import net.solarnetwork.central.test.CommonDbTestUtils;
import net.solarnetwork.dao.FilteredResultsProcessor;

/**
 * Test cases for the way {@link JdbcChargePointActionStatusDao} streams
 * results.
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
public class JdbcChargePointActionStatusDao_StreamTests extends AbstractJUnit5JdbcDaoTestSupport {

	@Mock
	private FilteredResultsProcessor<ChargePointActionStatus> processor;

	private JdbcChargePointActionStatusDao dao;
	private BasicOcppCriteria filter;

	@BeforeEach
	public void setup() {
		dao = new JdbcChargePointActionStatusDao(jdbcTemplate);
		filter = new BasicOcppCriteria();
		filter.setUserId(CommonDbTestUtils.insertUser(jdbcTemplate));
		setupTestNode();
		setupTestUserNode(filter.getUserId(), TEST_NODE_ID);
	}

	private void insert() {
		final Long chargerId = randomLong();
		jdbcTemplate.update("""
				INSERT INTO solarev.ocpp_charge_point (id, user_id, node_id, ident, vendor, model)
				VALUES (?, ?, ?, ?, 'Test', 'Test')
				""", chargerId, filter.getUserId(), TEST_NODE_ID, randomString());
		jdbcTemplate.update(
				"""
						INSERT INTO solarev.ocpp_charge_point_action_status (user_id, cp_id, evse_id, conn_id, action, msg_id, ts)
						VALUES (?, ?, 1, 1, ?, ?, ?)
						""",
				filter.getUserId(), chargerId, "Test", "1", Timestamp.from(Instant.now()));
	}

	@Test
	public void findFilteredStream() throws Exception {
		// GIVEN
		insert();
		insert();

		// WHEN
		dao.findFilteredStream(filter, processor, null, null, null);

		// THEN
		final InOrder order = inOrder(processor);
		then(processor).should(order).start(any(), any(), any(), any());
		then(processor).should(order, times(2)).handleResultItem(any());
		then(processor).shouldHaveNoMoreInteractions();
	}

	@Test
	public void findFilteredStream_noResults() throws Exception {
		// WHEN
		dao.findFilteredStream(filter, processor, null, null, null);

		// THEN
		then(processor).should().start(any(), any(), any(), any());
		then(processor).shouldHaveNoMoreInteractions();
	}

	@Test
	public void findFilteredStream_queryFails() {
		// GIVEN
		// every query fails once a transaction has failed
		thenExceptionOfType(DataAccessException.class)
				.isThrownBy(() -> jdbcTemplate.execute("SELECT 1/0"));

		// WHEN
		// @formatter:off
		thenExceptionOfType(DataAccessException.class)
			.as("Query error thrown")
			.isThrownBy(() -> {
				dao.findFilteredStream(filter, processor, null, null, null);
			})
			;
		// @formatter:on

		// THEN
		then(processor).shouldHaveNoInteractions();
	}

}
