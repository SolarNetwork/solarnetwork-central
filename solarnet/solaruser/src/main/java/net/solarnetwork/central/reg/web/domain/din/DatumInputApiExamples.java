/* ==================================================================
 * DatumInputApiExamples.java - 30/12/2026 1:30:00 pm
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

package net.solarnetwork.central.reg.web.domain.din;

/**
 * Datum input API example requests and responses.
 *
 * <p>
 * These constants can be used in OpenAPI annotations.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class DatumInputApiExamples {

	private DatumInputApiExamples() {
		// not available
	}

	/** An example of the transform services. */
	public static final String TRANSFORM_SERVICES = """
			{
			  "success": true,
			  "data": [
			    {
			      "id": "net.solarnetwork.central.din.XsltTransformService",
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

	/** An example of a credential to save. */
	public static final String CREDENTIAL_INPUT = """
			{
			  "username": "my-meter",
			  "password": "Secret.123",
			  "enabled": true,
			  "expires": "2027-12-31 00:00:00Z"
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
			    "username": "my-meter",
			    "expires": "2027-12-31 00:00:00Z",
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
			        "username": "my-meter",
			        "expires": "2027-12-31 00:00:00Z",
			        "expired": false,
			        "tokenId": "5Bt7IkWw42jw_peVVrbR"
			      }
			    ]
			  }
			}""";

	/** An example of a transform to save. */
	public static final String TRANSFORM_INPUT = """
			{
			  "name": "Power meter JSON",
			  "serviceIdentifier": "net.solarnetwork.central.din.XsltTransformService",
			  "serviceProperties": {
			    "xslt": "<xsl:stylesheet version=\\"3.0\\" xmlns:xsl=\\"http://www.w3.org/1999/XSL/Transform\\" xpath-default-namespace=\\"http://www.w3.org/2005/xpath-functions\\"><xsl:output method=\\"text\\"/><xsl:param name=\\"input-json\\"/><xsl:template match=\\"/\\"><xsl:variable name=\\"in\\" select=\\"json-to-xml($input-json)/map\\"/><xsl:text>{\\"created\\":\\"</xsl:text><xsl:value-of select=\\"$in/string[@key='ts']\\"/><xsl:text>\\",\\"i\\":{\\"watts\\":</xsl:text><xsl:value-of select=\\"$in/number[@key='watts']\\"/><xsl:text>}}</xsl:text></xsl:template></xsl:stylesheet>"
			  }
			}""";

	/** An example of a transform. */
	public static final String TRANSFORM = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "transformId": 1,
			    "created": "2026-12-30 01:30:00.123456Z",
			    "modified": "2026-12-30 01:30:00.123456Z",
			    "enabled": true,
			    "name": "Power meter JSON",
			    "serviceIdentifier": "net.solarnetwork.central.din.XsltTransformService",
			    "serviceProperties": {
			      "xslt": "<xsl:stylesheet version=\\"3.0\\" xmlns:xsl=\\"http://www.w3.org/1999/XSL/Transform\\" xpath-default-namespace=\\"http://www.w3.org/2005/xpath-functions\\"><xsl:output method=\\"text\\"/><xsl:param name=\\"input-json\\"/><xsl:template match=\\"/\\"><xsl:variable name=\\"in\\" select=\\"json-to-xml($input-json)/map\\"/><xsl:text>{\\"created\\":\\"</xsl:text><xsl:value-of select=\\"$in/string[@key='ts']\\"/><xsl:text>\\",\\"i\\":{\\"watts\\":</xsl:text><xsl:value-of select=\\"$in/number[@key='watts']\\"/><xsl:text>}}</xsl:text></xsl:template></xsl:stylesheet>"
			    },
			    "tokenId": "5Bt7IkWw42jw_peVVrbR"
			  }
			}""";

	/** An example of a list of transforms. */
	public static final String TRANSFORM_LIST = """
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
			        "name": "Power meter JSON",
			        "serviceIdentifier": "net.solarnetwork.central.din.XsltTransformService",
			        "serviceProperties": {
			          "xslt": "<xsl:stylesheet version=\\"3.0\\" xmlns:xsl=\\"http://www.w3.org/1999/XSL/Transform\\" xpath-default-namespace=\\"http://www.w3.org/2005/xpath-functions\\"><xsl:output method=\\"text\\"/><xsl:param name=\\"input-json\\"/><xsl:template match=\\"/\\"><xsl:variable name=\\"in\\" select=\\"json-to-xml($input-json)/map\\"/><xsl:text>{\\"created\\":\\"</xsl:text><xsl:value-of select=\\"$in/string[@key='ts']\\"/><xsl:text>\\",\\"i\\":{\\"watts\\":</xsl:text><xsl:value-of select=\\"$in/number[@key='watts']\\"/><xsl:text>}}</xsl:text></xsl:template></xsl:stylesheet>"
			        },
			        "tokenId": "5Bt7IkWw42jw_peVVrbR"
			      }
			    ]
			  }
			}""";

	/** An example of JSON data to preview. */
	public static final String PREVIEW_DATA = """
			{
			  "ts": "2026-12-30T01:30:00Z",
			  "watts": 1500
			}""";

	/** An example of the result of a preview. */
	public static final String PREVIEW = """
			{
			  "success": true,
			  "data": {
			    "datum": [
			      {
			        "created": "2026-12-30 01:30:00Z",
			        "i": {
			          "watts": 1500
			        }
			      }
			    ],
			    "transformOutput": "{\\"created\\":\\"2026-12-30T01:30:00Z\\",\\"i\\":{\\"watts\\":1500}}"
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

	/** An example of the result of a preview with an endpoint. */
	public static final String PREVIEW_ENDPOINT = """
			{
			  "success": true,
			  "data": {
			    "datum": [
			      {
			        "created": "2026-12-30 01:30:00Z",
			        "nodeId": 123,
			        "sourceId": "/meter/1",
			        "i": {
			          "watts": 1500
			        }
			      }
			    ],
			    "transformOutput": "{\\"created\\":\\"2026-12-30T01:30:00Z\\",\\"i\\":{\\"watts\\":1500}}"
			  }
			}""";

	/** An example of data to preview, with parameters. */
	public static final String PREVIEW_PARAMETERS_INPUT = """
			{
			  "contentType": "application/json",
			  "data": "{\\"ts\\":\\"2026-12-30T01:30:00Z\\",\\"watts\\":1500}",
			  "query": "model=A1",
			  "parameters": {
			    "previous-input": "{\\"ts\\":\\"2026-12-30T01:29:00Z\\",\\"watts\\":1480}"
			  }
			}""";

	/** An example of an endpoint to save. */
	public static final String ENDPOINT_INPUT = """
			{
			  "name": "Power meter",
			  "nodeId": 123,
			  "sourceId": "/meter/1",
			  "transformId": 1,
			  "enabled": true,
			  "includeResponseBody": true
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
			    "name": "Power meter",
			    "nodeId": 123,
			    "sourceId": "/meter/1",
			    "transformId": 1,
			    "publishToSolarFlux": true,
			    "previousInputTracking": false,
			    "includeResponseBody": true,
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
			        "name": "Power meter",
			        "nodeId": 123,
			        "sourceId": "/meter/1",
			        "transformId": 1,
			        "publishToSolarFlux": true,
			        "previousInputTracking": false,
			        "includeResponseBody": true,
			        "tokenId": "5Bt7IkWw42jw_peVVrbR"
			      }
			    ]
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

	/** An example of XML data to preview. */
	public static final String PREVIEW_XML_DATA = """
			<data ts="2026-12-30T01:30:00Z"><watts>1500</watts></data>""";

}
