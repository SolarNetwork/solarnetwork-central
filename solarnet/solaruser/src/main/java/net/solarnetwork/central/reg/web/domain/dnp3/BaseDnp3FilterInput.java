/* ==================================================================
 * BaseDnp3FilterInput.java - 2/01/2027 11:30:00 am
 *
 * Copyright 2027 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.reg.web.domain.dnp3;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.dnp3.dao.BasicFilter;

/**
 * Base class for the search criteria of DNP3 objects to update.
 *
 * <p>
 * Without any criteria everything in the account is updated. So anything that
 * looks like a criterion, but would not limit what is updated, is refused: a
 * property that is not known, a {@code null}, also in a list, and an empty
 * list.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public abstract class BaseDnp3FilterInput {

	private final Set<String> unknownCriteria = new LinkedHashSet<>(2);

	@Schema(description = "`true` to match only what is enabled, or `false` for only what is disabled.")
	@JsonSetter(nulls = Nulls.FAIL)
	private @Nullable Boolean enabled;

	/**
	 * Get the criteria as a filter.
	 *
	 * @return the filter
	 * @throws IllegalArgumentException
	 *         if any criterion is not known, or an empty list
	 */
	public final BasicFilter toFilter() {
		if ( !unknownCriteria.isEmpty() ) {
			throw new IllegalArgumentException("These criteria are not supported: %s."
					.formatted(String.join(", ", unknownCriteria)));
		}
		final BasicFilter filter = new BasicFilter();
		populateFilter(filter);
		return filter;
	}

	/**
	 * Populate the criteria onto a filter.
	 *
	 * @param filter
	 *        the filter to populate
	 */
	protected void populateFilter(BasicFilter filter) {
		filter.setEnabled(enabled);
	}

	/**
	 * Combine the values of a criterion that can be given as one value, as a
	 * list, or both.
	 *
	 * @param <T>
	 *        the value type
	 * @param listName
	 *        the property name of the list
	 * @param one
	 *        the single value
	 * @param several
	 *        the list of values
	 * @return all values, or an empty list if there are none
	 * @throws IllegalArgumentException
	 *         if {@code several} is empty
	 */
	protected static <T> List<T> values(String listName, @Nullable T one, @Nullable List<T> several) {
		if ( several != null && several.isEmpty() ) {
			throw new IllegalArgumentException("The %s list must not be empty.".formatted(listName));
		}
		final List<T> result = new ArrayList<>(several != null ? several.size() + 1 : 1);
		if ( one != null ) {
			result.add(one);
		}
		if ( several != null ) {
			result.addAll(several);
		}
		return result;
	}

	/**
	 * Remember a property that is not a criterion.
	 *
	 * @param name
	 *        the property name
	 * @param value
	 *        the value
	 */
	@JsonAnySetter
	public final void addUnknownCriterion(String name,
			@SuppressWarnings("UnusedVariable") @Nullable Object value) {
		unknownCriteria.add(name);
	}

	/**
	 * Get the enabled flag.
	 *
	 * @return the flag to match
	 */
	public final @Nullable Boolean getEnabled() {
		return enabled;
	}

	/**
	 * Set the enabled flag.
	 *
	 * @param enabled
	 *        the flag to match
	 */
	public final void setEnabled(@Nullable Boolean enabled) {
		this.enabled = enabled;
	}

}
