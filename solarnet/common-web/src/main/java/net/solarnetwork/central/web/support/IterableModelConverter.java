/* ==================================================================
 * IterableModelConverter.java - 18/12/2026 9:10:12 am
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

package net.solarnetwork.central.web.support;

import java.lang.reflect.Type;
import java.util.Iterator;
import org.jspecify.annotations.Nullable;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverter;
import io.swagger.v3.core.converter.ModelConverterContext;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.Schema;
import tools.jackson.databind.JavaType;

/**
 * Swagger model converter that resolves {@link Iterable} types as arrays.
 *
 * <p>
 * swagger-core resolves collections such as {@code List<T>} as an array of
 * {@code T}, but leaves a plain {@code Iterable<T>} without a type.
 * {@code FilterResults.getResults()}, and some response data, are declared as
 * {@code Iterable<T>}, so this converter resolves them as an array of
 * {@code T}, with the rest of the converter chain resolving {@code T}. That way
 * any replacement registered for {@code T}, such as with springdoc's
 * {@code SpringDocUtils.replaceWithClass()}, applies to the array items too.
 * </p>
 *
 * <p>
 * Only {@code Iterable} itself is resolved this way: a type that implements
 * {@code Iterable}, such as {@code FilterResults}, is left to the rest of the
 * chain.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public class IterableModelConverter implements ModelConverter {

	/**
	 * Constructor.
	 */
	public IterableModelConverter() {
		super();
	}

	@SuppressWarnings("rawtypes")
	@Override
	public @Nullable Schema resolve(AnnotatedType type, ModelConverterContext context,
			Iterator<ModelConverter> chain) {
		final JavaType javaType = javaType(type.getType());
		if ( javaType != null && javaType.getRawClass() == Iterable.class ) {
			final JavaType itemType = (javaType.containedTypeCount() > 0 ? javaType.containedType(0)
					: Json.mapper().getTypeFactory().constructType(Object.class));
			Schema items = context.resolve(new AnnotatedType(itemType).resolveAsRef(true));
			if ( items != null && items.get$ref() == null && items.getName() != null ) {
				items = new Schema<>().$ref(Components.COMPONENTS_SCHEMAS_REF + items.getName());
			}
			ArraySchema result = new ArraySchema();
			result.setItems(items);
			return result;
		}
		return (chain.hasNext() ? chain.next().resolve(type, context, chain) : null);
	}

	private static @Nullable JavaType javaType(@Nullable Type type) {
		if ( type == null ) {
			return null;
		}
		if ( type instanceof JavaType t ) {
			return t;
		}
		return Json.mapper().getTypeFactory().constructType(type);
	}

}
