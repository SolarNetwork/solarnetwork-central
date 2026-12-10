/* ==================================================================
 * BasicDatumCriteriaTests.java - 10/12/2026 11:30:00 am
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

package net.solarnetwork.central.datum.v2.dao.test;

import static org.assertj.core.api.BDDAssertions.then;
import org.junit.jupiter.api.Test;
import net.solarnetwork.central.common.dao.BasicCoreCriteria;
import net.solarnetwork.central.datum.v2.dao.BasicDatumCriteria;
import net.solarnetwork.central.datum.v2.dao.MaterializedViewCriteria;
import net.solarnetwork.domain.datum.Aggregation;

/**
 * Test cases for the {@link BasicDatumCriteria} class.
 *
 * @author matt
 * @version 1.0
 */
public class BasicDatumCriteriaTests {

	/** Criteria of another type that asks to recalculate aggregates. */
	private static final class RecalculatingCriteria extends BasicCoreCriteria
			implements MaterializedViewCriteria {

		@Override
		public boolean isRecalculateAggregate() {
			return true;
		}

	}

	@Test
	public void recalculateAggregate_default() {
		// WHEN
		BasicDatumCriteria c = new BasicDatumCriteria();

		// THEN
		// @formatter:off
		then(c.isRecalculateAggregate())
			.as("Stored aggregates read by default")
			.isFalse()
			;
		// @formatter:on
	}

	@Test
	public void recalculateAggregate_copy() {
		// GIVEN
		BasicDatumCriteria c = new BasicDatumCriteria();
		c.setAggregation(Aggregation.FifteenMinute);
		c.setRecalculateAggregate(true);

		// WHEN
		BasicDatumCriteria copy = BasicDatumCriteria.copy(c);
		BasicDatumCriteria clone = c.clone();

		// THEN
		// @formatter:off
		then(copy)
			.as("Copy recalculates")
			.returns(true, BasicDatumCriteria::isRecalculateAggregate)
			.as("Copy equal")
			.isEqualTo(c)
			;
		then(clone)
			.as("Clone recalculates")
			.returns(true, BasicDatumCriteria::isRecalculateAggregate)
			.as("Clone equal")
			.isEqualTo(c)
			;
		// @formatter:on
	}

	@Test
	public void recalculateAggregate_copyFromOtherCriteria() {
		// GIVEN
		RecalculatingCriteria other = new RecalculatingCriteria();
		BasicDatumCriteria c = new BasicDatumCriteria();

		// WHEN
		c.copyFrom(other);

		// THEN
		// @formatter:off
		then(c.isRecalculateAggregate())
			.as("Recalculate copied from other criteria")
			.isTrue()
			;
		// @formatter:on
	}

	@Test
	public void recalculateAggregate_equals() {
		// GIVEN
		BasicDatumCriteria c1 = new BasicDatumCriteria();
		c1.setAggregation(Aggregation.FifteenMinute);
		BasicDatumCriteria c2 = c1.clone();

		// WHEN
		c2.setRecalculateAggregate(true);

		// THEN
		// @formatter:off
		then(c2)
			.as("Criteria that differ only in recalculating are not equal")
			.isNotEqualTo(c1)
			.as("Recalculating in string")
			.asString()
			.contains("recalculateAggregate=true")
			;
		// @formatter:on
	}

}
