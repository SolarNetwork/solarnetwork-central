/* ==================================================================
 * IterableModelConverterTests.java - 18/12/2026 9:40:21 am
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

package net.solarnetwork.central.web.support.test;

import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.oas.models.media.Schema;
import net.solarnetwork.central.web.support.IterableModelConverter;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.Result;
import tools.jackson.databind.JavaType;

/**
 * Test cases for the {@link IterableModelConverter} class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings({ "rawtypes", "unchecked" })
public class IterableModelConverterTests {

	/**
	 * A type for the tests.
	 */
	public static class Thing {

		private String name;

		/**
		 * Get the name.
		 *
		 * @return the name
		 */
		public String getName() {
			return name;
		}

		/**
		 * Set the name.
		 *
		 * @param name
		 *        the name to set
		 */
		public void setName(String name) {
			this.name = name;
		}

	}

	/**
	 * A type with a list property, for the tests.
	 */
	public static class ThingList {

		private List<Thing> things;

		/**
		 * Get the things.
		 *
		 * @return the things
		 */
		public List<Thing> getThings() {
			return things;
		}

		/**
		 * Set the things.
		 *
		 * @param things
		 *        the things to set
		 */
		public void setThings(List<Thing> things) {
			this.things = things;
		}

	}

	private ModelConverters converters;

	@BeforeEach
	public void setup() {
		converters = new ModelConverters(true);
		converters.addConverter(new IterableModelConverter());
	}

	private static JavaType type(Class<?> type, Class<?>... parameters) {
		return Json.mapper().getTypeFactory().constructParametricType(type, parameters);
	}

	private static JavaType type(Class<?> type, JavaType... parameters) {
		return Json.mapper().getTypeFactory().constructParametricType(type, parameters);
	}

	@Test
	public void filterResults_resultsArray() {
		// WHEN
		Map<String, Schema> result = converters
				.readAll(new AnnotatedType(type(FilterResults.class, Thing.class, Long.class)));

		// THEN
		// @formatter:off
		then(result)
			.as("Page and item schemas resolved")
			.containsKeys("FilterResultsThingLong", "Thing")
			;
		Schema page = result.get("FilterResultsThingLong");
		then(page.getTypes())
			.as("Page is still an object, although FilterResults implements Iterable")
			.containsExactly("object")
			;
		then((Schema) page.getProperties().get("results"))
			.as("Results resolved as an array")
			.returns(List.of("array"), from(s -> List.copyOf(s.getTypes())))
			.extracting(Schema::getItems)
			.as("Array items refer to the item schema")
			.returns("#/components/schemas/Thing", from(Schema::get$ref))
			;
		// @formatter:on
	}

	@Test
	public void resultData_iterableOfScalar() {
		// WHEN
		Map<String, Schema> result = converters
				.readAll(new AnnotatedType(type(Result.class, type(Iterable.class, String.class))));

		// THEN
		// @formatter:off
		then(result)
			.as("Envelope schema resolved")
			.containsKey("ResultIterableString")
			;
		then((Schema) result.get("ResultIterableString").getProperties().get("data"))
			.as("Data resolved as an array")
			.returns(List.of("array"), from(s -> List.copyOf(s.getTypes())))
			.extracting(Schema::getItems)
			.as("Array items are strings")
			.returns(List.of("string"), from(s -> List.copyOf(s.getTypes())))
			.returns(null, from(Schema::get$ref))
			;
		// @formatter:on
	}

	@Test
	public void collection_unchanged() {
		// WHEN
		Map<String, Schema> result = converters.readAll(new AnnotatedType(ThingList.class));

		// THEN
		// @formatter:off
		then((Schema) result.get("ThingList").getProperties().get("things"))
			.as("List still resolved as an array by the rest of the chain")
			.returns(List.of("array"), from(s -> List.copyOf(s.getTypes())))
			.extracting(Schema::getItems)
			.returns("#/components/schemas/Thing", from(Schema::get$ref))
			;
		// @formatter:on
	}

}
