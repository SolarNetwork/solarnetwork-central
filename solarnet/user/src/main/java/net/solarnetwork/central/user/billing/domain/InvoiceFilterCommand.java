/* ==================================================================
 * InvoiceFilterCommand.java - 25/08/2017 3:03:31 PM
 *
 * Copyright 2017 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.billing.domain;

import java.io.Serial;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;
import jakarta.validation.constraints.PositiveOrZero;
import net.solarnetwork.central.support.FilterSupport;
import net.solarnetwork.domain.MutableSortDescriptor;
import net.solarnetwork.domain.SortDescriptor;

/**
 * Filter support for invoice actions.
 *
 * @author matt
 * @version 1.4
 */
public class InvoiceFilterCommand extends FilterSupport implements InvoiceFilter {

	@Serial
	private static final long serialVersionUID = -1664006438848339711L;

	private @Nullable List<MutableSortDescriptor> sorts;

	@PositiveOrZero
	private @Nullable Long offset = 0L;

	@PositiveOrZero
	private @Nullable Integer max;

	private @Nullable Boolean unpaid;
	private @Nullable Boolean includeConsolidated;

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + ((max == null) ? 0 : max.hashCode());
		result = prime * result + ((offset == null) ? 0 : offset.hashCode());
		result = prime * result + ((sorts == null) ? 0 : sorts.hashCode());
		result = prime * result + ((unpaid == null) ? 0 : unpaid.hashCode());
		result = prime * result + ((includeConsolidated == null) ? 0 : includeConsolidated.hashCode());
		return result;
	}

	@Override
	public boolean equals(@Nullable Object obj) {
		if ( this == obj ) {
			return true;
		}
		if ( !super.equals(obj) || !(obj instanceof InvoiceFilterCommand other) ) {
			return false;
		}
		if ( max == null ) {
			if ( other.max != null ) {
				return false;
			}
		} else if ( !max.equals(other.max) ) {
			return false;
		}
		if ( offset == null ) {
			if ( other.offset != null ) {
				return false;
			}
		} else if ( !offset.equals(other.offset) ) {
			return false;
		}
		if ( sorts == null ) {
			if ( other.sorts != null ) {
				return false;
			}
		} else if ( !sorts.equals(other.sorts) ) {
			return false;
		}
		if ( unpaid == null ) {
			if ( other.unpaid != null ) {
				return false;
			}
		} else if ( !unpaid.equals(other.unpaid) ) {
			return false;
		}
		if ( includeConsolidated == null ) {
			return other.includeConsolidated == null;
		}
		return includeConsolidated.equals(other.includeConsolidated);
	}

	/**
	 * Get the mutable sort descriptors.
	 *
	 * @return the sort descriptors, or {@code null}
	 */
	public final @Nullable List<MutableSortDescriptor> getSorts() {
		return sorts;
	}

	/**
	 * Set the mutable sort descriptors.
	 *
	 * @param sorts
	 *        the sort descriptors to se
	 */
	public final void setSorts(@Nullable List<MutableSortDescriptor> sorts) {
		this.sorts = sorts;
	}

	/**
	 * Get the sort descriptors.
	 *
	 * <p>
	 * This returns a copy of the {@code sorts} list or an empty list if that is
	 * {@code null}.
	 * </p>
	 *
	 * @return the sort descriptors, never {@code null}
	 */
	public final List<SortDescriptor> getSortDescriptors() {
		if ( sorts == null ) {
			return new ArrayList<>(2);
		}
		return new ArrayList<>(sorts);
	}

	/**
	 * Get the result starting offset.
	 *
	 * @return the starting offset, or {@code null} for no offset
	 */
	public final @Nullable Long getOffset() {
		return offset;
	}

	/**
	 * Set the result starting offset.
	 *
	 * @param offset
	 *        the offset to set; must not be negative
	 */
	public final void setOffset(@Nullable Long offset) {
		this.offset = offset;
	}

	/**
	 * Get the maximum desired results.
	 *
	 * @return the maximum desired result count
	 */
	public final @Nullable Integer getMax() {
		return max;
	}

	/**
	 * Set the maximum desired results.
	 *
	 * @param max
	 *        the maximum desired result count, or {@code null} for no limit;
	 *        must not be negative
	 */
	public final void setMax(@Nullable Integer max) {
		this.max = max;
	}

	@Override
	public final @Nullable Boolean getUnpaid() {
		return unpaid;
	}

	/**
	 * Set the unpaid criteria.
	 *
	 * @param unpaid
	 *        the unpaid value to limit the results to
	 */
	public final void setUnpaid(@Nullable Boolean unpaid) {
		this.unpaid = unpaid;
	}

	@Override
	public final @Nullable Boolean getIncludeConsolidated() {
		return includeConsolidated;
	}

	/**
	 * Set the include consolidated invoices flag.
	 *
	 * @param includeConsolidated
	 *        {@code true} to include consolidated invoices in place of the
	 *        invoices they are made of
	 * @since 1.3
	 */
	public final void setIncludeConsolidated(@Nullable Boolean includeConsolidated) {
		this.includeConsolidated = includeConsolidated;
	}

}
