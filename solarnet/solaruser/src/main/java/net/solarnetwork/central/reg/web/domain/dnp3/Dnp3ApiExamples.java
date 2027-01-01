/* ==================================================================
 * Dnp3ApiExamples.java - 1/01/2027 5:30:00 pm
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
 * DNP3 API documentation examples.
 *
 * @author matt
 * @version 1.0
 */
public final class Dnp3ApiExamples {

	private Dnp3ApiExamples() {
		// not available
	}

	/** An example of the part of a request that imports certificates. */
	public static final String CERTIFICATES_IMPORT_INPUT = """
			{
			  "file": "@issuers.pem"
			}""";

	/** An example of a certificate to disable. */
	public static final String CERTIFICATE_INPUT = """
			{
			  "subjectDn": "CN=Example Root CA,OU=Example Certification Authority,O=Example Dot Com",
			  "enabled": false
			}""";

	/** An example of imported certificates. */
	public static final String CERTIFICATES_IMPORTED = """
			{
			  "success": true,
			  "data": [
			    {
			      "userId": 123,
			      "subjectDn": "CN=Example Root CA,OU=Example Certification Authority,O=Example Dot Com",
			      "created": "2027-01-01 01:30:00.123456Z",
			      "modified": "2027-01-01 01:30:00.123456Z",
			      "enabled": true,
			      "expires": "2037-01-01 00:00:00Z"
			    },
			    {
			      "userId": 123,
			      "subjectDn": "CN=Example Intermediate CA,OU=Example Intermediate Certification Authority,O=Example Dot Com",
			      "created": "2027-01-01 01:30:00.123456Z",
			      "modified": "2027-01-01 01:30:00.123456Z",
			      "enabled": true,
			      "expires": "2032-01-01 00:00:00Z"
			    }
			  ]
			}""";

	/** An example of a disabled certificate. */
	public static final String CERTIFICATE = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "subjectDn": "CN=Example Root CA,OU=Example Certification Authority,O=Example Dot Com",
			    "created": "2027-01-01 01:30:00.123456Z",
			    "modified": "2027-01-01 02:45:00.654321Z",
			    "enabled": false,
			    "expires": "2037-01-01 00:00:00Z"
			  }
			}""";

	/** An example of a list of certificates. */
	public static final String CERTIFICATE_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 2,
			    "startingOffset": 0,
			    "returnedResultCount": 2,
			    "results": [
			      {
			        "userId": 123,
			        "subjectDn": "CN=Example Intermediate CA,OU=Example Intermediate Certification Authority,O=Example Dot Com",
			        "created": "2027-01-01 01:30:00.123456Z",
			        "modified": "2027-01-01 01:30:00.123456Z",
			        "enabled": true,
			        "expires": "2032-01-01 00:00:00Z"
			      },
			      {
			        "userId": 123,
			        "subjectDn": "CN=Example Root CA,OU=Example Certification Authority,O=Example Dot Com",
			        "created": "2027-01-01 01:30:00.123456Z",
			        "modified": "2027-01-01 01:30:00.123456Z",
			        "enabled": true,
			        "expires": "2037-01-01 00:00:00Z"
			      }
			    ]
			  }
			}""";

	/** An example of criteria for certificates. */
	public static final String CERTIFICATE_FILTER = """
			{
			  "subjectDns": [
			    "CN=Example Root CA,OU=Example Certification Authority,O=Example Dot Com",
			    "CN=Example Intermediate CA,OU=Example Intermediate Certification Authority,O=Example Dot Com"
			  ]
			}""";

	/** An example of a server to save. */
	public static final String SERVER_INPUT = """
			{
			  "name": "Test Server",
			  "enabled": true
			}""";

	/** An example of a server. */
	public static final String SERVER = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "serverId": 1,
			    "created": "2027-01-01 01:30:00.123456Z",
			    "modified": "2027-01-01 01:30:00.123456Z",
			    "enabled": true,
			    "name": "Test Server"
			  }
			}""";

	/** An example of a list of servers. */
	public static final String SERVER_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "userId": 123,
			        "serverId": 1,
			        "created": "2027-01-01 01:30:00.123456Z",
			        "modified": "2027-01-01 01:30:00.123456Z",
			        "enabled": true,
			        "name": "Test Server"
			      }
			    ]
			  }
			}""";

	/** An example of criteria for servers. */
	public static final String SERVER_FILTER = """
			{
			  "serverIds": [
			    1,
			    2
			  ]
			}""";

	/** An example of an authorization to save. */
	public static final String AUTHORIZATION_INPUT = """
			{
			  "identifier": "CN=example.com,C=NZ",
			  "name": "Test Server Auth",
			  "enabled": true
			}""";

	/** An example of an authorization. */
	public static final String AUTHORIZATION = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "serverId": 1,
			    "identifier": "CN=example.com,C=NZ",
			    "created": "2027-01-01 01:30:00.123456Z",
			    "modified": "2027-01-01 01:30:00.123456Z",
			    "enabled": true,
			    "name": "Test Server Auth"
			  }
			}""";

	/** An example of a list of authorizations. */
	public static final String AUTHORIZATION_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "userId": 123,
			        "serverId": 1,
			        "identifier": "CN=example.com,C=NZ",
			        "created": "2027-01-01 01:30:00.123456Z",
			        "modified": "2027-01-01 01:30:00.123456Z",
			        "enabled": true,
			        "name": "Test Server Auth"
			      }
			    ]
			  }
			}""";

	/** An example of criteria for authorizations. */
	public static final String AUTHORIZATION_FILTER = """
			{
			  "serverId": 1
			}""";

	/** An example of a measurement to save. */
	public static final String MEASUREMENT_INPUT = """
			{
			  "nodeId": 123,
			  "sourceId": "/power/1",
			  "property": "watts",
			  "type": "AnalogInput",
			  "multiplier": 0.001,
			  "scale": 3,
			  "enabled": true
			}""";

	/** An example of a measurement. */
	public static final String MEASUREMENT = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "serverId": 1,
			    "index": 0,
			    "created": "2027-01-01 01:30:00.123456Z",
			    "modified": "2027-01-01 01:30:00.123456Z",
			    "enabled": true,
			    "nodeId": 123,
			    "sourceId": "/power/1",
			    "property": "watts",
			    "type": "AnalogInput",
			    "multiplier": 0.001,
			    "scale": 3
			  }
			}""";

	/** An example of a list of measurements. */
	public static final String MEASUREMENT_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "userId": 123,
			        "serverId": 1,
			        "index": 0,
			        "created": "2027-01-01 01:30:00.123456Z",
			        "modified": "2027-01-01 01:30:00.123456Z",
			        "enabled": true,
			        "nodeId": 123,
			        "sourceId": "/power/1",
			        "property": "watts",
			        "type": "AnalogInput",
			        "multiplier": 0.001,
			        "scale": 3
			      }
			    ]
			  }
			}""";

	/** An example of criteria for measurements. */
	public static final String MEASUREMENT_FILTER = """
			{
			  "serverId": 1,
			  "sourceIds": [
			    "/power/1",
			    "/power/2"
			  ]
			}""";

	/** An example of a control to save. */
	public static final String CONTROL_INPUT = """
			{
			  "nodeId": 123,
			  "controlId": "switch/1",
			  "type": "Binary",
			  "enabled": true
			}""";

	/** An example of a control. */
	public static final String CONTROL = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "serverId": 1,
			    "index": 0,
			    "created": "2027-01-01 01:30:00.123456Z",
			    "modified": "2027-01-01 01:30:00.123456Z",
			    "enabled": true,
			    "nodeId": 123,
			    "controlId": "switch/1",
			    "type": "Binary"
			  }
			}""";

	/** An example of a list of controls. */
	public static final String CONTROL_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "userId": 123,
			        "serverId": 1,
			        "index": 0,
			        "created": "2027-01-01 01:30:00.123456Z",
			        "modified": "2027-01-01 01:30:00.123456Z",
			        "enabled": true,
			        "nodeId": 123,
			        "controlId": "switch/1",
			        "type": "Binary"
			      }
			    ]
			  }
			}""";

	/** An example of criteria for controls. */
	public static final String CONTROL_FILTER = """
			{
			  "serverId": 1,
			  "controlId": "switch/1"
			}""";

	/** An example of the part of a request that imports data points. */
	public static final String DATA_POINTS_IMPORT_INPUT = """
			{
			  "file": "@data-points.csv"
			}""";

	/** An example of the data points of a server. */
	public static final String DATA_POINTS = """
			{
			  "success": true,
			  "data": {
			    "measurementConfigs": [
			      {
			        "userId": 123,
			        "serverId": 1,
			        "index": 0,
			        "created": "2027-01-01 01:30:00.123456Z",
			        "modified": "2027-01-01 01:30:00.123456Z",
			        "enabled": true,
			        "nodeId": 123,
			        "sourceId": "/power/1",
			        "property": "watts",
			        "type": "AnalogInput",
			        "multiplier": 0.001,
			        "scale": 3
			      }
			    ],
			    "controlConfigs": [
			      {
			        "userId": 123,
			        "serverId": 1,
			        "index": 0,
			        "created": "2027-01-01 01:30:00.123456Z",
			        "modified": "2027-01-01 01:30:00.123456Z",
			        "enabled": true,
			        "nodeId": 123,
			        "controlId": "switch/1",
			        "type": "Binary"
			      }
			    ]
			  }
			}""";

	/** An example of the data points of a server as CSV. */
	public static final String DATA_POINTS_CSV = """
			Node ID,Source ID,Property,DNP3 Type,Enabled,Multiplier,Offset,Decimal Scale
			123,/power/1,watts,AnalogInput,true,0.001,,3
			123,switch/1,,ControlBinary,true,,,""";

}
