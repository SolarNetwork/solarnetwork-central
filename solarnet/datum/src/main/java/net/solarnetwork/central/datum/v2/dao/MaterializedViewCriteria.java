/* ==================================================================
 * MaterializedViewCriteria.java - 10/12/2026 7:14:21 am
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

package net.solarnetwork.central.datum.v2.dao;

/**
 * Search criteria for queries that can read aggregates stored ahead of time.
 *
 * <p>
 * Stored aggregates are updated some time after the datum they are computed
 * from change, so a query that reads them can return values that are out of
 * date until then.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public interface MaterializedViewCriteria {

	/**
	 * Get the "recalculate aggregate" flag.
	 *
	 * <p>
	 * When {@code true}, aggregates are computed from the datum when the query
	 * runs, rather than read from the stored aggregates, so the results cannot
	 * be out of date. This costs more, so is meant for queries that must not
	 * return stale values. A query implementation is free to ignore this for
	 * aggregation levels it does not compute when the query runs.
	 * </p>
	 *
	 * @return {@code true} to compute aggregates from the datum rather than
	 *         read stored aggregates
	 */
	boolean isRecalculateAggregate();

}
