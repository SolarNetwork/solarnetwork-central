/* ==================================================================
 * Dnp3ServerAuthorizationFilterInput.java - 1/01/2027 5:30:00 pm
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

import java.util.List;
import org.jspecify.annotations.Nullable;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.dnp3.dao.BasicFilter;

/**
 * Search criteria of the DNP3 server authorizations to update.
 *
 * @author matt
 * @version 1.0
 */
@Schema(name = "Dnp3ServerAuthorizationFilterInput", description = """
		The search criteria of the server authorizations to update. All that are given must
		match, and without any, everything does. A single value and a list of the same kind are
		combined. A property that is not one of these, a `null`, and an
		empty list get a `422` response.""",
		additionalProperties = Schema.AdditionalPropertiesValue.FALSE)
@JsonPropertyOrder({ "serverId", "serverIds", "identifier", "identifiers", "enabled" })
public class Dnp3ServerAuthorizationFilterInput extends Dnp3ServerFilterInput {

	@Schema(description = "A single identifier to match.")
	@JsonSetter(nulls = Nulls.FAIL)
	private @Nullable String identifier;

	@Schema(description = "A list of identifiers to match.")
	@JsonSetter(nulls = Nulls.FAIL, contentNulls = Nulls.FAIL)
	private @Nullable List<String> identifiers;

	@Override
	protected void populateFilter(BasicFilter filter) {
		super.populateFilter(filter);
		filter.setIdentifiers(values("identifiers", identifier, identifiers).toArray(String[]::new));
	}

	/**
	 * Get the identifier.
	 *
	 * @return the value to match
	 */
	public final @Nullable String getIdentifier() {
		return identifier;
	}

	/**
	 * Set the identifier.
	 *
	 * @param identifier
	 *        the value to match
	 */
	public final void setIdentifier(@Nullable String identifier) {
		this.identifier = identifier;
	}

	/**
	 * Get the identifiers.
	 *
	 * @return the value to match
	 */
	public final @Nullable List<String> getIdentifiers() {
		return identifiers;
	}

	/**
	 * Set the identifiers.
	 *
	 * @param identifiers
	 *        the value to match
	 */
	public final void setIdentifiers(@Nullable List<String> identifiers) {
		this.identifiers = identifiers;
	}

}
