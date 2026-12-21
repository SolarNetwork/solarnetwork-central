/* ==================================================================
 * NodeApiExamples.java - 18/12/2026 4:41:09 pm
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

package net.solarnetwork.central.reg.web.domain.node;

/**
 * API documentation examples for the node methods.
 *
 * <p>
 * The examples are real responses from a development server.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class NodeApiExamples {

	private NodeApiExamples() {
		// not available
	}

	/** A node list example. */
	public static final String NODE_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "created": "2026-12-15 22:01:00.195261Z",
			        "id": 901,
			        "idAndName": "901 - E2E node 901",
			        "name": "E2E node 901",
			        "node": {
			          "id": 901,
			          "locationId": 1,
			          "created": "2026-12-15 22:01:00.195261Z",
			          "name": "E2E node 901",
			          "timeZone": "Pacific/Auckland"
			        },
			        "nodeLocation": {
			          "id": 1,
			          "country": "NZ",
			          "zone": "Pacific/Auckland"
			        },
			        "requiresAuthorization": false,
			        "user": {
			          "created": "2026-12-15 21:32:37.453208Z",
			          "email": "tester@localhost",
			          "enabled": true,
			          "id": 1,
			          "lang": "en",
			          "locationId": 1,
			          "name": "Tester Dude"
			        },
			        "userId": 1
			      }
			    ]
			  }
			}""";

	/** An archived node list example. */
	public static final String ARCHIVED_NODE_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "created": "2026-12-15 22:01:00.195261Z",
			      "id": 902,
			      "idAndName": "902 - E2E node 902",
			      "name": "E2E node 902",
			      "node": {
			        "id": 902,
			        "locationId": 1,
			        "created": "2026-12-15 22:01:00.195261Z",
			        "name": "E2E node 902",
			        "timeZone": "Pacific/Auckland"
			      },
			      "nodeLocation": {
			        "id": 1,
			        "country": "NZ",
			        "zone": "Pacific/Auckland"
			      },
			      "requiresAuthorization": false,
			      "user": {
			        "created": "2026-12-15 21:32:37.453208Z",
			        "email": "tester@localhost",
			        "enabled": true,
			        "id": 1,
			        "lang": "en",
			        "locationId": 1,
			        "name": "Tester Dude"
			      },
			      "userId": 1
			    }
			  ]
			}""";

	/** A node find example. */
	public static final String NODE_FIND = """
			{
			  "success": true,
			  "data": {
			    "startingOffset": 0,
			    "returnedResultCount": 2,
			    "results": [
			      {
			        "userId": 1,
			        "nodeId": 901,
			        "name": "E2E node 901",
			        "idAndName": "901 - E2E node 901",
			        "locationId": 1,
			        "country": "NZ",
			        "timeZone": "Pacific/Auckland",
			        "requiresAuthorization": false,
			        "created": "2026-12-15 22:01:00.195261Z"
			      },
			      {
			        "userId": 1,
			        "nodeId": 902,
			        "name": "E2E node 902",
			        "idAndName": "902 - E2E node 902",
			        "locationId": 1,
			        "country": "NZ",
			        "timeZone": "Pacific/Auckland",
			        "requiresAuthorization": false,
			        "created": "2026-12-15 22:01:00.195261Z"
			      }
			    ]
			  }
			}""";

	/** A pending node invitation list example. */
	public static final String PENDING_NODE_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "confirmationKey": "3d0c1f4c9b5e6a7d8f9e0a1b2c3d4e5f",
			        "country": "NZ",
			        "created": "2026-12-18 02:45:54.286719Z",
			        "id": 2,
			        "securityPhrase": "Mellow yellow",
			        "timeZoneId": "Pacific/Auckland",
			        "user": {
			          "created": "2026-12-15 21:32:37.453208Z",
			          "email": "tester@localhost",
			          "enabled": true,
			          "id": 1,
			          "lang": "en",
			          "locationId": 1,
			          "name": "Tester Dude"
			        },
			        "userId": 1
			      }
			    ]
			  }
			}""";

	/** A manually created node example. */
	public static final String NODE_CREATED = """
			{
			  "success": true,
			  "data": {
			    "certificate": {
			      "created": "2026-12-18 02:44:08.081264866Z",
			      "nodeId": 903,
			      "requestId": "e88169e1ca5ed622a9fa9240ea6adef0",
			      "status": "v",
			      "userId": 1
			    },
			    "created": "2026-12-18 02:44:07.552524965Z",
			    "id": 903,
			    "idAndName": "903",
			    "node": {
			      "id": 903,
			      "locationId": 1,
			      "created": "2026-12-18 02:44:07.550715421Z",
			      "timeZone": "Pacific/Auckland"
			    },
			    "nodeLocation": {
			      "id": 1,
			      "country": "NZ",
			      "zone": "Pacific/Auckland"
			    },
			    "requiresAuthorization": false,
			    "user": {
			      "created": "2026-12-15 21:32:37.453208Z",
			      "email": "tester@localhost",
			      "enabled": true,
			      "id": 1,
			      "lang": "en",
			      "locationId": 1,
			      "name": "Tester Dude"
			    },
			    "userId": 1
			  }
			}""";

	/** A node certificate details example. */
	public static final String CERTIFICATE_DETAILS = """
			{
			  "userId": 1,
			  "nodeId": 903,
			  "created": "2026-12-18 02:44:08.081265Z",
			  "requestId": "e88169e1ca5ed622a9fa9240ea6adef0",
			  "certificateSubjectDN": "UID=903,CN=903,OU=SolarNode,O=SolarNetworkDev",
			  "certificateIssuerDN": "CN=Developer CA,O=SolarDev",
			  "certificateSerialNumber": "0x1a287071a6c",
			  "certificateValidFromDate": "2026-12-18 02:44:08Z",
			  "certificateValidUntilDate": "2028-12-17 02:44:08Z",
			  "pemValue": "-----BEGIN CERTIFICATE CHAIN-----\\nMIIHDgYJKoZIhvcNAQcCoIIG/zCCBvsCAQExADALBgkqhkiG9w0BBwGgggbjMIID...\\n-----END CERTIFICATE CHAIN-----\\n"
			}""";

	/** A node metadata request example. */
	public static final String METADATA_INPUT = """
			{
			  "m": {
			    "name": "E2E node"
			  },
			  "pm": {
			    "site": {
			      "area": "north"
			    }
			  },
			  "t": [
			    "e2e"
			  ]
			}""";

	/** A node association JSON example. */
	public static final String ASSOCIATION = """
			{
			  "result": {
			    "confirmationKey": "7bc96069d022903245314d43ded5c39b48114028db83936b9b1fea40e08799b5",
			    "forceTLS": false,
			    "networkCertificate": "MIIOgAIBAzCCDioGCSqGSIb3DQEHAaCCDhsEgg4XMIIOEzCCBaoGCSqGSIb3DQEHAaCCBZsE...",
			    "networkCertificateStatus": "Active",
			    "networkCertificateSubjectDN": "UID=903,CN=903,OU=SolarNode,O=SolarNetworkDev",
			    "networkId": 903
			  }
			}""";

	/** A node association XML example. */
	public static final String ASSOCIATION_XML = """
			<?xml version="1.0" encoding="UTF-8"?>
			<NetworkAssociationDetails confirmationKey="7bc96069d022903245314d43ded5c39b48114028db83936b9b1fea40e08799b5" forceTLS="false" networkCertificate="MIIOgAIBAzCCDioGCSqGSIb3DQEHAaCCDhsEgg4XMIIOEzCCBaoGCSqGSIb3DQEHAaCCBZsE..." networkCertificateStatus="Active" networkCertificateSubjectDN="UID=903,CN=903,OU=SolarNode,O=SolarNetworkDev" networkId="903"/>""";

}
