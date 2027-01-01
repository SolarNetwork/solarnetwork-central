/* ==================================================================
 * Dnp3ApiDocs.java - 1/01/2027 5:30:00 pm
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

/**
 * DNP3 API documentation constants.
 *
 * @author matt
 * @version 1.0
 */
public final class Dnp3ApiDocs {

	private Dnp3ApiDocs() {
		// not available
	}

	/** A note about certificates that do not exist, in Markdown. */
	public static final String UNKNOWN_CERTIFICATE_NOTE = """
			A certificate that does not exist, or belongs to another account, gets a `403` response.""";

	/** A note about servers that do not exist, in Markdown. */
	public static final String UNKNOWN_SERVER_NOTE = """
			A server that does not exist, or belongs to another account, gets a `403` response.""";

	/** A note about authorizations that do not exist, in Markdown. */
	public static final String UNKNOWN_AUTHORIZATION_NOTE = """
			An authorization that does not exist, or belongs to another account, gets a `403` response.""";

	/** A note about measurements that do not exist, in Markdown. */
	public static final String UNKNOWN_MEASUREMENT_NOTE = """
			A measurement that does not exist, or belongs to another account, gets a `403` response.""";

	/** A note about controls that do not exist, in Markdown. */
	public static final String UNKNOWN_CONTROL_NOTE = """
			A control that does not exist, or belongs to another account, gets a `403` response.""";

	/** A note about deleting what does not exist, in Markdown. */
	public static final String DELETE_UNKNOWN_NOTE = "What does not exist is ignored.";

	/** A note about clients that are connected, in Markdown. */
	public static final String CONNECTED_NOTE = """
			A client that is connected already is not affected until it connects again.""";

	/** A note about how soon a changed certificate is used, in Markdown. */
	public static final String CERTIFICATE_CACHE_NOTE = """
			New connections use the change within some minutes.""";

	/** A note about the search criteria of an update, in Markdown. */
	public static final String ENABLE_FILTER_NOTE = """
			The request body has the search criteria. **Without a body, or with an empty object, all of
			them in the account are updated.** A property that is not one of the criteria, a `null`, or an
			empty list gets a `422` response, and nothing is updated.""";

	/** A note about the numbers of data points in DNP3, in Markdown. */
	public static final String DATA_POINT_NUMBERS_NOTE = """
			In DNP3 the data points of each type are numbered from `0`, in the order of their `index`. Only
			those that are enabled, and have a node that the account owns, are counted. So the `index` can
			be another number than in DNP3.""";

	/** A note about frozen counters, in Markdown. */
	public static final String FROZEN_COUNTERS_NOTE = """
			Each measurement with the type `Counter` also has a frozen counter in DNP3, with the same
			number. That has the value the counter had when the client last sent a freeze request, or `0`
			with the flag `RESTART` before the first one. Frozen counters are lost when the client
			disconnects. A request that also clears the counters sets them to `0` only until the next
			datum.""";

	/** A note about the numbers of controls in DNP3, in Markdown. */
	public static final String CONTROL_NUMBERS_NOTE = """
			The value of a control is a data point of the type binary output status, or analog output
			status. These are numbered after the measurements with the type `BinaryOutputStatus` or
			`AnalogOutputStatus` of the server.""";

	/** A note about operating an analog control, in Markdown. */
	public static final String CONTROL_OPERATION_NOTE = """
			When a client operates an analog control, its value is converted back: the `offset` is
			subtracted, and the result divided by the `multiplier`. So with a `multiplier` of `0.1`, a
			client that reads `50` and writes `60` sets the control to `600`. With a `multiplier` of `0`
			the control cannot be operated. An operation on a binary control sets it to `true` or
			`false`.""";

	/** A note about the columns of the CSV, in Markdown. */
	public static final String CSV_COLUMNS_NOTE = """
			The CSV has a header row, and then a row for each data point, with these columns:

			| Column | Content |
			|:-------|:--------|
			| Node ID | The `nodeId`. |
			| Source ID | The `sourceId` of a measurement, or `controlId` of a control. |
			| Property | The `property`. Optional for a control. |
			| DNP3 Type | The `type` of a measurement, such as `AnalogInput`. For a control, `ControlAnalog` or `ControlBinary`. |
			| Enabled | `true` if the data point is enabled. |
			| Multiplier | The `multiplier`. Optional. |
			| Offset | The `offset`. Optional. |
			| Decimal Scale | The `scale`. Optional. |""";

	/** An example of a certificate subject DN. */
	public static final String SUBJECT_DN_EXAMPLE = "CN=Example Root CA,OU=Example Certification Authority,O=Example Dot Com";

	/** An example of a server authorization identifier. */
	public static final String IDENTIFIER_EXAMPLE = "CN=example.com,C=NZ";

}
