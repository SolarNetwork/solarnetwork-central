/* ==================================================================
 * BaseCloudDatumStreamService.java - 7/10/2024 7:35:35 am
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

package net.solarnetwork.central.c2c.biz.impl;

import static java.util.stream.StreamSupport.stream;
import static net.solarnetwork.central.c2c.biz.impl.CloudIntegrationsUtils.nextTickStart;
import static net.solarnetwork.central.c2c.domain.CloudIntegrationsConfigurationEntity.PLACEHOLDERS_SERVICE_PROPERTY;
import static net.solarnetwork.central.datum.support.OrderedDatumSamplesBuffer.greatestTimestamp;
import static net.solarnetwork.central.datum.support.OrderedDatumSamplesBuffer.leastTimestamp;
import static net.solarnetwork.central.domain.CommonUserEvents.eventForUserRelatedKey;
import static net.solarnetwork.central.security.AuthorizationException.requireNonNullObject;
import static net.solarnetwork.util.NumberUtils.narrow;
import static net.solarnetwork.util.NumberUtils.parseNumber;
import static net.solarnetwork.util.ObjectUtils.nonnull;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import static net.solarnetwork.util.StringUtils.expandTemplateString;
import static net.solarnetwork.util.StringUtils.nonEmptyString;
import static org.springframework.util.StringUtils.delimitedListToStringArray;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAmount;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Map.Entry;
import java.util.SequencedCollection;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.cache.Cache;
import org.jspecify.annotations.Nullable;
import org.springframework.context.MessageSource;
import org.springframework.core.retry.RetryException;
import org.springframework.core.retry.RetryOperations;
import org.springframework.core.retry.Retryable;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionException;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.validation.BindException;
import org.springframework.validation.Errors;
import org.threeten.extra.Interval;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.c2c.biz.CloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.CloudIntegrationsExpressionService;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamMappingConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamPropertyConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudIntegrationConfigurationDao;
import net.solarnetwork.central.c2c.domain.BasicCloudDatumStreamLocalizedServiceInfo;
import net.solarnetwork.central.c2c.domain.BasicQueryFilter;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamMappingConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPropertyConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamQueryFilter;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamSources;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.c2c.support.CloudDatumStreamPolicyUtils;
import net.solarnetwork.central.common.http.HttpOperations;
import net.solarnetwork.central.dao.SecurityTokenDao;
import net.solarnetwork.central.datum.biz.DatumStreamsAccessor;
import net.solarnetwork.central.datum.biz.QueryAuditor;
import net.solarnetwork.central.datum.support.BasicDatumStreamsAccessor;
import net.solarnetwork.central.datum.support.LazyDatumMetadataOperations;
import net.solarnetwork.central.datum.support.OrderedDatumSamplesBuffer;
import net.solarnetwork.central.datum.support.QueryingDatumStreamsAccessor;
import net.solarnetwork.central.datum.support.SecurityPolicyDatumStreamsAccessor;
import net.solarnetwork.central.datum.v2.dao.BasicDatumCriteria;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.datum.v2.dao.DatumStreamMetadataDao;
import net.solarnetwork.central.datum.v2.domain.Datum;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserLongStringCompositePK;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.SecurityToken;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.domain.LocalizedServiceInfo;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.domain.datum.DatumId;
import net.solarnetwork.domain.datum.DatumMetadataOperations;
import net.solarnetwork.domain.datum.DatumSamples;
import net.solarnetwork.domain.datum.DatumSamplesExpressionRoot;
import net.solarnetwork.domain.datum.DatumSamplesType;
import net.solarnetwork.domain.datum.DatumStreamIdentity;
import net.solarnetwork.domain.datum.GeneralDatum;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;
import net.solarnetwork.domain.datum.MutableDatum;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadataId;
import net.solarnetwork.service.RemoteServiceException;
import net.solarnetwork.settings.SettingSpecifier;
import net.solarnetwork.settings.TextFieldSettingSpecifier;
import net.solarnetwork.settings.ToggleSettingSpecifier;
import net.solarnetwork.settings.support.BasicTextFieldSettingSpecifier;
import net.solarnetwork.settings.support.BasicToggleSettingSpecifier;
import net.solarnetwork.util.CollectionUtils;
import net.solarnetwork.util.IntRange;
import net.solarnetwork.util.NumberUtils;
import net.solarnetwork.util.StringUtils;
import tools.jackson.databind.JsonNode;

/**
 * Base implementation of {@link CloudDatumStreamService}.
 *
 * @author matt
 * @version 2.8
 */
public abstract class BaseCloudDatumStreamService extends BaseCloudIntegrationsIdentifiableService
		implements CloudDatumStreamService {

	/**
	 * The {@code energyValidationThreshold} property default value.
	 *
	 * @since 2.3
	 */
	public static final double DEFAULT_ENERGY_VALIDATION_THRESHOLD = 10.0;

	/**
	 * The {@code timeGapValidationThreshold} property default value.
	 *
	 * @since 2.3
	 */
	public static final Duration DEFAULT_TIME_GAP_VALIDATION_THRESHOLD = Duration.ofDays(3);

	/**
	 * A setting specifier for the {@code UPPER_CASE_SOURCE_ID_SETTING}.
	 *
	 * @since 1.12
	 */
	public static final ToggleSettingSpecifier UPPER_CASE_SOURCE_ID_SETTING_SPECIFIER = new BasicToggleSettingSpecifier(
			UPPER_CASE_SOURCE_ID_SETTING, false);

	/**
	 * A setting specifier for the {@code SOURCE_ID_MAP_SETTING}.
	 *
	 * @since 1.16
	 */
	public static final TextFieldSettingSpecifier SOURCE_ID_MAP_SETTING_SPECIFIER = new BasicTextFieldSettingSpecifier(
			SOURCE_ID_MAP_SETTING, null);

	/**
	 * A setting specifier for the {@code VIRTUAL_SOURCE_IDS_SETTING}.
	 *
	 * @since 1.16
	 */
	public static final TextFieldSettingSpecifier VIRTUAL_SOURCE_IDS_SETTING_SPECIFIER = new BasicTextFieldSettingSpecifier(
			VIRTUAL_SOURCE_IDS_SETTING, null);

	/**
	 * A setting specifier for the {@code OPERATIONAL_DATE_RANGES_SETTING}.
	 *
	 * @since 2.3
	 */
	public static final TextFieldSettingSpecifier OPERATIONAL_DATE_RANGES_SETTING_SPECIFIER = new BasicTextFieldSettingSpecifier(
			OPERATIONAL_DATE_RANGES_SETTING, null);

	/**
	 * A setting specifier for the {@code VALIDATION_IGNORE_SETTING}.
	 *
	 * @since 2.3
	 */
	public static final TextFieldSettingSpecifier VALIDATION_IGNORE_SETTING_SPECIFIER = new BasicTextFieldSettingSpecifier(
			VALIDATION_IGNORE_SETTING, null);

	/**
	 * A setting specifier for the {@code ENERGY_VALIDATION_THRESHOLD_SETTING}.
	 *
	 * @since 2.3
	 */
	public static final TextFieldSettingSpecifier ENERGY_VALIDATION_THRESHOLD_SETTING_SPECIFIER = new BasicTextFieldSettingSpecifier(
			ENERGY_VALIDATION_THRESHOLD_SETTING,
			String.valueOf((long) DEFAULT_ENERGY_VALIDATION_THRESHOLD));

	/**
	 * A setting specifier for the
	 * {@code TIME_GAP_VALIDATION_THRESHOLD_SETTING}.
	 *
	 * @since 2.3
	 */
	public static final TextFieldSettingSpecifier TIME_GAP_VALIDATION_THRESHOLD_SETTING_SPECIFIER = new BasicTextFieldSettingSpecifier(
			TIME_GAP_VALIDATION_THRESHOLD_SETTING, DEFAULT_TIME_GAP_VALIDATION_THRESHOLD.toString());

	/**
	 * The default duration used if the
	 * {@link #MULTI_STREAM_MAXIMUM_LAG_SETTING} is not defined.
	 *
	 * @since 1.19
	 */
	public static final Duration DEFAULT_MULTI_STREAM_MAXIMUM_LAG = Duration.ofHours(3);

	/**
	 * The setting for a "multiple datum stream" maximum lag, when a stream
	 * within a set of multiple streams lags behind the others.
	 *
	 * <p>
	 * The value can be an ISO duration like {@code PT2H} for "2 hours" or an
	 * integer number of seconds.
	 * </p>
	 *
	 * @since 1.19
	 */
	public static final String MULTI_STREAM_MAXIMUM_LAG_SETTING = "multiStreamMaximumLag";

	/**
	 * A setting specifier for the {@code MULTI_STREAM_MAXIMUM_LAG_SETTING}.
	 *
	 * @since 1.19
	 */
	public static final TextFieldSettingSpecifier MULTI_STREAM_MAXIMUM_LAG_SETTING_SPECIFIER = new BasicTextFieldSettingSpecifier(
			MULTI_STREAM_MAXIMUM_LAG_SETTING, DEFAULT_MULTI_STREAM_MAXIMUM_LAG.toString());

	/**
	 * The expression parameter name for a datum stream mapping configuration
	 * ID.
	 *
	 * @since 2.5
	 */
	public static final String DATUM_STREAM_MAPPING_ID_PARAM = "datumStreamMappingId";

	/**
	 * The expression parameter name for an integration configuration ID.
	 *
	 * @since 2.5
	 */
	public static final String INTEGRATION_ID_PARAM = "integrationId";

	/**
	 * The expression parameter name for the resolved set of all source IDs
	 * configured on a datum stream.
	 *
	 * <p>
	 * This will include the mapped source IDs and virtual source IDs, all with
	 * placeholders resolved.
	 * </p>
	 *
	 * @since 2.5
	 */
	public static final String ALL_SOURCE_IDS_PARAM = "allSourceIds";

	/**
	 * The expression parameter name for the resolved set of mapped source IDs
	 * configured on a datum stream.
	 *
	 * <p>
	 * This will include just the mapped source IDs, with placeholders resolved.
	 * </p>
	 *
	 * @since 2.5
	 */
	public static final String MAPPED_SOURCE_IDS_PARAM = "mappedSourceIds";

	/** A clock to use. */
	protected final Clock clock;

	/** The integration configuration entity DAO. */
	protected final CloudIntegrationConfigurationDao integrationDao;

	/** The datum stream configuration DAO. */
	protected final CloudDatumStreamConfigurationDao datumStreamDao;

	/** The datum stream mapping configuration DAO. */
	protected final CloudDatumStreamMappingConfigurationDao datumStreamMappingDao;

	/** The datum stream property configuration DAO. */
	protected final CloudDatumStreamPropertyConfigurationDao datumStreamPropertyDao;

	/** The expression service. */
	protected final CloudIntegrationsExpressionService expressionService;

	private @Nullable DatumEntityDao datumDao;
	private @Nullable DatumStreamMetadataDao datumStreamMetadataDao;
	private @Nullable QueryAuditor queryAuditor;
	private @Nullable Cache<ObjectDatumStreamMetadataId, GeneralDatumMetadata> datumStreamMetadataCache;
	private @Nullable RetryOperations retryOps;
	private @Nullable SecurityTokenDao securityTokenDao;
	private double energyValidationThreshold = DEFAULT_ENERGY_VALIDATION_THRESHOLD;
	private Duration timeGapValidationThreshold = DEFAULT_TIME_GAP_VALIDATION_THRESHOLD;

	/**
	 * Constructor.
	 *
	 * @param serviceIdentifier
	 *        the service identifier
	 * @param displayName
	 *        the display name
	 * @param clock
	 *        the clock to use
	 * @param userEventAppenderBiz
	 *        the user event appender service
	 * @param encryptor
	 *        the sensitive key encryptor
	 * @param expressionService
	 *        the expression service
	 * @param integrationDao
	 *        the integration DAO
	 * @param datumStreamDao
	 *        the datum stream DAO
	 * @param datumStreamMappingDao
	 *        the datum stream mapping DAO
	 * @param datumStreamPropertyDao
	 *        the datum stream property DAO
	 * @param settings
	 *        the service settings
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public BaseCloudDatumStreamService(String serviceIdentifier, String displayName, Clock clock,
			UserEventAppenderBiz userEventAppenderBiz, TextEncryptor encryptor,
			CloudIntegrationsExpressionService expressionService,
			CloudIntegrationConfigurationDao integrationDao,
			CloudDatumStreamConfigurationDao datumStreamDao,
			CloudDatumStreamMappingConfigurationDao datumStreamMappingDao,
			CloudDatumStreamPropertyConfigurationDao datumStreamPropertyDao,
			List<SettingSpecifier> settings) {
		super(serviceIdentifier, displayName, userEventAppenderBiz, encryptor, settings);
		this.clock = requireNonNullArgument(clock, "clock");
		this.integrationDao = requireNonNullArgument(integrationDao, "integrationDao");
		this.expressionService = requireNonNullArgument(expressionService, "expressionService");
		this.datumStreamDao = requireNonNullArgument(datumStreamDao, "datumStreamDao");
		this.datumStreamMappingDao = requireNonNullArgument(datumStreamMappingDao,
				"datumStreamMappingDao");
		this.datumStreamPropertyDao = requireNonNullArgument(datumStreamPropertyDao,
				"datumStreamPropertyDao");
	}

	@Override
	public LocalizedServiceInfo getLocalizedServiceInfo(@Nullable Locale locale) {
		return new BasicCloudDatumStreamLocalizedServiceInfo(
				super.getLocalizedServiceInfo(locale != null ? locale : Locale.getDefault()),
				getSettingSpecifiers(), requiresPolling(), dataValuesRequireDatumStream(),
				arbitraryDateRangesSupported(), supportedPlaceholders(),
				supportedDataValueWildcardIdentifierLevels(), dataValueIdentifierLevelsSourceIdRange());
	}

	/**
	 * API to perform an action on a full datum stream configuration model.
	 *
	 * @param <T>
	 *        the result type
	 */
	@FunctionalInterface
	public interface IntegrationAction<T extends @Nullable Object> {

		/**
		 * Handle a full datum stream integration configuration model.
		 *
		 * <p>
		 * All arguments will be non-null.
		 * </p>
		 *
		 * @param ms
		 *        the message source
		 * @param datumStream
		 *        the datum stream
		 * @param mapping
		 *        the mapping
		 * @param integration
		 *        the integration
		 * @param valueProps
		 *        the value properties
		 * @param exprProps
		 *        the expression properties
		 * @return the result
		 */
		T doWithDatumStreamIntegration(MessageSource ms, CloudDatumStreamConfiguration datumStream,
				CloudDatumStreamMappingConfiguration mapping, CloudIntegrationConfiguration integration,
				List<CloudDatumStreamPropertyConfiguration> valueProps,
				List<CloudDatumStreamPropertyConfiguration> exprProps);

	}

	/**
	 * Fetch the entities related to a datum stream and perform an action with
	 * them.
	 *
	 * <p>
	 * This is a convenient method to invoke in implementations of
	 * {@link CloudDatumStreamService#latestDatum(CloudDatumStreamConfiguration)}
	 * and similar methods.
	 * </p>
	 *
	 * @param <T>
	 *        the result type
	 * @param datumStream
	 *        the datum stream to fetch the related entities of
	 * @param handler
	 *        callback to handle the entities in some way
	 * @throws AuthorizationException
	 *         if the security token the datum stream was last saved with does
	 *         not allow the datum stream any more
	 * @since 1.6
	 */
	protected <T> T performAction(CloudDatumStreamConfiguration datumStream,
			IntegrationAction<T> handler) {
		assert datumStream != null && handler != null;
		final MessageSource ms = requireNonNullArgument(getMessageSource(), "messageSource");

		if ( !datumStream.isFullyConfigured() ) {
			String msg = "Datum stream is not fully configured.";
			Errors errors = new BindException(datumStream, "datumStream");
			errors.reject("error.datumStream.notFullyConfigured", null, msg);
			throw new ValidationException(msg, errors, ms);
		}

		requireTokenAccess(datumStream);

		final var mappingId = new UserLongCompositePK(datumStream.getUserId(), requireNonNullArgument(
				datumStream.getDatumStreamMappingId(), "datumStream.datumStreamMappingId"));
		final CloudDatumStreamMappingConfiguration mapping = requireNonNullObject(
				datumStreamMappingDao.get(mappingId), "datumStreamMapping");

		final var integrationId = new UserLongCompositePK(datumStream.getUserId(),
				requireNonNullArgument(mapping.getIntegrationId(), "datumStreamMapping.integrationId"));
		final CloudIntegrationConfiguration integration = requireNonNullObject(
				integrationDao.get(integrationId), "integration");

		final var allProperties = datumStreamPropertyDao.findAll(datumStream.getUserId(),
				mapping.getConfigId(), null);
		final var valueProps = new ArrayList<CloudDatumStreamPropertyConfiguration>(
				allProperties.size());
		final var exprProps = new ArrayList<CloudDatumStreamPropertyConfiguration>(allProperties.size());
		for ( CloudDatumStreamPropertyConfiguration conf : allProperties ) {
			if ( !(conf.isEnabled() && conf.isFullyConfigured()) ) {
				continue;
			}
			if ( conf.getValueType().isExpression() ) {
				exprProps.add(conf);
			} else {
				valueProps.add(conf);
			}
		}

		return handler.doWithDatumStreamIntegration(ms, datumStream, mapping, integration, valueProps,
				exprProps);
	}

	/**
	 * Require the security token a datum stream was last saved with to still
	 * allow the node and all the sources of the datum stream.
	 */
	private void requireTokenAccess(CloudDatumStreamConfiguration datumStream) {
		final SecurityPolicy policy = tokenPolicy(datumStream);
		if ( !CloudDatumStreamPolicyUtils.policyAllowsNode(policy, datumStream) ) {
			throw tokenAccessDenied(datumStream, "node %d".formatted(datumStream.nodeId()));
		} else if ( !CloudDatumStreamPolicyUtils.policyAllowsSources(policy,
				datumStreamSources(datumStream)) ) {
			throw tokenAccessDenied(datumStream, "sources of the datum stream");
		}
	}

	/**
	 * Get the current security policy of the token a datum stream was last
	 * saved with.
	 *
	 * @param datumStream
	 *        the datum stream
	 * @return the policy, or {@code null} if the datum stream was not saved
	 *         with a token or the token does not have any policy
	 * @throws AuthorizationException
	 *         if the token does not allow anything, because it does not exist
	 *         any more, or is disabled or expired
	 */
	private @Nullable SecurityPolicy tokenPolicy(CloudDatumStreamConfiguration datumStream) {
		final String tokenId = datumStream.getTokenId();
		if ( tokenId == null ) {
			return null;
		}
		final SecurityTokenDao dao = getSecurityTokenDao();
		final SecurityToken token = (dao != null ? dao.securityTokenForId(tokenId) : null);
		final SecurityPolicy policy = (token != null ? token.getPolicy() : null);
		if ( token == null || token.getTokenType() != SecurityTokenType.User
				|| !datumStream.getUserId().equals(token.getUserId())
				|| (policy != null && !policy.isValidAt(clock.instant())) ) {
			throw tokenAccessDenied(datumStream, "token not active");
		}
		return policy;
	}

	private AuthorizationException tokenAccessDenied(CloudDatumStreamConfiguration datumStream,
			@Nullable String reason) {
		final String msg = tokenDeniedMessage(datumStream, reason);
		log.warn("Access DENIED to datum stream {}: {}", datumStream.id().ident(), msg);
		return new AuthorizationException(Reason.ACCESS_DENIED, datumStream.getConfigId(),
				new SecurityException(msg));
	}

	private static String tokenDeniedMessage(CloudDatumStreamConfiguration datumStream,
			@Nullable String reason) {
		return "Not allowed by security token %s that the datum stream was last saved with: %s."
				.formatted(datumStream.getTokenId(), reason);
	}

	/**
	 * Require a query to have both a start and an end date.
	 *
	 * @param filter
	 *        the query filter
	 * @throws ValidationException
	 *         if a date is missing; has an error for each missing date
	 * @since 2.8
	 */
	protected final void requireDateRange(CloudDatumStreamQueryFilter filter) {
		if ( filter.hasDateRange() ) {
			return;
		}
		final Errors errors = new BindException(filter, "filter");
		if ( !filter.hasStartDate() ) {
			errors.rejectValue("startDate", "error.filter.startDateRequired",
					"The start date is required.");
		}
		if ( !filter.hasEndDate() ) {
			errors.rejectValue("endDate", "error.filter.endDateRequired", "The end date is required.");
		}
		throw new ValidationException("The start and end dates are required.", errors,
				getMessageSource());
	}

	/**
	 * Get a cache key for information about a site of a cloud service.
	 *
	 * <p>
	 * The information depends on the server and the credentials of the
	 * integration it is looked up with, so a site ID alone is not enough:
	 * another account could use the same one with a server of its own, or
	 * without having access to the site.
	 * </p>
	 *
	 * @param integration
	 *        the integration the information is looked up with
	 * @param siteId
	 *        the site ID, or the equivalent of the cloud service
	 * @return the cache key
	 * @since 2.8
	 */
	protected static UserLongStringCompositePK siteCacheKey(CloudIntegrationConfiguration integration,
			Object siteId) {
		return new UserLongStringCompositePK(integration.getUserId(), integration.getConfigId(),
				siteId.toString());
	}

	/**
	 * Resolve the sources of a datum stream that produces datum for any number
	 * of devices.
	 *
	 * <p>
	 * When the {@link CloudDatumStreamService#SOURCE_ID_MAP_SETTING} setting is
	 * available then only the source IDs in that mapping are produced, and the
	 * source ID of the datum stream is not used. Otherwise a source ID is
	 * generated for each device, starting with the source ID of the datum
	 * stream.
	 * </p>
	 *
	 * @param datumStream
	 *        the datum stream to resolve the sources for
	 * @param upperCaseSupported
	 *        {@code true} if the service turns generated source IDs into upper
	 *        case when the
	 *        {@link CloudDatumStreamService#UPPER_CASE_SOURCE_ID_SETTING}
	 *        setting is enabled, including the source ID of the datum stream
	 * @return the sources, never {@code null}
	 * @since 2.8
	 */
	protected static CloudDatumStreamSources deviceDatumStreamSources(
			CloudDatumStreamConfiguration datumStream, boolean upperCaseSupported) {
		final Set<String> sourceIds = CloudDatumStreamService.virtualSourceIds(datumStream);
		final Map<String, String> sourceIdMap = datumStream
				.servicePropertyStringMap(SOURCE_ID_MAP_SETTING);
		if ( sourceIdMap != null ) {
			sourceIdMap.values().stream().filter(Objects::nonNull).forEach(sourceIds::add);
			return new CloudDatumStreamSources(sourceIds, Set.of());
		}
		String prefix = datumStream.getSourceId();
		if ( prefix == null || prefix.isEmpty() ) {
			return new CloudDatumStreamSources(sourceIds, Set.of());
		}
		if ( upperCaseSupported ) {
			final Boolean upperCase = datumStream.serviceProperty(UPPER_CASE_SOURCE_ID_SETTING,
					Boolean.class);
			if ( upperCase != null && upperCase ) {
				prefix = prefix.toUpperCase(Locale.ENGLISH);
			}
		}
		return new CloudDatumStreamSources(sourceIds, Set.of(prefix));
	}

	/**
	 * Get the polling requirement.
	 *
	 * @return {@literal true} if polling for data is required
	 * @since 1.3
	 */
	protected boolean requiresPolling() {
		return true;
	}

	/**
	 * Get the data values datum stream requirement.
	 *
	 * @return {@literal true} if a datum stream is required to work with data
	 *         values
	 * @since 1.5
	 */
	protected boolean dataValuesRequireDatumStream() {
		return false;
	}

	/**
	 * Tell if the service supports returning datum for arbitrary date ranges.
	 *
	 * @return {@code true} if this service supports querying datum with
	 *         arbitrary date ranges, {@code false} if date ranges are not
	 *         supported or limited in some way
	 * @since 1.7
	 */
	protected boolean arbitraryDateRangesSupported() {
		return true;
	}

	/**
	 * Get the supported placeholder keys.
	 *
	 * @return the supported placeholder key, or {@code null}
	 * @since 1.3
	 */
	protected @Nullable Iterable<String> supportedPlaceholders() {
		return null;
	}

	/**
	 * Get the supported data value wildcard levels.
	 *
	 * @return the supported data value wildcard levels, or {@code null}
	 * @since 1.3
	 */
	protected @Nullable Iterable<Integer> supportedDataValueWildcardIdentifierLevels() {
		return null;
	}

	/**
	 * Get the supported data value identifier levels source ID range.
	 *
	 * @return the supported data value identifier levels source ID range, or
	 *         {@code null}
	 * @since 1.4
	 */
	protected @Nullable IntRange dataValueIdentifierLevelsSourceIdRange() {
		return null;
	}

	/**
	 * Evaluate a set of property expressions on a set of datum.
	 *
	 * @param configurations
	 *        the property configurations
	 * @param datum
	 *        the datum to evaluate expressions on
	 * @param mappingId
	 *        the {@link CloudDatumStreamMappingConfiguration} ID to provide as
	 *        a {@code datumStreamMappingId} parameter
	 * @param integrationId
	 *        the {@link CloudIntegrationConfiguration} ID to provide as a
	 *        {@code integrationId} parameter
	 * @return the resulting datum
	 * @since 1.6
	 */
	public Collection<GeneralDatum> evaluateExpressions(CloudDatumStreamConfiguration datumStream,
			SequencedCollection<CloudDatumStreamPropertyConfiguration> configurations,
			Collection<GeneralDatum> datum, Long mappingId, Long integrationId) {
		return evaluateExpressions(datumStream, configurations, datum, mappingId, integrationId, null);
	}

	/**
	 * Evaluate a set of property expressions on a set of datum.
	 *
	 * <p>
	 * If the datum stream was last saved with a security token, the expressions
	 * can only access what the current security policy of that token allows.
	 * The same mapping can be used by different datum streams, so the limits
	 * depend on the datum stream, not on the mapping.
	 * </p>
	 *
	 * @param datumStream
	 *        the datum stream to evaluate the expressions for
	 * @param configurations
	 *        the property configurations
	 * @param datum
	 *        the datum to evaluate expressions on
	 * @param mappingId
	 *        the {@link CloudDatumStreamMappingConfiguration} ID to provide as
	 *        a {@code datumStreamMappingId} parameter
	 * @param integrationId
	 *        the {@link CloudIntegrationConfiguration} ID to provide as a
	 *        {@code integrationId} parameter
	 * @param parameters
	 *        optional parameters to pass to the expressions
	 * @return the resulting datum
	 */
	public Collection<GeneralDatum> evaluateExpressions(CloudDatumStreamConfiguration datumStream,
			SequencedCollection<CloudDatumStreamPropertyConfiguration> configurations,
			Collection<GeneralDatum> datum, Long mappingId, Long integrationId,
			@Nullable Map<String, ?> parameters) {
		assert mappingId != null && integrationId != null;
		if ( configurations == null || configurations.isEmpty() || datum == null || datum.isEmpty() ) {
			return datum;
		}

		final Map<String, Object> params = new LinkedHashMap<>(8);
		if ( parameters != null ) {
			params.putAll(parameters);
		}
		params.put(DATUM_STREAM_MAPPING_ID_PARAM, mappingId);
		params.put(INTEGRATION_ID_PARAM, integrationId);

		final var placeholders = datumStream.servicePropertyStringMap(PLACEHOLDERS_SERVICE_PROPERTY);

		// include complete set of source IDs
		final Set<String> allSourceIds = new HashSet<>(8);
		params.put(ALL_SOURCE_IDS_PARAM, allSourceIds);

		// include sourceIdMap source IDs as parameter, if available
		final Set<String> mappedSourceIds = datumStreamSourceIds(datumStream);
		if ( mappedSourceIds != null ) {
			Set<String> sources = new HashSet<>(mappedSourceIds.size());
			for ( String s : mappedSourceIds ) {
				String sourceId = expandTemplateString(s, placeholders);
				sources.add(sourceId);
				allSourceIds.add(sourceId);
			}
			params.put(MAPPED_SOURCE_IDS_PARAM, sources);
		}

		final List<String> virtualSourceIds = datumStream
				.servicePropertyStringList(VIRTUAL_SOURCE_IDS_SETTING);
		final SortedMap<Instant, List<GeneralDatum>> virtualDatum = (virtualSourceIds != null
				&& !virtualSourceIds.isEmpty() ? new TreeMap<>() : null);

		// include virtual source ID list as parameter, if available
		if ( virtualSourceIds != null ) {
			Set<String> virtual = new HashSet<>(virtualSourceIds.size());
			for ( String s : virtualSourceIds ) {
				String sourceId = expandTemplateString(s, placeholders);
				virtual.add(sourceId);
				allSourceIds.add(sourceId);
			}
			params.put(VIRTUAL_SOURCE_IDS_SETTING, virtual);
		}

		if ( mappedSourceIds == null && datumStream.getSourceId() != null ) {
			allSourceIds.add(expandTemplateString(datumStream.getSourceId(), placeholders));
		}

		// include operational date ranges, if available
		final Map<String, Interval> rangeMapping = datumStream
				.servicePropertyIntervalMap(OPERATIONAL_DATE_RANGES_SETTING);
		if ( rangeMapping != null ) {
			params.put(OPERATIONAL_DATE_RANGES_SETTING, rangeMapping);
		}

		final Collection<GeneralDatum> expressionDatum;
		if ( virtualDatum != null && virtualSourceIds != null ) {
			// combine real datum and virtual datum so expressions have access to both
			for ( CloudDatumStreamPropertyConfiguration config : configurations ) {
				if ( !config.getValueType().isExpression() ) {
					continue;
				}
				for ( MutableDatum d : datum ) {
					virtualDatum.computeIfAbsent(d.getTimestamp(), _ -> {
						var l = new ArrayList<GeneralDatum>(virtualSourceIds.size());
						for ( String virtualSourceId : virtualSourceIds ) {
							String sourceId = expandTemplateString(virtualSourceId, placeholders);
							l.add(new GeneralDatum(DatumId.datumId(datumStream.getKind(),
									datumStream.getObjectId(), sourceId, d.getTimestamp()),
									new DatumSamples()));
						}
						return l;
					});
				}
			}

			List<GeneralDatum> allDatum = new ArrayList<>(datum);
			for ( List<GeneralDatum> virtDatum : virtualDatum.values() ) {
				allDatum.addAll(virtDatum);
			}
			expressionDatum = allDatum;
		} else {
			expressionDatum = datum;
		}

		// assume all configurations owned by the same user; extract the user ID from the first one
		final Long userId = configurations.getFirst().getUserId();

		final SecurityPolicy policy = tokenPolicy(datumStream);

		final var allDatumStreamsAccessor = (datumDao != null && datumStreamMetadataDao != null
				? new QueryingDatumStreamsAccessor(expressionService.sourceIdPathMatcher(),
						expressionDatum, userId, clock, datumDao, datumStreamMetadataDao, queryAuditor)
				: new BasicDatumStreamsAccessor(expressionService.sourceIdPathMatcher(),
						expressionDatum));
		final DatumStreamsAccessor datumStreamsAccessor = (policy != null
				? new SecurityPolicyDatumStreamsAccessor(allDatumStreamsAccessor, policy)
				: allDatumStreamsAccessor);

		// assuming all property configurations from same mapping
		final var expressionVars = Map.of("userId", (Object) datumStream.getUserId(),
				"datumStreamMappingId", mappingId);

		for ( CloudDatumStreamPropertyConfiguration config : configurations ) {
			if ( !config.getValueType().isExpression() ) {
				continue;
			}
			final Expression expression = expression(datumStream, config);
			for ( MutableDatum d : expressionDatum ) {
				evaluateExpression(datumStream, policy, integrationId, params, userId,
						datumStreamsAccessor, config, expressionVars, expression, d);
			}
		}

		return expressionDatum;
	}

	private Expression expression(CloudDatumStreamConfiguration datumStream,
			CloudDatumStreamPropertyConfiguration config) {
		final Expression expression;
		try {
			expression = expressionService.expression(config);
		} catch ( ExpressionException e ) {
			Throwable t = e;
			while ( t.getCause() != null ) {
				t = t.getCause();
			}
			String exMsg = (t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName());
			userEventAppenderBiz.addEvent(config.getUserId(), eventForUserRelatedKey(config.getId(),
					DATUM_STREAM_EXPRESSION_ERROR_TAGS,
					"Error evaluating datum stream property expression.",
					Map.of(MESSAGE_DATA_KEY, exMsg, SOURCE_DATA_KEY, config.getValueReference())));
			throw new IllegalArgumentException(
					"Error evaluating datum stream %s property configuration %s: %s"
							.formatted(datumStream.id().ident(), config.id().ident(), exMsg),
					e);
		}
		return expression;
	}

	private void evaluateExpression(final CloudDatumStreamConfiguration datumStream,
			final @Nullable SecurityPolicy policy, Long integrationId, final Map<String, ?> params,
			final Long userId, final DatumStreamsAccessor datumStreamsAccessor,
			CloudDatumStreamPropertyConfiguration config, final Map<String, Object> vars,
			final Expression expression, MutableDatum d) {
		DatumMetadataOperations metaOps = null;
		if ( datumStreamMetadataDao != null && d.getKind() != null && d.getObjectId() != null ) {
			metaOps = new LazyDatumMetadataOperations(
					new ObjectDatumStreamMetadataId(d.getKind(), d.getObjectId(),
							d.getSourceId() != null ? d.getSourceId() : ""),
					datumStreamMetadataDao, datumStreamMetadataCache);
		}
		Object val = null;
		try {
			DatumSamplesExpressionRoot root = expressionService.createDatumExpressionRoot(userId,
					integrationId, d, params, metaOps, datumStreamsAccessor,
					this instanceof HttpOperations httpOps ? httpOps : null, policy);
			val = expressionService.evaluateDatumPropertyExpression(expression, root, vars,
					Object.class);
		} catch ( Exception e ) {
			Throwable t = e;
			while ( t.getCause() != null ) {
				t = t.getCause();
			}
			String exMsg = (t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName());
			if ( t instanceof AuthorizationException ) {
				exMsg = tokenDeniedMessage(datumStream, exMsg);
			}
			userEventAppenderBiz.addEvent(config.getUserId(), eventForUserRelatedKey(config.getId(),
					DATUM_STREAM_EXPRESSION_ERROR_TAGS,
					"Error evaluating datum stream property expression.",
					Map.of(MESSAGE_DATA_KEY, exMsg, SOURCE_DATA_KEY, config.getValueReference())));
		}
		if ( val instanceof Map<?, ?> m ) {
			for ( Entry<?, ?> e : m.entrySet() ) {
				populatePropertyValue(config, d, e.getKey().toString(), e.getValue());
			}
		} else if ( val != null ) {
			populatePropertyValue(config, d, config.getPropertyName(), val);
		}
	}

	private static void populatePropertyValue(CloudDatumStreamPropertyConfiguration config,
			MutableDatum d, String propName, Object val) {
		Object propVal = switch (config.getPropertyType()) {
			case Accumulating, Instantaneous -> {
				// convert to number
				if ( val instanceof Number ) {
					yield val;
				} else {
					try {
						yield narrow(parseNumber(val.toString(), BigDecimal.class), 2);
					} catch ( IllegalArgumentException e ) {
						yield null;
					}
				}
			}
			case Status, Tag, Metadata -> val.toString();
		};
		propVal = config.applyValueTransforms(propVal);
		d.asMutableSampleOperations().putSampleValue(config.getPropertyType(), propName, propVal);
	}

	/**
	 * Populate a non-empty JSON field value onto a map as a string.
	 *
	 * @param node
	 *        the JSON node to read the field from
	 * @param fieldName
	 *        the name of the JSON field to read
	 * @param key
	 *        the map key to populate if the field is a non-empty string
	 * @param map
	 *        the map to populate with the non-empty string
	 */
	public static void populateNonEmptyValue(JsonNode node, String fieldName, String key,
			Map<String, Object> map) {
		String s = JsonUtils.parseNonEmptyStringAttribute(node, fieldName);
		if ( s != null ) {
			map.put(key, s.trim());
		}
	}

	/**
	 * Populate a non-empty JSON field value onto a map as a boolean.
	 *
	 * @param node
	 *        the JSON node to read the field from
	 * @param fieldName
	 *        the name of the JSON field to read
	 * @param key
	 *        the map key to populate if the field is present
	 * @param map
	 *        the map to populate with the boolean value
	 * @since 1.14
	 */
	public static void populateBooleanValue(JsonNode node, String fieldName, String key,
			Map<String, Object> map) {
		JsonNode field = node.path(fieldName);
		if ( field.isMissingNode() ) {
			return;
		}
		map.put(key, field.asBoolean());
	}

	/**
	 * Populate a non-empty JSON field value onto a map as an {@code Instant}.
	 *
	 * <p>
	 * If the JSON field value is a number, it will be treated as a millisecond
	 * Unix epoch value and {@code parser} will not be invoked.
	 * </p>
	 *
	 * @param node
	 *        the JSON node to read the field from
	 * @param fieldName
	 *        the name of the JSON field to read
	 * @param key
	 *        the map key to populate if the field is present
	 * @param map
	 *        the map to populate with the {@link Instant} value
	 * @param parser
	 *        the function to use for parsing the timestamp value into an
	 *        {@link Instant}; if the function returns {@code null} then no
	 *        value will be added to {@code map}
	 * @since 1.14
	 */
	public static void populateTimestampValue(JsonNode node, String fieldName, String key,
			Map<String, Object> map, Function<String, @Nullable Instant> parser) {
		JsonNode field = node.path(fieldName);
		if ( field.isMissingNode() ) {
			return;
		}
		if ( field.isNumber() ) {
			// treat as epoch
			map.put(key, Instant.ofEpochMilli(field.asLong()));
		}
		try {
			var ts = parser.apply(field.asString());
			if ( ts != null ) {
				map.put(key, ts);
			}
		} catch ( DateTimeParseException e ) {
			// ignore
		}
	}

	/**
	 * Populate a non-empty JSON field value onto a map as an ISO 8601 timestamp
	 * formatted {@code Instant}.
	 *
	 * @param node
	 *        the JSON node to read the field from
	 * @param fieldName
	 *        the name of the JSON field to read
	 * @param key
	 *        the map key to populate if the field is present
	 * @param map
	 *        the map to populate with the {@link Instant} value
	 * @since 1.14
	 */
	public static void populateIsoTimestampValue(JsonNode node, String fieldName, String key,
			Map<String, Object> map) {
		populateTimestampValue(node, fieldName, key, map, Instant::parse);
	}

	/**
	 * Populate a number JSON field value onto a map.
	 *
	 * @param node
	 *        the JSON node to read the field from
	 * @param fieldName
	 *        the name of the JSON field to read
	 * @param key
	 *        the map key to populate if the field is a number
	 * @param map
	 *        the map to populate with the number
	 * @since 1.5
	 */
	public static void populateNumberValue(JsonNode node, String fieldName, String key,
			Map<String, Object> map) {
		JsonNode field = node.path(fieldName);
		Number n = null;
		if ( field.isNumber() ) {
			n = field.numberValue();
		} else if ( field.isString() ) {
			n = StringUtils.numberValue(field.asString());
		}
		if ( n != null ) {
			map.put(key, NumberUtils.narrow(n, 2));
		}
	}

	/**
	 * Populate a number JSON field value onto a map, adjusting the scale and
	 * narrowing the output.
	 *
	 * @param node
	 *        the JSON node to read the field from
	 * @param fieldName
	 *        the name of the JSON field to read
	 * @param key
	 *        the map key to populate if the field is a number
	 * @param map
	 *        the map to populate with the number
	 * @param shift
	 *        a number of decimal points to shift the number to the right (to
	 *        adjust the scaling); negative values will shift to the left
	 * @param narrow
	 *        a maximum power-of-two size to try to narrow the value to
	 * @see NumberUtils#narrow(BigDecimal, int)
	 * @since 2.6
	 */
	public static void populateNumberValue(JsonNode node, String fieldName, String key,
			Map<String, Object> map, int shift, int narrow) {
		JsonNode field = node.path(fieldName);
		BigDecimal n = null;
		if ( field.isNumber() ) {
			n = field.asDecimal(null);
		} else if ( field.isString() ) {
			n = NumberUtils.bigDecimalForNumber(StringUtils.numberValue(field.asString()));
		}
		if ( n != null ) {
			if ( shift != 0 ) {
				n = n.movePointRight(shift);
			}
			map.put(key, NumberUtils.narrow(n, 2));
		}
	}

	/**
	 * Parse a JSON datum property value.
	 *
	 * @param val
	 *        the JSON value to parse as a datum property value.
	 * @param propType
	 *        the desired datum property type
	 * @return the value, or {@code null}
	 */
	public static @Nullable Object parseJsonDatumPropertyValue(JsonNode val, DatumSamplesType propType) {
		if ( val.isMissingNode() || val.isNull() ) {
			return null;
		}
		return switch (propType) {
			case Accumulating, Instantaneous -> {
				// convert to number
				if ( val.isBigDecimal() ) {
					yield val.decimalValue();
				} else if ( val.isFloat() ) {
					yield val.floatValue();
				} else if ( val.isDouble() ) {
					yield val.doubleValue();
				} else if ( val.isBigInteger() ) {
					yield val.bigIntegerValue();
				} else if ( val.isLong() ) {
					yield val.longValue();
				} else if ( val.isFloat() ) {
					yield val.floatValue();
				} else {
					try {

						yield narrow(parseNumber(val.asString(), BigDecimal.class), 2);
					} catch (

					IllegalArgumentException e ) {
						yield null;
					}
				}
			}
			case Status, Tag, Metadata -> nonEmptyString(val.asString());
		};
	}

	/**
	 * Populate a samples property value.
	 *
	 * @param json
	 *        the JSON object
	 * @param key
	 *        the JSON field name
	 * @param propType
	 *        the datum property type
	 * @param propName
	 *        the datum property name
	 * @param samples
	 *        the samples to populate
	 * @param xforms
	 *        optional transformations to apply
	 */
	@SuppressWarnings("unchecked")
	public static void populateJsonDatumPropertyValue(@Nullable JsonNode json, String key,
			DatumSamplesType propType, String propName, DatumSamples samples, Function<?, ?>... xforms) {
		if ( json == null ) {
			return;
		}
		Object val = parseJsonDatumPropertyValue(json.path(key), propType);
		if ( val == null ) {
			return;
		}
		if ( xforms != null ) {
			for ( @SuppressWarnings("rawtypes")
			Function xform : xforms ) {
				val = xform.apply(val);
				if ( val == null ) {
					return;
				}
			}
		}
		samples.putSampleValue(propType, propName, val);
	}

	/**
	 * Resolve a list of placeholder sets for a collection of source value
	 * references.
	 *
	 * <p>
	 * This method works with the {@link #supportedPlaceholders()} list of
	 * placeholder keys, and decodes value references as used in the
	 * {@code sourceIdMap} service property into a set of placeholder maps. For
	 * example, imagine {@link #supportedPlaceholders()} returned:
	 * </p>
	 *
	 * <pre>{@code ["siteId", "componentId"]}</pre>
	 *
	 * <p>
	 * and that a configuration entity had a {@code sourceIdMap} service
	 * property like this:
	 * </p>
	 *
	 * <pre>{@code {
	 *   "sourceIdMap": {
	 *     "/123/abc" : "/GEN/1",
	 *     "/123/def" : "/INV/1"
	 *   }
	 * }}</pre>
	 *
	 * <p>
	 * Here the {@code sourceIdMap} keys are partial value references in the
	 * form
	 * </p>
	 *
	 * <pre>{@code /{siteId}/{componentId}}</pre>
	 *
	 * <p>
	 * Assuming the {@code placeholders} argument is {@code null} or empty, and
	 * the keys of {@code sourceIdMap} are passed on the {@code sourceValueRefs}
	 * argument, it would return a list of maps like this:
	 * </p>
	 *
	 * <pre>{@code [
	 *   {"siteId": "123", "componentId": "abc"},
	 *   {"siteId": "123", "componentId": "def"}
	 * ]}</pre>
	 *
	 * @param placeholders
	 *        an optional map of static placeholder values
	 * @param sourceValueRefs
	 *        an optional collection of partial value references, which are like
	 *        URL paths starting with {@code /}, of placeholder values, whose
	 *        segment offsets equate to the placeholder keys returned by
	 *        {@link #supportedPlaceholders()}
	 * @return a list of placeholder sets, never {@code null} but possibly
	 *         holding a single empty map if no placeholders are provided
	 * @since 1.9
	 */
	protected List<Map<String, ?>> resolvePlaceholderSets(@Nullable Map<String, ?> placeholders,
			@Nullable Collection<String> sourceValueRefs) {
		final Iterable<String> supportedPlaceholdersIterable = supportedPlaceholders();
		final List<String> supportedPlaceholders = (supportedPlaceholdersIterable instanceof List<String> l
				? l
				: supportedPlaceholdersIterable != null
						? stream(supportedPlaceholdersIterable.spliterator(), false).toList()
						: null);
		List<Map<String, ?>> placeholderSets;
		if ( sourceValueRefs != null && !sourceValueRefs.isEmpty() && supportedPlaceholders != null
				&& !supportedPlaceholders.isEmpty() ) {
			// sourceIdMap provided: generate set of placeholders
			placeholderSets = new ArrayList<>(sourceValueRefs.size());
			for ( String sourceValueRef : sourceValueRefs ) {
				Map<String, Object> ph = new LinkedHashMap<>(4);
				if ( placeholders != null ) {
					ph.putAll(placeholders);
				}
				if ( sourceValueRef.startsWith("/") ) {
					String[] components = delimitedListToStringArray(sourceValueRef.substring(1), "/");
					for ( int i = 0, len = supportedPlaceholders.size(); i < len
							&& i < components.length; i++ ) {
						if ( components[i] != null && !components[i].isEmpty() ) {
							ph.put(supportedPlaceholders.get(i), components[i]);
						}
					}
				}
				placeholderSets.add(ph);
			}
		} else if ( placeholders != null && !placeholders.isEmpty() ) {
			// no sourceIdMap: provide a single static set of given placeholders
			placeholderSets = List.of(placeholders);
		} else {
			// no placeholders: provide a single static (empty) set
			placeholderSets = List.of(Map.of());
		}
		return placeholderSets;
	}

	/**
	 * Execute a task with retry.
	 *
	 * <p>
	 * If no {@link RetryOperations} is configured via
	 * {@link #setRetryOps(RetryOperations)} then this method will simply
	 * execute the task directly, without any retry semantics.
	 * </p>
	 *
	 * @param <R>
	 *        the task result type
	 * @param task
	 *        the task to execute
	 * @return the task result
	 * @throws RemoteServiceException
	 *         if an exception is thrown, after exhausting all retries
	 * @since 2.2
	 */
	protected <R extends @Nullable Object> R doRemoteServiceCallWithRetry(String name,
			Supplier<R> task) {
		return doRemoteServiceCallWithRetry(new Retryable<R>() {

			@Override
			public String getName() {
				return name;
			}

			@Override
			public R execute() throws Throwable {
				return task.get();
			}

		});
	}

	/**
	 * Execute a task with retry.
	 *
	 * <p>
	 * If no {@link RetryOperations} is configured via
	 * {@link #setRetryOps(RetryOperations)} then this method will simply
	 * execute the task directly, without any retry semantics.
	 * </p>
	 *
	 * @param <R>
	 *        the task result type
	 * @param retryable
	 *        the task to execute
	 * @return the task result
	 * @throws RemoteServiceException
	 *         if an exception is thrown, after exhausting all retries
	 * @since 2.2
	 */
	protected <R extends @Nullable Object> R doRemoteServiceCallWithRetry(Retryable<R> retryable) {
		final RetryOperations ops = getRetryOps();
		try {
			if ( ops == null ) {
				// do it
				return retryable.execute();
			} else {
				return ops.execute(retryable);
			}
		} catch ( RetryException e ) {
			Throwable t = e.getLastException();
			String msg = "Giving up [%s] after %d tries; last exception: %s"
					.formatted(retryable.getName(), e.getRetryCount() + 1, t.getMessage());
			throw new RemoteServiceException(msg, t);
		} catch ( RemoteServiceException e ) {
			throw e;
		} catch ( Throwable e ) {
			throw new RemoteServiceException(
					"Failed to execute [%s]: %s".formatted(retryable.getName(), e.getMessage()), e);
		}
	}

	/**
	 * Query for datum just before a given timestamp.
	 *
	 * @param datumStream
	 *        the datum stream configuration
	 * @param sourceId
	 *        the source ID
	 * @param ts
	 *        the timestamp to find a previous datum from
	 * @return the datum, if available
	 * @since 2.3
	 */
	protected @Nullable Datum lookupPreviousDatum(CloudDatumStreamConfiguration datumStream,
			String sourceId, Instant ts) {
		final DatumEntityDao datumDao = getDatumDao();
		if ( datumDao != null ) {
			var prevFilter = new BasicDatumCriteria();
			prevFilter.setObjectKind(datumStream.getKind());
			if ( datumStream.getKind() == ObjectDatumKind.Location ) {
				prevFilter.setLocationId(datumStream.getObjectId());
			} else {
				prevFilter.setNodeId(datumStream.getObjectId());
			}
			prevFilter.setSourceId(sourceId);
			prevFilter.setEndDate(ts);
			prevFilter.setMostRecent(true);
			var prevResults = datumDao.findFiltered(prevFilter);
			if ( prevResults.getReturnedResultCount() > 0 ) {
				return prevResults.iterator().next();
			}
		}
		return null;
	}

	/**
	 * Resolve the energy validation threshold for a datum stream.
	 *
	 * @param datumStream
	 *        the datum stream to resolve the
	 *        {@link #ENERGY_VALIDATION_THRESHOLD_SETTING} for
	 * @return the setting value, falling back to
	 *         {@link #getEnergyValidationThreshold()} if the setting is not
	 *         available on the datum stream
	 * @since 2.3
	 */
	protected double resolveEnergyValidationThreshold(CloudDatumStreamConfiguration datumStream) {
		final Double result = CollectionUtils.getMapDouble(ENERGY_VALIDATION_THRESHOLD_SETTING,
				datumStream.getServiceProperties());
		if ( result != null ) {
			return result;
		}
		return getEnergyValidationThreshold();
	}

	/**
	 * Resolve the time gap validation threshold for a datum stream.
	 *
	 * @param datumStream
	 *        the datum stream to resolve the
	 *        {@link #TIME_GAP_VALIDATION_THRESHOLD_SETTING} for
	 * @return the setting value, falling back to
	 *         {@link #getTimeGapValidationThreshold()} if the setting is not
	 *         available on the datum stream
	 * @since 2.3
	 */
	protected Duration resolveTimeGapValidationThreshold(CloudDatumStreamConfiguration datumStream) {
		return nonnull(datumStream.servicePropertyDuration(TIME_GAP_VALIDATION_THRESHOLD_SETTING,
				getTimeGapValidationThreshold()), "Time gap validation threshold");
	}

	/**
	 * Get the "multiple datum stream" maximum lag setting for a datum stream.
	 *
	 * @param datumStream
	 *        the datum stream to get the maximum lag value for
	 * @return the duration, never {@code null}
	 * @since 1.19
	 */
	public static Duration multiStreamMaximumLag(CloudDatumStreamConfiguration datumStream) {
		return nonnull(datumStream.servicePropertyDuration(MULTI_STREAM_MAXIMUM_LAG_SETTING,
				DEFAULT_MULTI_STREAM_MAXIMUM_LAG), "Multi-stream maximum lag");
	}

	/**
	 * Resolve a "next" query filter using the multi-stream maximum lag
	 * settings.
	 *
	 * @param ds
	 *        the datum stream
	 * @param streamBuffer
	 *        the stream buffer containing the current data
	 * @param nextQueryFilter
	 *        the current "next" query filter, if any
	 * @param tickAmount
	 *        the data time tick duration
	 * @param zone
	 *        the system time zone
	 * @param requestedEndDate
	 *        the original filter end date given
	 * @param resolvedEndDate
	 *        the actually used end date resolved from {@code requestedEndDate}
	 * @return the "next" query filter to use
	 * @see BaseCloudDatumStreamService#multiStreamMaximumLag(CloudDatumStreamConfiguration)
	 * @since 2.4
	 */
	public @Nullable BasicQueryFilter resolveNextQueryFilterForMultiStreamLag(
			final CloudDatumStreamConfiguration ds, final OrderedDatumSamplesBuffer streamBuffer,
			final @Nullable BasicQueryFilter nextQueryFilter, @Nullable TemporalAmount tickAmount,
			final ZoneId zone, Instant requestedEndDate, Instant resolvedEndDate) {
		BasicQueryFilter result = nextQueryFilter;

		// latest datum might not have been reported yet; check latest datum date (per stream), and if
		// less than expected date make that the next query start date
		final Map<DatumStreamIdentity, Instant> greatestTimestampPerStream = streamBuffer
				.greatestTimestampPerStream();

		final int streamCount = greatestTimestampPerStream.size();

		// use the multi-stream max lag constraint
		final Duration multiStreamMaximumLag = multiStreamMaximumLag(ds);

		if ( multiStreamMaximumLag.compareTo(Duration.ZERO) > 0 && streamCount > 0 ) {
			Instant leastGreatestTimestampAcrossStreams = leastTimestamp(
					greatestTimestampPerStream.values());
			Instant greatestTimestampAcrossStreams = greatestTimestamp(
					greatestTimestampPerStream.values());

			if ( leastGreatestTimestampAcrossStreams != null && greatestTimestampAcrossStreams != null
					&& (streamCount == 1 || leastGreatestTimestampAcrossStreams
							.isBefore(greatestTimestampAcrossStreams))
					&& Duration.between(leastGreatestTimestampAcrossStreams, clock.instant())
							.compareTo(multiStreamMaximumLag) < 0 ) {
				if ( result == null ) {
					result = new BasicQueryFilter();
				}
				result.setStartDate(
						nextTickStart(tickAmount, leastGreatestTimestampAcrossStreams, zone));
			}
		}
		return result;
	}

	/**
	 * Convert an operational range mapping into a double-nested identifier
	 * mapping.
	 *
	 * @param ds
	 *        the configuration to extract the operational range mapping from
	 * @param regex
	 *        a regular expression to both validate and extract the two
	 *        identifiers for the returned double hierarchy; the expression must
	 *        provide at least 2 groups, which will be used to extract the two
	 *        level keys
	 * @return the mapping, or {@code null} if not available
	 * @since 2.6
	 */
	public static @Nullable Map<String, Map<String, Interval>> resolve2LevelOperationalRanges(
			final CloudDatumStreamConfiguration ds, final Pattern regex) {
		final Map<String, Interval> rangeMapping = ds
				.servicePropertyIntervalMap(OPERATIONAL_DATE_RANGES_SETTING);
		if ( rangeMapping == null ) {
			return null;
		}
		final int sizeHint = rangeMapping.size();
		final Map<String, Map<String, Interval>> result = new LinkedHashMap<>(sizeHint);
		for ( Entry<String, Interval> e : rangeMapping.entrySet() ) {
			Matcher m = regex.matcher(e.getKey());
			if ( m.find() && m.groupCount() >= 2 ) {
				result.computeIfAbsent(m.group(1), _ -> new LinkedHashMap<>(sizeHint)).put(m.group(2),
						e.getValue());
			}
		}
		return (!result.isEmpty() ? result : null);
	}

	/**
	 * Convert an operational range mapping into a triple-nested identifier
	 * mapping.
	 *
	 * @param ds
	 *        the configuration to extract the operational range mapping from
	 * @param regex
	 *        a regular expression to both validate and extract the three
	 *        identifiers for the returned triple hierarchy; the expression must
	 *        provide at least 3 groups, which will be used to extract the three
	 *        level keys
	 * @return the mapping, or {@code null} if not available
	 * @since 2.6
	 */
	public static @Nullable Map<String, Map<String, Map<String, Interval>>> resolve3LevelOperationalRanges(
			final CloudDatumStreamConfiguration ds, final Pattern regex) {
		final Map<String, Interval> rangeMapping = ds
				.servicePropertyIntervalMap(OPERATIONAL_DATE_RANGES_SETTING);
		if ( rangeMapping == null ) {
			return null;
		}
		final int sizeHint = rangeMapping.size();
		final Map<String, Map<String, Map<String, Interval>>> result = new LinkedHashMap<>(sizeHint);
		for ( Entry<String, Interval> e : rangeMapping.entrySet() ) {
			Matcher m = regex.matcher(e.getKey());
			if ( m.find() && m.groupCount() >= 3 ) {
				result.computeIfAbsent(m.group(1), _ -> new LinkedHashMap<>(sizeHint))
						.computeIfAbsent(m.group(2), _ -> new LinkedHashMap<>(sizeHint))
						.put(m.group(3), e.getValue());
			}
		}
		return (!result.isEmpty() ? result : null);
	}

	/**
	 * Resolve a time zone from a datum stream configuration, with an optional
	 * parameter override.
	 *
	 * @param ds
	 *        the configuration to extract the time zone service property value
	 *        from
	 * @param key
	 *        the service property key, or parameter key, with the time zone ID
	 *        to parse
	 * @param parameters
	 *        an optional parameters map to override the datum stream service
	 *        properties
	 * @return the time zone, falling back to {@code UTC} if one is not
	 *         otherwise available
	 * @since 2.7
	 */
	public static ZoneId resolveTimeZone(@Nullable CloudDatumStreamConfiguration ds, final String key,
			@Nullable Map<String, ?> parameters) {
		ZoneId result = null;
		try {
			String settingVal = null;
			if ( parameters != null && parameters.get(key) instanceof String s ) {
				settingVal = s;
			} else if ( ds != null ) {
				settingVal = ds.serviceProperty(key, String.class);
			}
			if ( settingVal != null && !settingVal.isEmpty() ) {
				result = ZoneId.of(settingVal);
			}
		} catch ( Exception e ) {
			// ignore
		}
		return (result != null ? result : ZoneOffset.UTC);
	}

	/**
	 * Get the datum DAO.
	 *
	 * @return the datum DAO
	 * @since 1.11
	 */
	public final @Nullable DatumEntityDao getDatumDao() {
		return datumDao;
	}

	/**
	 * Set the datum DAO.
	 *
	 * <p>
	 * If configured, then {@link QueryingDatumStreamsAccessor} will be used.
	 * Otherwise {@link BasicDatumStreamsAccessor} will be.
	 * </p>
	 *
	 * @param datumDao
	 *        the datum DAO to set
	 * @since 1.11
	 */
	public final void setDatumDao(@Nullable DatumEntityDao datumDao) {
		this.datumDao = datumDao;
	}

	/**
	 * Get the datum stream metadata DAO.
	 *
	 * @return the DAO
	 * @since 1.13
	 */
	public final @Nullable DatumStreamMetadataDao getDatumStreamMetadataDao() {
		return datumStreamMetadataDao;
	}

	/**
	 * Set the datum stream metadata DAO.
	 *
	 * @param datumStreamMetadataDao
	 *        the DAO to set
	 * @since 1.13
	 */
	public final void setDatumStreamMetadataDao(
			@Nullable DatumStreamMetadataDao datumStreamMetadataDao) {
		this.datumStreamMetadataDao = datumStreamMetadataDao;
	}

	/**
	 * Get the query auditor.
	 *
	 * @return the auditor
	 * @since 1.11
	 */
	public final @Nullable QueryAuditor getQueryAuditor() {
		return queryAuditor;
	}

	/**
	 * Set the query auditor.
	 *
	 * @param queryAuditor
	 *        the auditor to set
	 * @since 1.11
	 */
	public final void setQueryAuditor(@Nullable QueryAuditor queryAuditor) {
		this.queryAuditor = queryAuditor;
	}

	/**
	 * Get the datum stream metadata cache.
	 *
	 * @return the cache
	 * @since 1.13
	 */
	public final @Nullable Cache<ObjectDatumStreamMetadataId, GeneralDatumMetadata> getDatumStreamMetadataCache() {
		return datumStreamMetadataCache;
	}

	/**
	 * Set the datum stream metadata cache.
	 *
	 * @param datumStreamMetadataCache
	 *        the cache to use
	 * @since 1.13
	 */
	public final void setDatumStreamMetadataCache(
			@Nullable Cache<ObjectDatumStreamMetadataId, GeneralDatumMetadata> datumStreamMetadataCache) {
		this.datumStreamMetadataCache = datumStreamMetadataCache;
	}

	/**
	 * Get a retry API.
	 *
	 * @return the retry API
	 * @since 2.2
	 */
	public final @Nullable RetryOperations getRetryOps() {
		return retryOps;
	}

	/**
	 * Set a retry API.
	 *
	 * @param retryOps
	 *        the retry API to set
	 * @since 2.2
	 */
	public final void setRetryOps(@Nullable RetryOperations retryOps) {
		this.retryOps = retryOps;
		didSetRetryOps(retryOps);
	}

	/**
	 * Called after the {@code retryOps} property is configured.
	 *
	 * @param retryOps
	 *        the operations that was configured
	 * @since 2.2
	 */
	protected void didSetRetryOps(@Nullable RetryOperations retryOps) {
		// extending classes can override
	}

	/**
	 * Get the energy validation threshold.
	 *
	 * @return the threshold; defaults to
	 *         {@link #DEFAULT_ENERGY_VALIDATION_THRESHOLD}
	 * @since 2.3
	 */
	public final double getEnergyValidationThreshold() {
		return energyValidationThreshold;
	}

	/**
	 * Set the energy validation threshold.
	 *
	 * <p>
	 * This value represents a multiplication factor by which an energy value
	 * exceeds the expected maximum energy value for its time period.
	 * </p>
	 *
	 * @param energyValidationThreshold
	 *        the threshold to set
	 * @since 2.3
	 */
	public final void setEnergyValidationThreshold(double energyValidationThreshold) {
		this.energyValidationThreshold = energyValidationThreshold;
	}

	/**
	 * Get the time gap validation threshold.
	 *
	 * <p>
	 * This value represents a duration between two datum that must be met to
	 * trigger a "time gap" style validation event.
	 * </p>
	 *
	 * @return the duration
	 * @since 2.3
	 */
	public final Duration getTimeGapValidationThreshold() {
		return timeGapValidationThreshold;
	}

	/**
	 * Set the time gap validation threshold.
	 *
	 * @param timeGapValidationThreshold
	 *        the value to use; if {@code null} then
	 *        {@link #DEFAULT_TIME_GAP_VALIDATION_THRESHOLD} will be used
	 *        instead
	 * @since 2.3
	 */
	public final void setTimeGapValidationThreshold(Duration timeGapValidationThreshold) {
		this.timeGapValidationThreshold = (timeGapValidationThreshold != null
				? timeGapValidationThreshold
				: DEFAULT_TIME_GAP_VALIDATION_THRESHOLD);
	}

	/**
	 * Get the security token DAO.
	 *
	 * @return the DAO
	 * @since 2.8
	 */
	public final @Nullable SecurityTokenDao getSecurityTokenDao() {
		return securityTokenDao;
	}

	/**
	 * Set the security token DAO.
	 *
	 * <p>
	 * This DAO must provide active tokens only. It is used to apply the current
	 * security policy of the token a datum stream was last saved with. Without
	 * it, the datum streams that were saved with a token can not be used.
	 * </p>
	 *
	 * @param securityTokenDao
	 *        the DAO to set
	 * @since 2.8
	 */
	public final void setSecurityTokenDao(@Nullable SecurityTokenDao securityTokenDao) {
		this.securityTokenDao = securityTokenDao;
	}

}
