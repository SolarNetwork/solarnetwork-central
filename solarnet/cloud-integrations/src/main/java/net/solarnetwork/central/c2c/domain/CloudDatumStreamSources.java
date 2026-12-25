/* ==================================================================
 * CloudDatumStreamSources.java - 26/12/2026 1:15:00 pm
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

package net.solarnetwork.central.c2c.domain;

import java.util.Set;

/**
 * The complete set of sources a cloud datum stream can produce datum for.
 *
 * <p>
 * Some cloud services provide datum for any number of devices, and generate a
 * source ID for each one by adding a device identifier to the source ID of the
 * datum stream. Those source IDs are not known until the cloud service is
 * queried, so only their prefix is provided here.
 * </p>
 *
 * @param sourceIds
 *        the exact source IDs
 * @param sourceIdPrefixes
 *        the prefixes of generated source IDs, without the {@code /} that
 *        follows the prefix in every generated source ID
 * @author matt
 * @version 1.0
 */
public record CloudDatumStreamSources(Set<String> sourceIds, Set<String> sourceIdPrefixes) {

	/**
	 * Constructor.
	 */
	public CloudDatumStreamSources {
		sourceIds = Set.copyOf(sourceIds);
		sourceIdPrefixes = Set.copyOf(sourceIdPrefixes);
	}

	/**
	 * Test if no sources can be produced.
	 *
	 * @return {@code true} if there are no source IDs and no prefixes
	 */
	public boolean isEmpty() {
		return sourceIds.isEmpty() && sourceIdPrefixes.isEmpty();
	}

}
