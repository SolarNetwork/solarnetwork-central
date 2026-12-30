/* ==================================================================
 * CloudControlFilter.java - 3/11/2025 7:09:56 am
 *
 * Copyright 2025 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.c2c.dao;

import net.solarnetwork.central.common.dao.ControlCriteria;
import net.solarnetwork.central.common.dao.EnabledCriteria;
import net.solarnetwork.central.common.dao.IdentifiableCriteria;
import net.solarnetwork.central.common.dao.NameCriteria;
import net.solarnetwork.central.common.dao.NodeCriteria;

/**
 * A filter for cloud control entities.
 *
 * @author matt
 * @version 1.1
 */
public interface CloudControlFilter
		extends CloudIntegrationsFilter, CloudIntegrationCriteria, CloudControlCriteria, NodeCriteria,
		ControlCriteria, IdentifiableCriteria, NameCriteria, EnabledCriteria {

}
