/* ==================================================================
 * UserEventApiExamples.java - 29/12/2026 1:10:00 pm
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

package net.solarnetwork.central.reg.web.domain.event;

/**
 * User event API documentation examples.
 *
 * @author matt
 * @version 1.0
 */
public final class UserEventApiExamples {

	private UserEventApiExamples() {
		// not available
	}

	/** A list of events. */
	public static final String LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "userId": 123,
			      "created": "2026-12-01 03:03:28.533452Z",
			      "eventId": "01a22f8e-aa15-7710-b672-c5338ed96f2a",
			      "tags": ["ocpp", "message", "received"],
			      "data": {
			        "cp": "1234ZY",
			        "action": "Heartbeat",
			        "messageId": "rukjys5f8q9fjce8x79kl4is"
			      }
			    },
			    {
			      "userId": 123,
			      "created": "2026-12-01 03:05:10.120817Z",
			      "eventId": "01a22f90-36e8-7cc7-b4cf-fdcc7c96f02c",
			      "tags": ["datum", "import"],
			      "message": "Import datum end",
			      "data": {
			        "configId": "4e0ce1b9-6fbb-4cd4-a4a4-6f2c3a7e4f0d",
			        "datumCount": 5,
			        "datumCountBySource": {
			          "/meter/1": 5
			        }
			      }
			    }
			  ]
			}""";

	/** A response without any events. */
	public static final String EMPTY_LIST = """
			{
			  "success": true
			}""";

}
