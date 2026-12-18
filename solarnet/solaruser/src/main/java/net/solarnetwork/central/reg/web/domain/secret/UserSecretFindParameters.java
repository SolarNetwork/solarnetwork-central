/* ==================================================================
 * UserSecretFindParameters.java - 18/12/2026 10:07:12 am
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

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.web.domain.ApiDocs;
import net.solarnetwork.central.web.domain.PagingParameters;

/**
 * Secret search criteria.
 *
 * <p>
 * This is an API documentation type only: nothing implements it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "UserSecretFindParameters", description = "Secret search criteria.")
@JsonPropertyOrder({ "topic", "topics", "key", "keys", "max", "offset" })
public interface UserSecretFindParameters extends PagingParameters {

	/**
	 * Get the topic.
	 *
	 * @return the value
	 */
	@Schema(description = "A single topic (key pair name) to match.")
	String getTopic();

	/**
	 * Get the topics.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of topics (key pair names) to match. " + ApiDocs.LIST_FORMS)
	String[] getTopics();

	/**
	 * Get the key.
	 *
	 * @return the value
	 */
	@Schema(description = "A single secret name to match.")
	String getKey();

	/**
	 * Get the keys.
	 *
	 * @return the value
	 */
	@Schema(description = "A list of secret names to match. " + ApiDocs.LIST_FORMS)
	String[] getKeys();

}
