/* ==================================================================
 * SecretApiExamples.java - 18/12/2026 10:09:45 am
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

package net.solarnetwork.central.reg.web.domain.secret;

/**
 * Secrets API documentation examples.
 *
 * <p>
 * The examples are based on real responses from a development server, from key
 * pairs and secrets that have since been deleted, with their names changed.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class SecretApiExamples {

	private SecretApiExamples() {
		// not available
	}

	/** A key pair save request example. */
	public static final String KEY_PAIR_INPUT = """
			{
			  "key": "c2c/i9n",
			  "keyPem": "-----BEGIN PRIVATE KEY-----\\nMIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQC...\\n-----END PRIVATE KEY-----",
			  "password": "Secret.123"
			}""";

	/** A key pair example. */
	public static final String KEY_PAIR = """
			{
			  "success": true,
			  "data": {
			    "userId": 1,
			    "key": "c2c/i9n",
			    "created": "2026-12-17 20:32:54.595413Z",
			    "modified": "2026-12-17 20:32:54.595413Z"
			  }
			}""";

	/** A key pair list example. */
	public static final String KEY_PAIR_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 1,
			    "startingOffset": 0,
			    "returnedResultCount": 1,
			    "results": [
			      {
			        "userId": 1,
			        "key": "c2c/i9n",
			        "created": "2026-12-17 20:32:54.595413Z",
			        "modified": "2026-12-17 20:32:54.722804Z"
			      }
			    ]
			  }
			}""";

	/** A secret save request example. */
	public static final String SECRET_INPUT = """
			{
			  "topic": "c2c/i9n",
			  "key": "my-service-password",
			  "secretValue": "foobar"
			}""";

	/** A secret example. */
	public static final String SECRET = """
			{
			  "success": true,
			  "data": {
			    "userId": 1,
			    "topic": "c2c/i9n",
			    "key": "my-service-password",
			    "created": "2026-12-17 20:33:01.367469Z",
			    "modified": "2026-12-17 20:33:01.367469Z"
			  }
			}""";

	/** A secret list example. */
	public static final String SECRET_LIST = """
			{
			  "success": true,
			  "data": {
			    "totalResults": 4,
			    "startingOffset": 0,
			    "returnedResultCount": 2,
			    "results": [
			      {
			        "userId": 1,
			        "topic": "c2c/i9n",
			        "key": "my-api-key",
			        "created": "2026-12-17 20:33:01.443453Z",
			        "modified": "2026-12-17 20:33:01.443453Z"
			      },
			      {
			        "userId": 1,
			        "topic": "c2c/i9n",
			        "key": "my-service-password",
			        "created": "2026-12-17 20:33:01.367469Z",
			        "modified": "2026-12-17 20:33:01.75482Z"
			      }
			    ]
			  }
			}""";

}
