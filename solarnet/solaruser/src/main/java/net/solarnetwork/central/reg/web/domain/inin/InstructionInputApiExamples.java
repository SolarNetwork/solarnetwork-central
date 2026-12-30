/* ==================================================================
 * InstructionInputApiExamples.java - 30/12/2026 3:30:00 pm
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

package net.solarnetwork.central.reg.web.domain.inin;

/**
 * Instruction input API example requests and responses.
 *
 * <p>
 * These constants can be used in OpenAPI annotations.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class InstructionInputApiExamples {

	private InstructionInputApiExamples() {
		// not available
	}

	/** An example of the request transform services. */
	public static final String REQUEST_TRANSFORM_SERVICES = """
			{
			  "success": true,
			  "data": [
			    {
			      "id": "net.solarnetwork.central.inin.XsltRequestTransformService",
			      "locale": "en-US",
			      "localizedDescription": "Transform arbitrary XML and JSON input using an XSLT stylesheet.",
			      "localizedInfoMessages": {
			        "xslt.key": "XSLT",
			        "xslt.desc": "The XSLT stylesheet. XSLT up to version 3 is supported. The XSLT will not be allowed to access any external resources, and must produce a single JSON datum object or a JSON array of datum objects.",
			        "cache-seconds.key": "Cache Seconds",
			        "cache-seconds.desc": "An optional number of seconds to cache the XSLT before re-loading it from these settings. Leave blank for a default value."
			      },
			      "localizedName": "XSLT",
			      "settingSpecifiers": [
			        {
			          "direct": true,
			          "key": "xslt",
			          "transient": false,
			          "type": "net.solarnetwork.settings.TextAreaSettingSpecifier"
			        },
			        {
			          "key": "cache-seconds",
			          "markup": false,
			          "secureTextEntry": false,
			          "transient": false,
			          "type": "net.solarnetwork.settings.TextFieldSettingSpecifier"
			        }
			      ]
			    }
			  ]
			}""";

	/** An example of the response transform services. */
	public static final String RESPONSE_TRANSFORM_SERVICES = """
			{
			  "success": true,
			  "data": [
			    {
			      "id": "net.solarnetwork.central.inin.XsltResponseTransformService",
			      "locale": "en-US",
			      "localizedDescription": "Transform a JSON array of instruction objects using an XSLT stylesheet.",
			      "localizedInfoMessages": {
			        "xslt.key": "XSLT",
			        "xslt.desc": "The XSLT stylesheet. XSLT up to version 3 is supported. The XSLT will not be allowed to access any external resources.",
			        "cache-seconds.key": "Cache Seconds",
			        "cache-seconds.desc": "An optional number of seconds to cache the XSLT before re-loading it from these settings. Leave blank for a default value."
			      },
			      "localizedName": "XSLT",
			      "settingSpecifiers": [
			        {
			          "direct": true,
			          "key": "xslt",
			          "transient": false,
			          "type": "net.solarnetwork.settings.TextAreaSettingSpecifier"
			        },
			        {
			          "key": "cache-seconds",
			          "markup": false,
			          "secureTextEntry": false,
			          "transient": false,
			          "type": "net.solarnetwork.settings.TextFieldSettingSpecifier"
			        }
			      ]
			    }
			  ]
			}""";

	/** An example of a credential to save. */
	public static final String CREDENTIAL_INPUT = """
			{
			  "username": "my-system",
			  "password": "Secret.123",
			  "enabled": true,
			  "expires": "2027-12-31 00:00:00Z"
			}""";

	/** An example of an OAuth credential to save. */
	public static final String OAUTH_CREDENTIAL_INPUT = """
			{
			  "username": "https://id.example.com/pool-abcxyz/abc123def467",
			  "oauth": true,
			  "enabled": true
			}""";

	/** An example of a credential. */
	public static final String CREDENTIAL = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "credentialId": 1,
			    "created": "2026-12-30 01:30:00.123456Z",
			    "modified": "2026-12-30 01:30:00.123456Z",
			    "enabled": true,
			    "username": "my-system",
			    "expires": "2027-12-31 00:00:00Z",
			    "oauth": false,
			    "expired": false,
			    "tokenId": "5Bt7IkWw42jw_peVVrbR"
			  }
			}""";

	/** An example of an OAuth credential. */
	public static final String OAUTH_CREDENTIAL = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "credentialId": 2,
			    "created": "2026-12-30 01:30:00.123456Z",
			    "modified": "2026-12-30 01:30:00.123456Z",
			    "enabled": true,
			    "username": "https://id.example.com/pool-abcxyz/abc123def467",
			    "oauth": true,
			    "expired": false,
			    "tokenId": "5Bt7IkWw42jw_peVVrbR"
			  }
			}""";

	/** An example of a list of credentials. */
	public static final String CREDENTIAL_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "userId": 123,
			        "credentialId": 1,
			        "created": "2026-12-30 01:30:00.123456Z",
			        "modified": "2026-12-30 01:30:00.123456Z",
			        "enabled": true,
			        "username": "my-system",
			        "expires": "2027-12-31 00:00:00Z",
			        "oauth": false,
			        "expired": false,
			        "tokenId": "5Bt7IkWw42jw_peVVrbR"
			      }
			    ]
			  }
			}""";

	/** An example of a request transform to save. */
	public static final String REQUEST_TRANSFORM_INPUT = """
			{
			  "name": "Set power limit",
			  "serviceIdentifier": "net.solarnetwork.central.inin.XsltRequestTransformService",
			  "serviceProperties": {
			    "xslt": "<xsl:stylesheet version=\\"3.0\\" xmlns:xsl=\\"http://www.w3.org/1999/XSL/Transform\\" xpath-default-namespace=\\"http://www.w3.org/2005/xpath-functions\\"><xsl:output method=\\"text\\"/><xsl:param name=\\"input-json\\"/><xsl:template match=\\"/\\"><xsl:text>{\\"topic\\":\\"SetControlParameter\\",\\"params\\":{\\"/power/limit\\":\\"</xsl:text><xsl:value-of select=\\"json-to-xml($input-json)/map/number[@key='watts']\\"/><xsl:text>\\"}}</xsl:text></xsl:template></xsl:stylesheet>"
			  }
			}""";

	/** An example of a request transform. */
	public static final String REQUEST_TRANSFORM = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "transformId": 1,
			    "created": "2026-12-30 01:30:00.123456Z",
			    "modified": "2026-12-30 01:30:00.123456Z",
			    "enabled": true,
			    "name": "Set power limit",
			    "phase": "Request",
			    "serviceIdentifier": "net.solarnetwork.central.inin.XsltRequestTransformService",
			    "serviceProperties": {
			      "xslt": "<xsl:stylesheet version=\\"3.0\\" xmlns:xsl=\\"http://www.w3.org/1999/XSL/Transform\\" xpath-default-namespace=\\"http://www.w3.org/2005/xpath-functions\\"><xsl:output method=\\"text\\"/><xsl:param name=\\"input-json\\"/><xsl:template match=\\"/\\"><xsl:text>{\\"topic\\":\\"SetControlParameter\\",\\"params\\":{\\"/power/limit\\":\\"</xsl:text><xsl:value-of select=\\"json-to-xml($input-json)/map/number[@key='watts']\\"/><xsl:text>\\"}}</xsl:text></xsl:template></xsl:stylesheet>"
			    },
			    "tokenId": "5Bt7IkWw42jw_peVVrbR"
			  }
			}""";

	/** An example of a list of request transforms. */
	public static final String REQUEST_TRANSFORM_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "userId": 123,
			        "transformId": 1,
			        "created": "2026-12-30 01:30:00.123456Z",
			        "modified": "2026-12-30 01:30:00.123456Z",
			        "enabled": true,
			        "name": "Set power limit",
			        "phase": "Request",
			        "serviceIdentifier": "net.solarnetwork.central.inin.XsltRequestTransformService",
			        "serviceProperties": {
			          "xslt": "<xsl:stylesheet version=\\"3.0\\" xmlns:xsl=\\"http://www.w3.org/1999/XSL/Transform\\" xpath-default-namespace=\\"http://www.w3.org/2005/xpath-functions\\"><xsl:output method=\\"text\\"/><xsl:param name=\\"input-json\\"/><xsl:template match=\\"/\\"><xsl:text>{\\"topic\\":\\"SetControlParameter\\",\\"params\\":{\\"/power/limit\\":\\"</xsl:text><xsl:value-of select=\\"json-to-xml($input-json)/map/number[@key='watts']\\"/><xsl:text>\\"}}</xsl:text></xsl:template></xsl:stylesheet>"
			        },
			        "tokenId": "5Bt7IkWw42jw_peVVrbR"
			      }
			    ]
			  }
			}""";

	/** An example of a response transform to save. */
	public static final String RESPONSE_TRANSFORM_INPUT = """
			{
			  "name": "Power limit response",
			  "serviceIdentifier": "net.solarnetwork.central.inin.XsltResponseTransformService",
			  "serviceProperties": {
			    "xslt": "<xsl:stylesheet version=\\"3.0\\" xmlns:xsl=\\"http://www.w3.org/1999/XSL/Transform\\" xpath-default-namespace=\\"http://www.w3.org/2005/xpath-functions\\"><xsl:output method=\\"text\\"/><xsl:param name=\\"input-json\\"/><xsl:template match=\\"/\\"><xsl:text>{\\"done\\":</xsl:text><xsl:value-of select=\\"json-to-xml($input-json)/array/map/string[@key='state'] = 'Completed'\\"/><xsl:text>}</xsl:text></xsl:template></xsl:stylesheet>"
			  }
			}""";

	/** An example of a response transform. */
	public static final String RESPONSE_TRANSFORM = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "transformId": 1,
			    "created": "2026-12-30 01:30:00.123456Z",
			    "modified": "2026-12-30 01:30:00.123456Z",
			    "enabled": true,
			    "name": "Power limit response",
			    "phase": "Response",
			    "serviceIdentifier": "net.solarnetwork.central.inin.XsltResponseTransformService",
			    "serviceProperties": {
			      "xslt": "<xsl:stylesheet version=\\"3.0\\" xmlns:xsl=\\"http://www.w3.org/1999/XSL/Transform\\" xpath-default-namespace=\\"http://www.w3.org/2005/xpath-functions\\"><xsl:output method=\\"text\\"/><xsl:param name=\\"input-json\\"/><xsl:template match=\\"/\\"><xsl:text>{\\"done\\":</xsl:text><xsl:value-of select=\\"json-to-xml($input-json)/array/map/string[@key='state'] = 'Completed'\\"/><xsl:text>}</xsl:text></xsl:template></xsl:stylesheet>"
			    },
			    "tokenId": "5Bt7IkWw42jw_peVVrbR"
			  }
			}""";

	/** An example of a list of response transforms. */
	public static final String RESPONSE_TRANSFORM_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "userId": 123,
			        "transformId": 1,
			        "created": "2026-12-30 01:30:00.123456Z",
			        "modified": "2026-12-30 01:30:00.123456Z",
			        "enabled": true,
			        "name": "Power limit response",
			        "phase": "Response",
			        "serviceIdentifier": "net.solarnetwork.central.inin.XsltResponseTransformService",
			        "serviceProperties": {
			          "xslt": "<xsl:stylesheet version=\\"3.0\\" xmlns:xsl=\\"http://www.w3.org/1999/XSL/Transform\\" xpath-default-namespace=\\"http://www.w3.org/2005/xpath-functions\\"><xsl:output method=\\"text\\"/><xsl:param name=\\"input-json\\"/><xsl:template match=\\"/\\"><xsl:text>{\\"done\\":</xsl:text><xsl:value-of select=\\"json-to-xml($input-json)/array/map/string[@key='state'] = 'Completed'\\"/><xsl:text>}</xsl:text></xsl:template></xsl:stylesheet>"
			        },
			        "tokenId": "5Bt7IkWw42jw_peVVrbR"
			      }
			    ]
			  }
			}""";

	/** An example of an endpoint to save. */
	public static final String ENDPOINT_INPUT = """
			{
			  "name": "Power limit",
			  "nodeIds": [
			    123
			  ],
			  "requestTransformId": 1,
			  "responseTransformId": 1,
			  "maxExecutionSeconds": 10,
			  "enabled": true
			}""";

	/** An example of an endpoint. */
	public static final String ENDPOINT = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "endpointId": "d4f3d589-31fd-4005-b780-b0593f943910",
			    "created": "2026-12-30 01:30:00.123456Z",
			    "modified": "2026-12-30 01:30:00.123456Z",
			    "enabled": true,
			    "name": "Power limit",
			    "nodeIds": [
			      123
			    ],
			    "requestTransformId": 1,
			    "responseTransformId": 1,
			    "maxExecutionSeconds": 10,
			    "tokenId": "5Bt7IkWw42jw_peVVrbR"
			  }
			}""";

	/** An example of a list of endpoints. */
	public static final String ENDPOINT_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "userId": 123,
			        "endpointId": "d4f3d589-31fd-4005-b780-b0593f943910",
			        "created": "2026-12-30 01:30:00.123456Z",
			        "modified": "2026-12-30 01:30:00.123456Z",
			        "enabled": true,
			        "name": "Power limit",
			        "nodeIds": [
			          123
			        ],
			        "requestTransformId": 1,
			        "responseTransformId": 1,
			        "maxExecutionSeconds": 10,
			        "tokenId": "5Bt7IkWw42jw_peVVrbR"
			      }
			    ]
			  }
			}""";

	/** An example of a message to preview. */
	public static final String PREVIEW_INPUT = """
			{
			  "contentType": "application/json",
			  "data": "{\\"watts\\":1500}",
			  "query": "model=A1",
			  "instructionResults": [
			    {
			      "nodeId": 123,
			      "state": "Completed"
			    },
			    {
			      "nodeId": 123,
			      "state": "Declined",
			      "resultParameters": {
			        "message": "Unknown control."
			      }
			    }
			  ]
			}""";

	/** An example of the result of a preview. */
	public static final String PREVIEW = """
			{
			  "success": true,
			  "data": {
			    "instructions": [
			      {
			        "nodeId": 123,
			        "topic": "SetControlParameter",
			        "state": "Completed",
			        "parameters": [
			          {
			            "name": "/power/limit/1",
			            "value": "1500"
			          }
			        ]
			      },
			      {
			        "nodeId": 123,
			        "topic": "SetControlParameter",
			        "state": "Declined",
			        "parameters": [
			          {
			            "name": "/power/limit/2",
			            "value": "1500"
			          }
			        ],
			        "resultParameters": {
			          "message": "Unknown control."
			        }
			      }
			    ],
			    "response": "{\\"done\\":false}",
			    "transformOutput": "[{\\"topic\\":\\"SetControlParameter\\",\\"params\\":{\\"/power/limit/1\\":\\"1500\\"}},{\\"topic\\":\\"SetControlParameter\\",\\"params\\":{\\"/power/limit/2\\":\\"1500\\"}}]"
			  }
			}""";

	/** An example of the result of a preview that failed. */
	public static final String PREVIEW_ERROR = """
			{
			  "success": true,
			  "data": {
			    "transformOutput": "",
			    "message": "Error executing XSLT transform. Invalid JSON input on line 1: Property name must be a string literal (found <eof>"
			  }
			}""";

	/** An example of an endpoint authorization to save. */
	public static final String ENDPOINT_AUTHORIZATION_INPUT = """
			{
			  "enabled": true
			}""";

	/** An example of an endpoint authorization. */
	public static final String ENDPOINT_AUTHORIZATION = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "endpointId": "d4f3d589-31fd-4005-b780-b0593f943910",
			    "credentialId": 1,
			    "created": "2026-12-30 01:30:00.123456Z",
			    "modified": "2026-12-30 01:30:00.123456Z",
			    "enabled": true
			  }
			}""";

	/** An example of a list of endpoint authorizations. */
	public static final String ENDPOINT_AUTHORIZATION_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "userId": 123,
			        "endpointId": "d4f3d589-31fd-4005-b780-b0593f943910",
			        "credentialId": 1,
			        "created": "2026-12-30 01:30:00.123456Z",
			        "modified": "2026-12-30 01:30:00.123456Z",
			        "enabled": true
			      }
			    ]
			  }
			}""";

}
