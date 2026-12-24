/* ==================================================================
 * DatumMaintenanceBiz.java - 10/04/2019 8:56:08 am
 *
 * Copyright 2019 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.datum.biz;

import java.util.List;
import org.jspecify.annotations.Nullable;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumFilter;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumKindPK;
import net.solarnetwork.central.datum.domain.StaleAggregateDatum;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.SortDescriptor;

/**
 * API for datum maintenance tasks.
 *
 * @author matt
 * @version 1.3
 * @since 1.38
 */
public interface DatumMaintenanceBiz {

	/**
	 * Mark a set of datum aggregate data as "stale" so the aggregates are
	 * re-processed.
	 *
	 * <p>
	 * The given criteria defines which data should be marked as stale.
	 * </p>
	 *
	 * @param criteria
	 *        the criteria of datum to mark stale, with a source ID and either
	 *        both a start and end date or both a local start and end date
	 * @throws net.solarnetwork.central.ValidationException
	 *         if {@code criteria} does not have a source ID or a complete date
	 *         range
	 */
	void markDatumAggregatesStale(GeneralNodeDatumFilter criteria);

	/**
	 * Find stale aggregate records matching a search criteria.
	 *
	 * @param criteria
	 *        the criteria
	 * @param sortDescriptors
	 *        the optional sort descriptors
	 * @param offset
	 *        an optional result offset
	 * @param max
	 *        an optional maximum number of returned results
	 * @return the results, never {@code null}
	 * @since 1.1
	 */
	FilterResults<StaleAggregateDatum, GeneralNodeDatumKindPK> findStaleAggregateDatum(
			GeneralNodeDatumFilter criteria, @Nullable List<SortDescriptor> sortDescriptors,
			@Nullable Long offset, @Nullable Integer max);
}
