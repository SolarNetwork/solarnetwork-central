/* ==================================================================
 * DatumRecordCountsTests.java - 11/07/2018 1:13:21 PM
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

package net.solarnetwork.central.user.datum.expire.domain.test;

import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.MatcherAssert.assertThat;
import org.junit.jupiter.api.Test;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import net.solarnetwork.central.datum.domain.DatumRecordCounts;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

/**
 * Test cases for the {@link DatumRecordCounts} class.
 * 
 * @author matt
 * @version 1.1
 */
public class DatumRecordCountsTests {

	public ObjectMapper objectMapper() {
		return JsonMapper.builder()
				.changeDefaultPropertyInclusion(incl -> incl.withValueInclusion(Include.NON_NULL))
				.changeDefaultPropertyInclusion(incl -> incl.withContentInclusion(Include.NON_NULL))
				.build();
	}

	@Test
	public void testJsonPropertyOrder() throws Exception {
		DatumRecordCounts c = new DatumRecordCounts(1L, 2L, 3, 4);
		String json = objectMapper().writeValueAsString(c);
		assertThat("JSON", json, equalTo(
				"{\"datumTotalCount\":10,\"datumCount\":1,\"datumHourlyCount\":2,\"datumDailyCount\":3,\"datumMonthlyCount\":4}"));
	}

	@Test
	public void jsonPropertyOrder_fifteenMinute() throws Exception {
		// GIVEN
		DatumRecordCounts c = new DatumRecordCounts(1L, 2L, 3, 4, 5L);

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
	public void totalCount_fifteenMinuteSet() {
		// GIVEN
		DatumRecordCounts c = new DatumRecordCounts(1L, 3L, 5, 7);

		// WHEN
		c.setDatumFifteenMinuteCount(9L);

		// THEN
		// @formatter:off
		then(c)
			.as("15 minute count set")
			.returns(9L, from(DatumRecordCounts::getDatumFifteenMinuteCount))
			.as("Total count includes the 15 minute count")
			.returns(25L, from(DatumRecordCounts::getDatumTotalCount))
			;
		// @formatter:on
	}

	@Test
	public void testTotalCountAllNull() {
		DatumRecordCounts c = new DatumRecordCounts();
		assertThat("Total count", c.getDatumTotalCount(), equalTo(0L));
	}

	@Test
	public void testTotalCountWithDatum() {
		DatumRecordCounts c = new DatumRecordCounts(1L, null, null, null);
		assertThat("Total count", c.getDatumTotalCount(), equalTo(1L));
	}

	@Test
	public void testTotalCountWithDatumAndHourly() {
		DatumRecordCounts c = new DatumRecordCounts(1L, 3L, null, null);
		assertThat("Total count", c.getDatumTotalCount(), equalTo(4L));
	}

	@Test
	public void testTotalCountWithDatumAndHourlyAndDaily() {
		DatumRecordCounts c = new DatumRecordCounts(1L, 3L, 5, null);
		assertThat("Total count", c.getDatumTotalCount(), equalTo(9L));
	}

	@Test
	public void testTotalCountWithDatumAndHourlyAndDailyAndMonthly() {
		DatumRecordCounts c = new DatumRecordCounts(1L, 3L, 5, 7);
		assertThat("Total count", c.getDatumTotalCount(), equalTo(16L));
	}
}
