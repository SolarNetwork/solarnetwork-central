/* ==================================================================
 * AuditDatumEntityRollupTests.java - 21/11/2020 7:04:33 am
 *
 * Copyright 2020 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.datum.v2.dao.test;

import static java.time.Instant.EPOCH;
import static net.solarnetwork.central.datum.v2.dao.AuditDatumEntityRollup.accumulativeAuditDatumRollup;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.instanceOf;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import net.solarnetwork.central.datum.v2.dao.AuditDatumEntityRollup;
import net.solarnetwork.codec.jackson.JsonUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Test cases for the {@link AuditDatumEntityRollup} class.
 *
 * @author matt
 * @version 2.2
 */
public class AuditDatumEntityRollupTests {

	public ObjectMapper objectMapper() {
		return JsonMapper.builder()
				.changeDefaultPropertyInclusion(incl -> incl.withValueInclusion(Include.NON_NULL))
				.changeDefaultPropertyInclusion(incl -> incl.withContentInclusion(Include.NON_NULL))
				.enable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
				.disable(DateTimeFeature.WRITE_DATE_TIMESTAMPS_AS_NANOSECONDS).build();
	}

	@Test
	public void jsonPropertyOrder() throws Exception {
		AuditDatumEntityRollup c = accumulativeAuditDatumRollup(null, null, EPOCH, 1L, 2L, 3, 4);
		String json = JsonUtils.getJSONString(c, null);
		assertThat("JSON", json, equalTo("""
				{"aggregation":"RunningTotal","datumTotalCount":10,"datumCount":1,"datumHourlyCount":2\
				,"datumDailyCount":3,"datumMonthlyCount":4}"""));
	}

	@Test
	public void jsonPropertyOrder_fifteenMinute() throws Exception {
		// GIVEN
		AuditDatumEntityRollup c = accumulativeAuditDatumRollup(null, null, EPOCH, 1L, 2L, 3, 4, 5L);

		// WHEN
		String json = JsonUtils.getJSONString(c, null);

		// THEN
		// @formatter:off
		then(json)
			.as("15 minute count follows the raw count, and is in the total")
			.isEqualTo("""
				{"aggregation":"RunningTotal","datumTotalCount":15,"datumCount":1\
				,"datumFifteenMinuteCount":5,"datumHourlyCount":2,"datumDailyCount":3\
				,"datumMonthlyCount":4}""")
			;
		// @formatter:on
	}

	@Test
	public void totalCount_fifteenMinute() {
		// GIVEN
		AuditDatumEntityRollup c = AuditDatumEntityRollup.monthlyAuditDatumRollup(1L, "a", EPOCH, 1L, 3L,
				5, 7, 100L, 200L, 300L, 400L, 9L);

		// THEN
		// @formatter:off
		then(c)
			.as("15 minute count stored")
			.returns(9L, from(AuditDatumEntityRollup::getDatumFifteenMinuteCount))
			.as("Total count includes the 15 minute count, not the I/O counts")
			.returns(25L, from(AuditDatumEntityRollup::getDatumTotalCount))
			;
		// @formatter:on
	}

	@Test
	public void fifteenMinute_absentFromOlderFactories() {
		// GIVEN
		AuditDatumEntityRollup c = accumulativeAuditDatumRollup(null, null, EPOCH, 1L, 3L, 5, 7);

		// THEN
		// @formatter:off
		then(c)
			.as("No 15 minute count")
			.returns(null, from(AuditDatumEntityRollup::getDatumFifteenMinuteCount))
			.as("Total count of the other counts")
			.returns(16L, from(AuditDatumEntityRollup::getDatumTotalCount))
			;
		// @formatter:on
	}

	@Test
	public void serializeJsonPrimaryKeyProperties() throws Exception {
		// given
		Instant ts = Instant.ofEpochMilli(1408665600000L);
		AuditDatumEntityRollup c = accumulativeAuditDatumRollup(100L, "test.source", ts, 1L, 2L, 3, 4);

		// when
		JsonNode tree = objectMapper().valueToTree(c);
		Map<String, Object> data = JsonUtils.getStringMapFromTree(tree);

		// then
		assertThat("Timestamp", data.get("ts"), instanceOf(Number.class));
		assertThat("Timestamp value", ((Number) data.get("ts")).longValue(), equalTo(1408665600000L));
		assertThat("Node ID", data.get("nodeId"), instanceOf(Number.class));
		assertThat("Node ID value", ((Number) data.get("nodeId")).longValue(), equalTo(100L));
		assertThat("Source ID value", data.get("sourceId"), equalTo("test.source"));
	}

	@Test
	public void totalCount_allNull() {
		AuditDatumEntityRollup c = accumulativeAuditDatumRollup(null, null, EPOCH, null, null, null,
				null);
		assertThat("Total count", c.getDatumTotalCount(), equalTo(0L));
	}

	@Test
	public void totalCount_datum() {
		AuditDatumEntityRollup c = accumulativeAuditDatumRollup(null, null, EPOCH, 1L, null, null, null);
		assertThat("Total count", c.getDatumTotalCount(), equalTo(1L));
	}

	@Test
	public void totalCount_datumAndHourly() {
		AuditDatumEntityRollup c = accumulativeAuditDatumRollup(null, null, EPOCH, 1L, 3L, null, null);
		assertThat("Total count", c.getDatumTotalCount(), equalTo(4L));
	}

	@Test
	public void totalCount_datumAndHourlyAndDaily() {
		AuditDatumEntityRollup c = accumulativeAuditDatumRollup(null, null, EPOCH, 1L, 3L, 5, null);
		assertThat("Total count", c.getDatumTotalCount(), equalTo(9L));
	}

	@Test
	public void totalCount_datumAndHourlyAndDailyAndMonthly() {
		AuditDatumEntityRollup c = accumulativeAuditDatumRollup(null, null, EPOCH, 1L, 3L, 5, 7);
		assertThat("Total count", c.getDatumTotalCount(), equalTo(16L));
	}

}
