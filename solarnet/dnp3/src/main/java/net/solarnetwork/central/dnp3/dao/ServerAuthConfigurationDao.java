/* ==================================================================
 * ServerAuthConfigurationDao.java - 5/08/2023 11:54:33 am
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

package net.solarnetwork.central.dnp3.dao;

import java.time.Instant;
import org.jspecify.annotations.Nullable;
import net.solarnetwork.central.common.dao.GenericCompositeKey3Dao;
import net.solarnetwork.central.dao.UserModifiableEnabledStatusDao;
import net.solarnetwork.central.dnp3.domain.ServerAuthConfiguration;
import net.solarnetwork.central.domain.UserLongStringCompositePK;
import net.solarnetwork.dao.FilterableDao;

/**
 * DAO API for {@link ServerAuthConfiguration} entities.
 *
 * @author matt
 * @version 1.1
 */
public interface ServerAuthConfigurationDao extends
		GenericCompositeKey3Dao<ServerAuthConfiguration, UserLongStringCompositePK, Long, Long, String>,
		FilterableDao<ServerAuthConfiguration, UserLongStringCompositePK, ServerFilter>,
		UserModifiableEnabledStatusDao<ServerFilter> {

	@Override
	default ServerAuthConfiguration entityKey(UserLongStringCompositePK id) {
		return new ServerAuthConfiguration(id, Instant.EPOCH, "");
	}

	/**
	 * Get the server auth that lets a client with an identifier connect.
	 *
	 * <p>
	 * Both the auth and its server must be enabled. Identifier values are
	 * assumed to be globally unique.
	 * </p>
	 *
	 * @param identifier
	 *        the identifier to search for
	 * @return the entity, or {@code null} if not found, or if it or its server
	 *         is not enabled
	 */
	@Nullable
	ServerAuthConfiguration findForIdentifier(String identifier);

}
