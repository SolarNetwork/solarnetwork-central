/* ==================================================================
 * BillingApiDocs.java - 30/12/2026 8:30:00 am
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

/**
 * Billing API documentation constants.
 *
 * @author matt
 * @version 1.0
 */
public final class BillingApiDocs {

	private BillingApiDocs() {
		// not available
	}

	/** The billing tag. */
	public static final String BILLING_TAG = "billing";

	/** The external documentation title, as the wiki has no billing page. */
	public static final String EXTERNAL_DOCS = "SolarUser API";

	/** An invoice ID parameter, in Markdown. */
	public static final String INVOICE_ID = "The ID of the invoice. This is not the number shown on the invoice.";

	/** An example invoice ID. */
	public static final String INVOICE_ID_EXAMPLE = "2001";

	/** An example consolidated invoice ID. */
	public static final String CONSOLIDATED_INVOICE_ID_EXAMPLE = "2003";

	/** A month parameter, in Markdown. */
	public static final String MONTH = """
			The month to preview, in `YYYY-MM` form. The current month, in the time zone of the
			account, is used if not given.""";

	/** An example month. */
	public static final String MONTH_EXAMPLE = "2026-11";

	/** A parameter to use credit, in Markdown. */
	public static final String USE_CREDIT = """
			`true` to use the available credit of the account in the preview, as the invoice will do.
			The credit is only shown, not taken from the account.""";

	/** The state of a preview, in Markdown. */
	public static final String PREVIEW_STATE = """
			The state: `Waiting` before the preview is started, `Running` while it is made, then `Done`
			or `Failed`.""";

	/** A note on the language of a response, in Markdown. */
	public static final String LANGUAGE_NOTE = """
			Texts, dates, and amounts are in the language of the `Accept-Language` header. English texts
			are used if there is no translation.""";

	/** A note on unknown invoices, in Markdown. */
	public static final String UNKNOWN_INVOICE_NOTE = """
			The response is a `403` with an `UNKNOWN_OBJECT` message if the account does not have the
			invoice.""";

	/** A note on the formats of rendered invoices, in Markdown. */
	public static final String RENDER_FORMAT_NOTE = """
			The `Accept` header chooses the format, and must be `text/html` or `application/pdf`. Any
			other value gets a `422` response, also a wildcard. If it has more than one type then the
			first one counts. Without the header the format is HTML.""";

	/** A note on the preview a method uses, in Markdown. */
	public static final String PREVIEW_NOTE = """
			If the preview status method finished this preview in the last hour, that one is used.
			Otherwise it is made now. For an account with much data that can take so long that the
			request times out, so use the preview status method first.""";

	/** A note on the time a finished preview is kept, in Markdown. */
	public static final String PREVIEW_KEPT_NOTE = """
			A finished preview is kept for one hour, so its usage can be that old. A `Failed` one is
			started again by the first request after a minute.""";

}
