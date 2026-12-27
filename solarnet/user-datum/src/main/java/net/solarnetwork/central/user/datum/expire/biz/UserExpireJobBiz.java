/* ==================================================================
 * UserExpireJobBiz.java - 27/12/2026 2:20:00 pm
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

package net.solarnetwork.central.user.datum.expire.biz;

import net.solarnetwork.central.user.datum.expire.domain.ExpireUserDataConfiguration;

/**
 * Service API for operations related to datum expire jobs.
 *
 * <p>
 * This API is meant more for internal use by datum expire scheduling jobs.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public interface UserExpireJobBiz {

	/**
	 * Delete all expired data for a given configuration.
	 *
	 * <p>
	 * If the configuration has a token ID, then only the data allowed by the
	 * security policy that token has now is deleted. Without a token ID there
	 * is no such restriction.
	 * </p>
	 *
	 * @param config
	 *        the configuration to delete expired data for
	 * @return the count of expired data deleted
	 * @throws net.solarnetwork.central.security.AuthorizationException
	 *         if the token of the configuration does not exist, or can not be
	 *         used any more, in which case the ID of the exception is the token
	 *         ID, or its security policy does not allow any of the nodes or
	 *         sources of the configuration
	 */
	long deleteExpiredDataForConfiguration(ExpireUserDataConfiguration config);

}
