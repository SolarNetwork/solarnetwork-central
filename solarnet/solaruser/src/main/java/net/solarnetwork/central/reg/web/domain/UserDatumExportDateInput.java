/* ==================================================================
 * UserDatumExportDateInput.java - 28/12/2026 11:00:00 pm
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

package net.solarnetwork.central.reg.web.domain;

import org.jspecify.annotations.Nullable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Input DTO for the date a datum export continues from.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("MultipleNullnessAnnotations")
public final class UserDatumExportDateInput {

	@NotNull
	@NotBlank
	private @Nullable String startingExportDate;

	/**
	 * Constructor.
	 */
	public UserDatumExportDateInput() {
		super();
	}

	/**
	 * Get the starting export date.
	 *
	 * @return the date, with an optional time, in the time zone of the account
	 */
	public @Nullable String getStartingExportDate() {
		return startingExportDate;
	}

	/**
	 * Set the starting export date.
	 *
	 * @param startingExportDate
	 *        the date to set, with an optional time, in the time zone of the
	 *        account
	 */
	public void setStartingExportDate(@Nullable String startingExportDate) {
		this.startingExportDate = startingExportDate;
	}

}
