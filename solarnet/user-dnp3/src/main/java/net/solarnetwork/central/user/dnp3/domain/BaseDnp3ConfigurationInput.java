/* ==================================================================
 * BaseDnp3ConfigurationInput.java - 7/08/2023 10:35:04 am
 *
 * Copyright 2023 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.dnp3.domain;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import io.swagger.v3.oas.annotations.media.Schema;
import net.solarnetwork.central.dao.BaseUserModifiableEntity;
import net.solarnetwork.central.domain.UserRelatedCompositeKey;

/**
 * Base DTO for DNP3 configuration.
 *
 * @param <C>
 *        the configuration type
 * @param <K>
 *        the key type
 * @author matt
 * @version 1.2
 */
public abstract class BaseDnp3ConfigurationInput<C extends BaseUserModifiableEntity<C, K>, K extends UserRelatedCompositeKey<K>>
		implements Dnp3ConfigurationInput<C, K> {

	@Schema(description = """
			`true` if it can be used. It is `false` if left out, also in an update.""", example = "true")
	private boolean enabled;

	/**
	 * Populate input properties onto a configuration instance.
	 *
	 * @param conf
	 *        the configuration to populate
	 */
	protected void populateConfiguration(C conf) {
		requireNonNullArgument(conf, "conf");

		// if the most-specific key component is not assigned, set the modified date to the creation date
		if ( !conf.id().keyComponentIsAssigned(conf.id().keyComponentLength() - 1) ) {
			conf.setModified(conf.created());
		}

		conf.setEnabled(enabled);
	}

	/**
	 * Get the enabled flag.
	 *
	 * @return the enabled
	 */
	public boolean isEnabled() {
		return enabled;
	}

	/**
	 * Set the enabled flag.
	 *
	 * @param enabled
	 *        the enabled to set
	 */
	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

}
