/* ==================================================================
 * InvoiceItemResponse.java - 30/12/2026 8:30:00 am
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

package net.solarnetwork.central.reg.web.domain.billing;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.reg.web.domain.UserApiDocs;

/**
 * An item of an invoice.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "InvoiceItem", description = "An item of an invoice.")
@JsonPropertyOrder({ "amount", "created", "currencyCode", "description", "endDate", "ended", "id",
		"itemType", "itemUsageRecords", "localizedAmount", "localizedDescription", "localizedEndDate",
		"localizedStartDate", "localizedTotalUsageAmount", "metadata", "planName", "startDate",
		"timeZoneId", "totalUsageAmount" })
public interface InvoiceItemResponse {

	/**
	 * Get the amount.
	 *
	 * @return the value
	 */
	@Schema(description = "The amount of the item.", example = "5.41")
	BigDecimal getAmount();

	/**
	 * Get the creation date.
	 *
	 * @return the value
	 */
	@Schema(description = "The date the item was made, " + UserApiDocs.TIMESTAMP_FORM + ".",
			example = "2026-11-30 14:00:00Z")
	String getCreated();

	/**
	 * Get the currency code.
	 *
	 * @return the value
	 */
	@Schema(description = "The currency of the `amount`, as an ISO 4217 currency code.", example = "NZD")
	String getCurrencyCode();

	/**
	 * Get the description.
	 *
	 * @return the value
	 */
	@Schema(description = "The same as `planName`.", example = "datum-props-in")
	String getDescription();

	/**
	 * Get the end date.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The day after the last day the item is for, in `YYYY-MM-DD` form.""", example = "2026-12-01")
	String getEndDate();

	/**
	 * Get the end instant.
	 *
	 * @return the value
	 */
	@Schema(description = "The start of the `endDate` in the time zone of the account, "
			+ UserApiDocs.TIMESTAMP_FORM + ".", example = "2026-11-30 11:00:00Z")
	String getEnded();

	/**
	 * Get the ID.
	 *
	 * @return the value
	 */
	@Schema(description = "The ID of the item.", example = "ff89e873-005f-45bc-9cb6-4bd540e1beaf")
	String getId();

	/**
	 * Get the item type.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The type of item. `CREDIT` items use credit of the account, and have a negative
			amount.""", example = "USAGE",
			allowableValues = { "USAGE", "TAX", "CREDIT", "FIXED", "RECURRING" })
	String getItemType();

	/**
	 * Get the item usage records.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The usage the item charges for. Empty for other types of item.""")
	List<InvoiceItemUsageResponse> getItemUsageRecords();

	/**
	 * Get the localized amount.
	 *
	 * @return the value
	 */
	@Schema(description = "The `amount`, to show to people.", example = "$5.41")
	String getLocalizedAmount();

	/**
	 * Get the localized description.
	 *
	 * @return the value
	 */
	@Schema(description = "The name of the item, to show to people.", example = "Posted Properties")
	String getLocalizedDescription();

	/**
	 * Get the localized end date.
	 *
	 * @return the value
	 */
	@Schema(description = "The `endDate`, to show to people.", example = "1 Dec 2026")
	String getLocalizedEndDate();

	/**
	 * Get the localized start date.
	 *
	 * @return the value
	 */
	@Schema(description = "The `startDate`, to show to people.", example = "1 Nov 2026")
	String getLocalizedStartDate();

	/**
	 * Get the localized total usage amount.
	 *
	 * @return the value
	 */
	@Schema(description = "The `totalUsageAmount`, to show to people.", example = "1,234,567")
	String getLocalizedTotalUsageAmount();

	/**
	 * Get the metadata.
	 *
	 * @return the value
	 */
	@Schema(description = """
			More information about the item. A `CREDIT` item has the credit that was left after
			it, as `availableCredit`. A `USAGE` item repeats its `itemUsageRecords` here. Left out
			if there is none.""")
	Map<String, Object> getMetadata();

	/**
	 * Get the plan name.
	 *
	 * @return the value
	 */
	@Schema(description = """
			The key of what the item is for: the kind of usage, or of tax.""",
			example = "datum-props-in")
	String getPlanName();

	/**
	 * Get the start date.
	 *
	 * @return the value
	 */
	@Schema(description = "The first day the item is for, in `YYYY-MM-DD` form.", example = "2026-11-01")
	String getStartDate();

	/**
	 * Get the time zone.
	 *
	 * @return the value
	 */
	@Schema(description = "The time zone of the dates.", example = "Pacific/Auckland")
	String getTimeZoneId();

	/**
	 * Get the total usage amount.
	 *
	 * @return the value
	 */
	@Schema(description = "The quantity that was used, or `0` for other types of item.",
			example = "1234567")
	BigDecimal getTotalUsageAmount();

}
