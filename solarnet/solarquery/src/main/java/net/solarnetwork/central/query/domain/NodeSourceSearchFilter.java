/* ==================================================================
 * NodeSourceSearchFilter.java - 7/02/2025 2:13:45 pm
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

package net.solarnetwork.central.query.domain;

import org.jspecify.annotations.Nullable;

/**
 * Search filter for node/source based data.
 * 
 * <p>
 * This class is used for API documentation only.
 * </p>
 * 
 * @author matt
 * @version 1.1
 */
public interface NodeSourceSearchFilter {

	/**
	 * Get the node ID.
	 * 
	 * @return the node ID
	 */
	@Nullable
	Long getNodeId();

	/**
	 * Get the source ID.
	 * 
	 * @return the source ID
	 */
	@Nullable
	String getSourceId();

}
