/* ==================================================================
 * AuditDatumRecordCountsTests.java - 12/07/2018 11:54:17 AM
 *
 * Copyright 2018 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.datum.domain.test;

import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.instanceOf;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import net.solarnetwork.central.datum.domain.AuditDatumRecordCounts;
import net.solarnetwork.central.datum.domain.ObjectRecordId;
import net.solarnetwork.central.datum.v2.support.DatumJsonUtils;
import net.solarnetwork.codec.jackson.JsonUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Test cases for the {@link AuditDatumRecordCounts} class.
 *
 * @author matt
 * @version 2.1
 */
public class AuditDatumRecordCountsTests {

	public ObjectMapper objectMapper() {
		return DatumJsonUtils.DATUM_JSON_OBJECT_MAPPER;
	}

	@Test
	public void jsonPropertyOrder() throws Exception {
		AuditDatumRecordCounts c = new AuditDatumRecordCounts(1L, 2L, 3, 4);
		String json = objectMapper().writeValueAsString(c);
		assertThat("JSON", json, equalTo(
				"{\"datumTotalCount\":10,\"datumCount\":1,\"datumHourlyCount\":2,\"datumDailyCount\":3,\"datumMonthlyCount\":4}"));
	}

	@Test
	public void jsonPropertyOrder_fifteenMinute() throws Exception {
		// GIVEN
		AuditDatumRecordCounts c = new AuditDatumRecordCounts(new ObjectRecordId(null, null, null), 1L,
				5L, 2L, 3, 4);

		// WHEN
		String json = objectMapper().writeValueAsString(c);

		// THEN
		// @formatter:off
		then(json)
			.as("15 minute count follows the raw count, and is in the total")
			.isEqualTo("""
				{"datumTotalCount":15,"datumCount":1,"datumFifteenMinuteCount":5\
				,"datumHourlyCount":2,"datumDailyCount":3,"datumMonthlyCount":4}""")
			;
		// @formatter:on
	}

	@Test
	public void copyWithId_fifteenMinute() {
		// GIVEN
		AuditDatumRecordCounts c = new AuditDatumRecordCounts(new ObjectRecordId(1L, "a", null), 1L, 5L,
				2L, 3, 4);
		ObjectRecordId id = new ObjectRecordId(2L, "b", Instant.ofEpochMilli(1408665600000L));

		// WHEN
		AuditDatumRecordCounts result = c.copyWithId(id);

		// THEN
		// @formatter:off
		then(result)
			.as("ID changed")
			.returns(id, from(AuditDatumRecordCounts::getId))
			.as("15 minute count copied")
			.returns(5L, from(AuditDatumRecordCounts::getDatumFifteenMinuteCount))
			.as("Total count copied")
			.returns(15L, from(AuditDatumRecordCounts::getDatumTotalCount))
			;
		// @formatter:on
	}

	@Test
	public void serializeJsonPrimaryKeyProperties() throws Exception {
		// given
		Instant ts = Instant.ofEpochMilli(1408665600000L);
		AuditDatumRecordCounts c = new AuditDatumRecordCounts(
				new ObjectRecordId(100L, "test.source", ts), 1L, 2L, 3, 4);

		// when
		JsonNode tree = objectMapper().valueToTree(c);
		Map<String, Object> data = JsonUtils.getStringMapFromTree(tree);

		// then
		assertThat("Timestamp", data.get("ts"), instanceOf(String.class));
		assertThat("Timestamp value", data.get("ts"), equalTo("2014-08-22 00:00:00Z"));
		assertThat("Node ID", data.get("nodeId"), instanceOf(Number.class));
		assertThat("Node ID value", ((Number) data.get("nodeId")).longValue(), equalTo(100L));
		assertThat("Source ID value", data.get("sourceId"), equalTo("test.source"));
	}

	@Test
	public void totalCountAllNull() {
		AuditDatumRecordCounts c = new AuditDatumRecordCounts(new ObjectRecordId(null, null, null));
		assertThat("Total count", c.getDatumTotalCount(), equalTo(0L));
	}

	@Test
	public void totalCountWithDatum() {
		AuditDatumRecordCounts c = new AuditDatumRecordCounts(1L, null, null, null);
		assertThat("Total count", c.getDatumTotalCount(), equalTo(1L));
	}

	@Test
	public void totalCountWithDatumAndHourly() {
		AuditDatumRecordCounts c = new AuditDatumRecordCounts(1L, 3L, null, null);
		assertThat("Total count", c.getDatumTotalCount(), equalTo(4L));
	}

	@Test
	public void totalCountWithDatumAndHourlyAndDaily() {
		AuditDatumRecordCounts c = new AuditDatumRecordCounts(1L, 3L, 5, null);
		assertThat("Total count", c.getDatumTotalCount(), equalTo(9L));
	}

	@Test
	public void totalCountWithDatumAndHourlyAndDailyAndMonthly() {
		AuditDatumRecordCounts c = new AuditDatumRecordCounts(1L, 3L, 5, 7);
		assertThat("Total count", c.getDatumTotalCount(), equalTo(16L));
	}

}
