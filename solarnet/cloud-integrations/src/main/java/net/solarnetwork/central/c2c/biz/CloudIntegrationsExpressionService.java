/* ==================================================================
 * CloudIntegrationsExpressionService.java - 8/10/2024 7:59:23 am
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

package net.solarnetwork.central.c2c.biz;

import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.springframework.expression.Expression;
import org.springframework.util.PathMatcher;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPropertyConfiguration;
import net.solarnetwork.central.common.http.HttpOperations;
import net.solarnetwork.central.datum.biz.DatumStreamsAccessor;
import net.solarnetwork.central.datum.domain.DatumExpressionRoot;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.domain.datum.Datum;
import net.solarnetwork.domain.datum.DatumMetadataOperations;

/**
 * API for a service that can evaluate expressions.
 *
 * @author matt
 * @version 1.5
 */
public interface CloudIntegrationsExpressionService {

	/**
	 * The {@code topicId} used for user secrets.
	 *
	 * @since 1.3
	 */
	String USER_SECRET_TOPIC_ID = "c2c/i9n";

	/**
	 * Get a {@link PathMatcher} that can be used for source ID matching.
	 *
	 * @return the matcher, never {@code null}
	 * @since 1.1
	 */
	PathMatcher sourceIdPathMatcher();

	/**
	 * Create a standard datum expression root instance.
	 *
	 * @param userId
	 *        the owner user ID
	 * @param integrationId
	 *        the integration ID
	 * @param datum
	 *        the datum
	 * @param parameters
	 *        the parameters
	 * @param metadata
	 *        the metadata
	 * @param datumStreamsAccessor
	 *        the datum streams accessor
	 * @param httpOperations
	 *        the optional HTTP operations
	 * @return the root
	 * @since 1.1
	 */
	default DatumExpressionRoot createDatumExpressionRoot(Long userId, Long integrationId, Datum datum,
			@Nullable Map<String, ?> parameters, @Nullable DatumMetadataOperations metadata,
			@Nullable DatumStreamsAccessor datumStreamsAccessor,
			@Nullable HttpOperations httpOperations) {
		return createDatumExpressionRoot(userId, integrationId, datum, parameters, metadata,
				datumStreamsAccessor, httpOperations, null);
	}

	/**
	 * Create a standard datum expression root instance that is restricted to a
	 * security policy.
	 *
	 * <p>
	 * The policy is applied to the node metadata the root provides. The given
	 * {@code metadata} and {@code datumStreamsAccessor} are used as they are,
	 * so must be restricted already. User secrets are not restricted by a
	 * policy.
	 * </p>
	 *
	 * @param userId
	 *        the owner user ID
	 * @param integrationId
	 *        the integration ID
	 * @param datum
	 *        the datum
	 * @param parameters
	 *        the parameters
	 * @param metadata
	 *        the metadata
	 * @param datumStreamsAccessor
	 *        the datum streams accessor
	 * @param httpOperations
	 *        the optional HTTP operations
	 * @param policy
	 *        the policy to apply, or {@code null} for no restriction
	 * @return the root
	 * @since 1.5
	 */
	DatumExpressionRoot createDatumExpressionRoot(Long userId, Long integrationId, Datum datum,
			@Nullable Map<String, ?> parameters, @Nullable DatumMetadataOperations metadata,
			@Nullable DatumStreamsAccessor datumStreamsAccessor, @Nullable HttpOperations httpOperations,
			@Nullable SecurityPolicy policy);

	/**
	 * Get an {@link Expression} instance for a property configuration.
	 *
	 * @param property
	 *        the property configuration
	 * @return the expression
	 * @since 1.4
	 */
	Expression expression(CloudDatumStreamPropertyConfiguration property);

	/**
	 * Evaluate a property expression.
	 *
	 * @param <T>
	 *        the result type
	 * @param property
	 *        the property to evaluate
	 * @param root
	 *        the root object, for example a
	 *        {@link net.solarnetwork.domain.datum.DatumSamplesExpressionRoot}
	 * @param variables
	 *        optional expression variables
	 * @param resultClass
	 *        the result type
	 * @return the result
	 */
	default <T> @Nullable T evaluateDatumPropertyExpression(
			CloudDatumStreamPropertyConfiguration property, Object root,
			@Nullable Map<String, Object> variables, Class<T> resultClass) {
		return evaluateDatumPropertyExpression(expression(property), root, variables, resultClass);
	}

	/**
	 * Evaluate a property expression.
	 *
	 * @param <T>
	 *        the result type
	 * @param expression
	 *        the expression to evaluate
	 * @param root
	 *        the root object, for example a
	 *        {@link net.solarnetwork.domain.datum.DatumSamplesExpressionRoot}
	 * @param variables
	 *        optional expression variables
	 * @param resultClass
	 *        the result type
	 * @return the result
	 * @since 1.4
	 */
	<T> @Nullable T evaluateDatumPropertyExpression(Expression expression, Object root,
			@Nullable Map<String, Object> variables, Class<T> resultClass);
}
