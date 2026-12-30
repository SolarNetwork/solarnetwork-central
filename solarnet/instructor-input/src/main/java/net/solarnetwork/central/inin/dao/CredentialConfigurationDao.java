/* ==================================================================
 * CredentialConfigurationDao.java - 21/02/2024 6:54:17 am
 *
 * Copyright 2024 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.inin.dao;

import net.solarnetwork.central.common.dao.GenericCompositeKey2Dao;
import net.solarnetwork.central.dao.UserModifiableEnabledStatusDao;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.inin.domain.CredentialConfiguration;
import net.solarnetwork.dao.FilterableDao;

/**
 * DAO API for {@link CredentialConfiguration} entities.
 *
 * <p>
 * Saving an existing entity without a password does not change its password,
 * except for an OAuth credential, whose existing password is removed.
 * </p>
 *
 * @author matt
 * @version 1.1
 */
public interface CredentialConfigurationDao
		extends GenericCompositeKey2Dao<CredentialConfiguration, UserLongCompositePK, Long, Long>,
		FilterableDao<CredentialConfiguration, UserLongCompositePK, CredentialFilter>,
		UserModifiableEnabledStatusDao<CredentialFilter> {

}
