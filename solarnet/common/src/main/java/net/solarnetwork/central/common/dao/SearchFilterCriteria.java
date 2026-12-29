/* ==================================================================
 * SearchFilterCriteria.java - 11/12/2020 5:13:18 pm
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

package net.solarnetwork.central.common.dao;

import org.jspecify.annotations.Nullable;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.support.SearchFilterUtils;
import net.solarnetwork.util.SearchFilter;

/**
 * Search criteria using a search filter.
 * 
 * <p>
 * See {@link net.solarnetwork.util.SearchFilter} for an LDAP-inspired search
 * filter style.
 * </p>
 * 
 * @author matt
 * @version 2.2
 */
public interface SearchFilterCriteria {

	/**
	 * Get the search filter.
	 * 
	 * <p>
	 * The actual syntax of this search filter is not defined by this API, and
	 * is implementation and context specific.
	 * </p>
	 * 
	 * @return the search filter
	 */
	@Nullable
	String getSearchFilter();

	/**
	 * Test if a search filter value is present.
	 * 
	 * @return {@literal true} if the search filter is not empty
	 */
	default boolean hasSearchFilterCriteria() {
		return (getSearchFilter() != null && !getSearchFilter().isEmpty());
	}

	/**
	 * Parse the search filter string into a {@link SearchFilter} instance.
	 * 
	 * @return the instance, or {@code null} if no search filter is defined
	 * @throws ValidationException
	 *         if the search filter is not valid
	 */
	default @Nullable SearchFilter toSearchFilter() {
		return SearchFilterUtils.parseSearchFilter(getSearchFilter());
	}

	/**
	 * Get the search filter.
	 * 
	 * <p>
	 * This method is designed to be used after a call to
	 * {@link #hasSearchFilterCriteria()} returns {@code true}, to avoid
	 * nullness warnings.
	 * </p>
	 * 
	 * @return the first source ID (presumed non-null)
	 * @since 2.1
	 */
	@SuppressWarnings("NullAway")
	default String searchFilter() {
		return getSearchFilter();
	}

}
