/* ==================================================================
 * StreamDatumFilterCommandTests.java - 16/12/2026 5:10:12 pm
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

package net.solarnetwork.central.datum.domain.test;

import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import org.junit.jupiter.api.Test;
import org.springframework.beans.MutablePropertyValues;
import org.springframework.validation.DataBinder;
import net.solarnetwork.central.datum.domain.StreamDatumFilterCommand;
import net.solarnetwork.central.datum.v2.support.DatumJsonUtils;

/**
 * Test cases for the {@link StreamDatumFilterCommand} class.
 *
 * @author matt
 * @version 1.0
 */
public class StreamDatumFilterCommandTests {

	@Test
	public void bind_propertyName() {
		// GIVEN
		final StreamDatumFilterCommand cmd = new StreamDatumFilterCommand();
		final DataBinder binder = new DataBinder(cmd);

		// WHEN
		binder.bind(new MutablePropertyValues().add("propertyName", "watts"));

		// THEN
		// @formatter:off
		then(cmd)
			.as("Single property name bound as the property names array")
			.returns(new String[] { "watts" }, from(StreamDatumFilterCommand::getPropertyNames))
			.as("Single property name available")
			.returns("watts", from(StreamDatumFilterCommand::getPropertyName))
			;
		// @formatter:on
	}

	@Test
	public void setPropertyName_null() {
		// GIVEN
		final StreamDatumFilterCommand cmd = new StreamDatumFilterCommand();
		cmd.setPropertyNames(new String[] { "a", "b" });

		// WHEN
		cmd.setPropertyName(null);

		// THEN
		// @formatter:off
		then(cmd)
			.as("Null property name clears the property names")
			.returns(null, from(StreamDatumFilterCommand::getPropertyNames))
			;
		// @formatter:on
	}

	@Test
	public void deserializeJson_propertyName() {
		// WHEN
		final StreamDatumFilterCommand cmd = DatumJsonUtils.DATUM_JSON_OBJECT_MAPPER
				.readValue("{\"propertyName\":\"watts\"}", StreamDatumFilterCommand.class);

		// THEN
		// @formatter:off
		then(cmd)
			.as("Single property name read as the property names array")
			.returns(new String[] { "watts" }, from(StreamDatumFilterCommand::getPropertyNames))
			;
		// @formatter:on
	}

	@Test
	public void serializeJson_propertyNames() {
		// GIVEN
		final StreamDatumFilterCommand cmd = new StreamDatumFilterCommand();
		cmd.setPropertyNames(new String[] { "a", "b" });

		// WHEN
		final String json = DatumJsonUtils.DATUM_JSON_OBJECT_MAPPER.writeValueAsString(cmd);

		// THEN
		// @formatter:off
		then(json)
			.as("Property names written as an array")
			.contains("\"propertyNames\":[\"a\",\"b\"]")
			.as("Single property name alias not written")
			.doesNotContain("\"propertyName\":")
			;
		// @formatter:on
	}

}
