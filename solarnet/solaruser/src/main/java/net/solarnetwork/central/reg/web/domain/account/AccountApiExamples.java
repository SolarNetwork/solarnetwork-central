/* ==================================================================
 * AccountApiExamples.java - 29/12/2026 7:10:00 pm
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

package net.solarnetwork.central.reg.web.domain.account;

/**
 * Account API documentation examples.
 *
 * @author matt
 * @version 1.0
 */
public final class AccountApiExamples {

	private AccountApiExamples() {
		// not available
	}

	/** An account to register, or update. */
	public static final String ACCOUNT_INPUT = """
			{
			  "account": {
			    "currency": "NZD",
			    "locale": "en-NZ"
			  },
			  "address": {
			    "name": "Tester Dude",
			    "email": "billing@example.com",
			    "street": ["Level 1", "123 Main Street"],
			    "locality": "Wellington",
			    "stateOrProvince": "Wellington",
			    "region": "Wellington",
			    "postalCode": "6011",
			    "country": "NZ",
			    "timeZoneId": "Pacific/Auckland"
			  },
			  "requestedEntitlements": ["OCPP"]
			}""";

	/** An account. */
	public static final String ACCOUNT = """
			{
			  "success": true,
			  "data": {
			    "systemKey": "snf",
			    "account": {
			      "userId": 123,
			      "accountId": 456,
			      "created": "2026-12-29 02:17:42.221539Z",
			      "currencyCode": "NZD",
			      "locale": "en-NZ",
			      "address": {
			        "userId": 123,
			        "addressId": 789,
			        "created": "2026-12-29 02:17:42.198043Z",
			        "name": "Tester Dude",
			        "email": "billing@example.com",
			        "street": ["Level 1", "123 Main Street"],
			        "locality": "Wellington",
			        "stateOrProvince": "Wellington",
			        "region": "Wellington",
			        "country": "NZ",
			        "postalCode": "6011",
			        "timeZoneId": "Pacific/Auckland"
			      }
			    },
			    "entitlements": ["OCPP"]
			  }
			}""";

	/** An account with a child account. */
	public static final String ACCOUNT_WITH_CHILD = """
			{
			  "success": true,
			  "data": {
			    "systemKey": "snf",
			    "account": {
			      "userId": 123,
			      "accountId": 456,
			      "created": "2026-12-29 02:17:42.221539Z",
			      "currencyCode": "NZD",
			      "locale": "en-NZ",
			      "address": {
			        "userId": 123,
			        "addressId": 789,
			        "created": "2026-12-29 02:17:42.198043Z",
			        "name": "Tester Dude",
			        "email": "billing@example.com",
			        "street": ["Level 1", "123 Main Street"],
			        "locality": "Wellington",
			        "stateOrProvince": "Wellington",
			        "region": "Wellington",
			        "country": "NZ",
			        "postalCode": "6011",
			        "timeZoneId": "Pacific/Auckland"
			      }
			    },
			    "entitlements": ["OCPP"],
			    "childAccounts": [
			      {
			        "userId": 124,
			        "name": "Branch Office",
			        "email": "branch@example.com"
			      }
			    ]
			  }
			}""";

	/** A linked account. */
	public static final String LINKED_ACCOUNT = """
			{
			  "success": true,
			  "data": {
			    "userId": 124,
			    "name": "Branch Office",
			    "email": "branch@example.com"
			  }
			}""";

	/** A list of linked accounts. */
	public static final String LINKED_ACCOUNTS = """
			{
			  "success": true,
			  "data": [
			    {
			      "userId": 125,
			      "name": "Second Branch",
			      "email": "second@example.com"
			    }
			  ]
			}""";

}
