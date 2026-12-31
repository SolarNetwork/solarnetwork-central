/* ==================================================================
 * OcppApiExamples.java - 31/12/2026 5:51:00 pm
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

package net.solarnetwork.central.reg.web.domain.ocpp;

/**
 * OCPP API documentation examples.
 *
 * @author matt
 * @version 1.0
 */
public final class OcppApiExamples {

	private OcppApiExamples() {
		// not available
	}

	/** An example of an authorization to save. */
	public static final String AUTHORIZATION_INPUT = """
			{
			  "userId": 123,
			  "token": "E10F2832",
			  "enabled": true,
			  "expiryDate": "2030-01-01 00:00:00Z"
			}""";

	/** An example of an authorization. */
	public static final String AUTHORIZATION = """
			{
			  "success": true,
			  "data": {
			    "id": 4,
			    "created": "2026-12-31 02:30:00.123456Z",
			    "userId": 123,
			    "token": "E10F2832",
			    "enabled": true,
			    "expired": false,
			    "expiryDate": "2030-01-01 00:00:00Z"
			  }
			}""";

	/** An example of a list of authorizations. */
	public static final String AUTHORIZATION_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "id": 4,
			      "created": "2026-12-31 02:30:00.123456Z",
			      "userId": 123,
			      "token": "E10F2832",
			      "enabled": true,
			      "expired": false,
			      "expiryDate": "2030-01-01 00:00:00Z"
			    }
			  ]
			}""";

	/** An example of a charger to save. */
	public static final String CHARGER_INPUT = """
			{
			  "userId": 123,
			  "nodeId": 101,
			  "enabled": true,
			  "registrationStatus": "Accepted",
			  "connectorCount": 2,
			  "info": {
			    "id": "CP0001",
			    "chargePointVendor": "SolarNetwork",
			    "chargePointModel": "SolarNode",
			    "chargePointSerialNumber": "ABC123XYZ"
			  }
			}""";

	/** An example of a charger. */
	public static final String CHARGER = """
			{
			  "success": true,
			  "data": {
			    "id": 2,
			    "created": "2026-12-31 02:30:00.123456Z",
			    "userId": 123,
			    "nodeId": 101,
			    "enabled": true,
			    "registrationStatus": "Accepted",
			    "connectorCount": 2,
			    "info": {
			      "id": "CP0001",
			      "chargePointVendor": "SolarNetwork",
			      "chargePointModel": "SolarNode",
			      "chargePointSerialNumber": "ABC123XYZ"
			    }
			  }
			}""";

	/** An example of a list of chargers. */
	public static final String CHARGER_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "id": 2,
			      "created": "2026-12-31 02:30:00.123456Z",
			      "userId": 123,
			      "nodeId": 101,
			      "enabled": true,
			      "registrationStatus": "Accepted",
			      "connectorCount": 2,
			      "info": {
			        "id": "CP0001",
			        "chargePointVendor": "SolarNetwork",
			        "chargePointModel": "SolarNode",
			        "chargePointSerialNumber": "ABC123XYZ"
			      }
			    }
			  ]
			}""";

	/** An example of a page of chargers. */
	public static final String CHARGER_PAGE = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "id": 2,
			        "created": "2026-12-31 02:30:00.123456Z",
			        "userId": 123,
			        "nodeId": 101,
			        "enabled": true,
			        "registrationStatus": "Accepted",
			        "connectorCount": 2,
			        "info": {
			          "id": "CP0001",
			          "chargePointVendor": "SolarNetwork",
			          "chargePointModel": "SolarNode",
			          "chargePointSerialNumber": "ABC123XYZ"
			        }
			      }
			    ]
			  }
			}""";

	/** An example of charger settings to save. */
	public static final String CHARGER_SETTINGS_INPUT = """
			{
			  "chargePointId": 2,
			  "userId": 123,
			  "publishToSolarIn": true,
			  "publishToSolarFlux": true,
			  "sourceIdTemplate": "/ocpp/cp/{chargerIdentifier}/{connectorId}/{location}"
			}""";

	/** An example of charger settings. */
	public static final String CHARGER_SETTINGS = """
			{
			  "success": true,
			  "data": {
			    "chargePointId": 2,
			    "userId": 123,
			    "created": "2026-12-31 02:30:00.123456Z",
			    "publishToSolarIn": true,
			    "publishToSolarFlux": true,
			    "sourceIdTemplate": "/ocpp/cp/{chargerIdentifier}/{connectorId}/{location}"
			  }
			}""";

	/** An example of a list of charger settings. */
	public static final String CHARGER_SETTINGS_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "chargePointId": 2,
			      "userId": 123,
			      "created": "2026-12-31 02:30:00.123456Z",
			      "publishToSolarIn": true,
			      "publishToSolarFlux": true,
			      "sourceIdTemplate": "/ocpp/cp/{chargerIdentifier}/{connectorId}/{location}"
			    }
			  ]
			}""";

	/** An example of a list of charger statuses. */
	public static final String CHARGER_STATUS_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "created": "2026-12-31 02:30:00.123456Z",
			      "userId": 123,
			      "chargePointId": 2,
			      "connectedTo": "70cc0964",
			      "sessionId": "883c009d-420d-4ff0-72bb-b6c54b3a09c3",
			      "connectedDate": "2026-12-31 02:30:18.553223Z"
			    },
			    {
			      "created": "2026-12-31 02:30:00.123456Z",
			      "userId": 123,
			      "chargePointId": 3,
			      "connectedDate": "2026-12-31 01:12:44.018552Z"
			    }
			  ]
			}""";

	/** An example of a list of charger action statuses. */
	public static final String CHARGER_ACTION_STATUS_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "created": "2026-12-31 02:30:00.123456Z",
			      "userId": 123,
			      "chargePointId": 2,
			      "evseId": 0,
			      "connectorId": 1,
			      "action": "MeterValues",
			      "messageId": "c07f5685-5d30-4bac-95c6-523cdc80fbbb",
			      "ts": "2026-12-31 02:30:26.454872Z"
			    }
			  ]
			}""";

	/** An example of a connector to save. */
	public static final String CONNECTOR_INPUT = """
			{
			  "chargePointId": 2,
			  "connectorId": 1,
			  "userId": 123,
			  "info": {
			    "status": "Available",
			    "errorCode": "NoError"
			  }
			}""";

	/** An example of a connector. */
	public static final String CONNECTOR = """
			{
			  "success": true,
			  "data": {
			    "chargePointId": 2,
			    "evseId": 0,
			    "connectorId": 1,
			    "userId": 123,
			    "created": "2026-12-31 02:30:00.123456Z",
			    "info": {
			      "evseId": 0,
			      "connectorId": 1,
			      "timestamp": "2026-12-31 02:30:00.123456Z",
			      "status": "Available",
			      "errorCode": "NoError"
			    }
			  }
			}""";

	/** An example of a list of connectors. */
	public static final String CONNECTOR_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "chargePointId": 2,
			      "evseId": 0,
			      "connectorId": 1,
			      "userId": 123,
			      "created": "2026-12-31 02:30:00.123456Z",
			      "info": {
			        "evseId": 0,
			        "connectorId": 1,
			        "timestamp": "2026-12-31 02:30:00.123456Z",
			        "status": "Available",
			        "errorCode": "NoError"
			      }
			    }
			  ]
			}""";

	/** An example of credentials to save. */
	public static final String CREDENTIAL_INPUT = """
			{
			  "userId": 123,
			  "username": "supercharger123",
			  "allowedChargePoints": [
			    "CP0001"
			  ]
			}""";

	/** An example of new credentials, with a generated password. */
	public static final String CREDENTIAL_CREATED = """
			{
			  "success": true,
			  "data": {
			    "id": 8,
			    "created": "2026-12-31 02:30:00.123456Z",
			    "userId": 123,
			    "username": "supercharger123",
			    "allowedChargePoints": [
			      "CP0001"
			    ],
			    "password": "mIhzTvVyn2mRtNIL7vVjUg"
			  }
			}""";

	/** An example of credentials. */
	public static final String CREDENTIAL = """
			{
			  "success": true,
			  "data": {
			    "id": 8,
			    "created": "2026-12-31 02:30:00.123456Z",
			    "userId": 123,
			    "username": "supercharger123",
			    "allowedChargePoints": [
			      "CP0001"
			    ]
			  }
			}""";

	/** An example of a list of credentials. */
	public static final String CREDENTIAL_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "id": 8,
			      "created": "2026-12-31 02:30:00.123456Z",
			      "userId": 123,
			      "username": "supercharger123",
			      "allowedChargePoints": [
			        "CP0001"
			      ]
			    }
			  ]
			}""";

	/** An example of a session to end. */
	public static final String SESSION_END_INPUT = """
			{
			  "id": "4372ced0-5555-4444-3333-fabe454cf141",
			  "endReason": "Remote",
			  "endAuthId": "E10F2832"
			}""";

	/** An example of an ended session. */
	public static final String SESSION_ENDED = """
			{
			  "success": true,
			  "data": true
			}""";

	/** An example of a charge session. */
	public static final String SESSION = """
			{
			  "success": true,
			  "data": {
			    "id": "4372ced0-5555-4444-3333-fabe454cf141",
			    "created": "2026-12-31 02:30:00Z",
			    "authId": "E10F2832",
			    "chargePointId": 2,
			    "evseId": 0,
			    "connectorId": 1,
			    "transactionId": "3",
			    "ended": "2026-12-31 03:24:36Z",
			    "endReason": "Local",
			    "endAuthId": "E10F2832",
			    "posted": "2026-12-31 03:24:37.92Z"
			  }
			}""";

	/** An example of a page of charge sessions. */
	public static final String SESSION_PAGE = """
			{
			  "success": true,
			  "data": {
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "id": "4372ced0-5555-4444-3333-fabe454cf141",
			        "created": "2026-12-31 02:30:00Z",
			        "authId": "E10F2832",
			        "chargePointId": 2,
			        "evseId": 0,
			        "connectorId": 1,
			        "transactionId": "3",
			        "ended": "2026-12-31 03:24:36Z",
			        "endReason": "Local",
			        "endAuthId": "E10F2832",
			        "posted": "2026-12-31 03:24:37.92Z"
			      }
			    ]
			  }
			}""";

	/** An example of a list of sessions that have not ended. */
	public static final String SESSION_INCOMPLETE_LIST = """
			{
			  "success": true,
			  "data": [
			    {
			      "id": "4372ced0-5555-4444-3333-fabe454cf141",
			      "created": "2026-12-31 02:30:00Z",
			      "authId": "E10F2832",
			      "chargePointId": 2,
			      "evseId": 0,
			      "connectorId": 1,
			      "transactionId": "3",
			      "endReason": "Unknown"
			    }
			  ]
			}""";

	/** An example of account settings to save. */
	public static final String SETTINGS_INPUT = """
			{
			  "userId": 123,
			  "publishToSolarIn": true,
			  "publishToSolarFlux": true,
			  "sourceIdTemplate": "/ocpp/cp/{chargerIdentifier}/{connectorId}/{location}"
			}""";

	/** An example of account settings. */
	public static final String SETTINGS = """
			{
			  "success": true,
			  "data": {
			    "userId": 123,
			    "created": "2026-12-31 02:30:00.123456Z",
			    "hid": "SkB8NBq3",
			    "publishToSolarIn": true,
			    "publishToSolarFlux": true,
			    "sourceIdTemplate": "/ocpp/cp/{chargerIdentifier}/{connectorId}/{location}"
			  }
			}""";

	/** An example of an account without settings. */
	public static final String SETTINGS_NONE = """
			{
			  "success": true
			}""";

}
