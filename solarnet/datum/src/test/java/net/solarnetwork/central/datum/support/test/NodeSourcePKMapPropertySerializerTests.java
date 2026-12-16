/* ==================================================================
 * NodeSourcePKMapPropertySerializerTests.java - 17/12/2026 7:49:03 am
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

package net.solarnetwork.central.datum.support.test;

import static org.assertj.core.api.BDDAssertions.entry;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.InstanceOfAssertFactories.map;
import org.junit.jupiter.api.Test;
import net.solarnetwork.central.datum.domain.NodeSourcePK;
import net.solarnetwork.central.datum.support.NodeSourcePKMapPropertySerializer;

/**
 * Test cases for the {@link NodeSourcePKMapPropertySerializer} class.
 *
 * @author matt
 * @version 1.0
 */
public class NodeSourcePKMapPropertySerializerTests {

	@Test
	public void serialize() {
		// GIVEN
		NodeSourcePK pk = new NodeSourcePK(1L, "/m");

		// WHEN
		Object result = new NodeSourcePKMapPropertySerializer().serialize(null, null, pk);

		// THEN
		// @formatter:off
		then(result)
			.as("Only node ID and source ID serialized, in that order")
			.asInstanceOf(map(String.class, Object.class))
			.containsExactly(entry("nodeId", 1L), entry("sourceId", "/m"))
			;
		// @formatter:on
	}

	@Test
	public void serialize_null() {
		// WHEN
		Object result = new NodeSourcePKMapPropertySerializer().serialize(null, null, null);

		// THEN
		then(result).as("Null value serialized as null").isNull();
	}

	@Test
	public void serialize_otherType() {
		// WHEN
		Object result = new NodeSourcePKMapPropertySerializer().serialize(null, null, "foo");

		// THEN
		then(result).as("Unsupported value serialized as null").isNull();
	}

}
