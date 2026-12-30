/* ==================================================================
 * ApiTypeModelConverter.java - 30/12/2026 4:40:00 pm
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

package net.solarnetwork.central.reg.config;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.util.Iterator;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.core.converter.ModelConverter;
import io.swagger.v3.core.converter.ModelConverterContext;
import io.swagger.v3.core.util.Json;
import io.swagger.v3.oas.models.media.Schema;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.type.TypeFactory;

/**
 * Replace the domain types within generic types, such as
 * {@code Result<Domain>}, with the API types that document them.
 *
 * <p>
 * swagger-core names the schema of a generic type after the simple names of its
 * type arguments, so {@code Result<Domain>} of two domain types with the same
 * simple name, in different packages, would share one schema. Each API type has
 * a name of its own.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public class ApiTypeModelConverter implements ModelConverter {

	private final Map<Class<?>, Class<?>> apiTypes;

	/**
	 * Constructor.
	 *
	 * @param apiTypes
	 *        the mapping of domain type to API type
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public ApiTypeModelConverter(Map<Class<?>, Class<?>> apiTypes) {
		super();
		this.apiTypes = requireNonNullArgument(apiTypes, "apiTypes");
	}

	@SuppressWarnings("rawtypes")
	@Override
	public @Nullable Schema resolve(AnnotatedType type, ModelConverterContext context,
			Iterator<ModelConverter> chain) {
		if ( type.getType() != null ) {
			final TypeFactory factory = Json.mapper().getTypeFactory();
			final JavaType javaType = factory.constructType(type.getType());
			final JavaType apiType = withApiTypeArguments(javaType, factory);
			if ( apiType != javaType ) {
				type.type(apiType);
			}
		}
		return (chain.hasNext() ? chain.next().resolve(type, context, chain) : null);
	}

	private JavaType withApiTypeArguments(JavaType type, TypeFactory factory) {
		final int count = type.containedTypeCount();
		if ( count < 1 || type.isArrayType() ) {
			return type;
		}
		final JavaType[] args = new JavaType[count];
		boolean changed = false;
		for ( int i = 0; i < count; i++ ) {
			final JavaType arg = type.containedType(i);
			final Class<?> apiType = apiTypes.get(arg.getRawClass());
			args[i] = (apiType != null ? factory.constructType(apiType)
					: withApiTypeArguments(arg, factory));
			changed |= (args[i] != arg);
		}
		return (changed ? factory.constructParametricType(type.getRawClass(), args) : type);
	}

}
