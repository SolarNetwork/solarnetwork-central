/* ==================================================================
 * DaoUserExportBiz.java - 25/03/2018 1:01:05 PM
 *
 * Copyright 2018 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.datum.export.biz.dao;

import static java.util.stream.Collectors.toUnmodifiableMap;
import static net.solarnetwork.central.datum.v2.support.DatumUtils.criteriaFromFilter;
import static net.solarnetwork.central.security.AuthorizationException.requireNonNullObject;
import static net.solarnetwork.util.ObjectUtils.nonnull;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.time.Instant;
import java.time.InstantSource;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSource;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.BindException;
import org.springframework.validation.Errors;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.dao.UserRelatedIdentifiableConfigurationEntity;
import net.solarnetwork.central.datum.export.biz.DatumExportDestinationService;
import net.solarnetwork.central.datum.export.biz.DatumExportOutputFormatService;
import net.solarnetwork.central.datum.export.domain.DatumExportState;
import net.solarnetwork.central.datum.export.domain.DatumExportStatus;
import net.solarnetwork.central.datum.export.domain.OutputCompressionType;
import net.solarnetwork.central.datum.export.domain.ScheduleType;
import net.solarnetwork.central.datum.v2.dao.BasicDatumCriteria;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.user.dao.UserDao;
import net.solarnetwork.central.user.datum.export.biz.UserExportBiz;
import net.solarnetwork.central.user.datum.export.biz.UserExportTaskBiz;
import net.solarnetwork.central.user.datum.export.dao.UserAdhocDatumExportTaskInfoDao;
import net.solarnetwork.central.user.datum.export.dao.UserDataConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.UserDatumExportConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.UserDatumExportTaskInfoDao;
import net.solarnetwork.central.user.datum.export.dao.UserDestinationConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.UserOutputConfigurationDao;
import net.solarnetwork.central.user.datum.export.domain.BaseExportConfigurationEntity;
import net.solarnetwork.central.user.datum.export.domain.UserAdhocDatumExportTaskInfo;
import net.solarnetwork.central.user.datum.export.domain.UserDataConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportTaskInfo;
import net.solarnetwork.central.user.datum.export.domain.UserDestinationConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserOutputConfiguration;
import net.solarnetwork.central.user.domain.User;
import net.solarnetwork.domain.BasicLocalizedServiceInfo;
import net.solarnetwork.domain.Identity;
import net.solarnetwork.domain.LocalizedServiceInfo;
import net.solarnetwork.domain.datum.Aggregation;
import net.solarnetwork.event.AppEvent;
import net.solarnetwork.event.AppEventHandler;
import net.solarnetwork.service.IdentifiableConfiguration;
import net.solarnetwork.settings.SettingSpecifierProvider;
import net.solarnetwork.settings.support.SettingUtils;
import net.solarnetwork.util.StringUtils;

/**
 * DAO implementation of {@link UserExportBiz}.
 *
 * @author matt
 * @version 2.6
 */
public class DaoUserExportBiz implements UserExportBiz, AppEventHandler {

	/**
	 * The service property of destinations with the URL of the server that
	 * data, along with any credentials, is sent to.
	 */
	private static final String URL_SETTING = "url";

	private final Logger log = LoggerFactory.getLogger(getClass());

	private final InstantSource clock;
	private final UserDao userDao;
	private final UserDatumExportConfigurationDao datumExportConfigDao;
	private final UserDataConfigurationDao dataConfigDao;
	private final UserDestinationConfigurationDao destinationConfigDao;
	private final UserOutputConfigurationDao outputConfigDao;
	private final UserDatumExportTaskInfoDao taskDao;
	private final UserAdhocDatumExportTaskInfoDao adhocTaskDao;
	private final UserExportTaskBiz userExportTaskBiz;
	private final TextEncryptor textEncryptor;

	private final List<DatumExportOutputFormatService> outputFormatServices;
	private final List<DatumExportDestinationService> destinationServices;
	private final Map<String, Set<String>> serviceSecureKeys;

	private @Nullable MessageSource messageSource;

	/**
	 * Constructor.
	 *
	 * @param clock
	 *        the clock to use
	 * @param userDao
	 *        the user DAO to use, to look up the time zone of an account with
	 * @param datumExportConfigDao
	 *        the datum export configuration DAO to use
	 * @param dataConfigDao
	 *        the data configuration DAO to use
	 * @param destinationConfigDao
	 *        the destination configuration DAO to use
	 * @param outputConfigDao
	 *        the output configuration DAO to use
	 * @param taskDao
	 *        the task DAO to use
	 * @param adhocTaskDao
	 *        the ad hoc task DAO to use
	 * @param userExportTaskBiz
	 *        the export task service to use
	 * @param textEncryptor
	 *        the encryptor to handle sensitive properties with
	 * @param outputFormatServices
	 *        the output format services
	 * @param destinationServices
	 *        the destination services
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public DaoUserExportBiz(InstantSource clock, UserDao userDao,
			UserDatumExportConfigurationDao datumExportConfigDao, UserDataConfigurationDao dataConfigDao,
			UserDestinationConfigurationDao destinationConfigDao,
			UserOutputConfigurationDao outputConfigDao, UserDatumExportTaskInfoDao taskDao,
			UserAdhocDatumExportTaskInfoDao adhocTaskDao, UserExportTaskBiz userExportTaskBiz,
			TextEncryptor textEncryptor, List<DatumExportOutputFormatService> outputFormatServices,
			List<DatumExportDestinationService> destinationServices) {
		super();
		this.clock = requireNonNullArgument(clock, "clock");
		this.userDao = requireNonNullArgument(userDao, "userDao");
		this.datumExportConfigDao = requireNonNullArgument(datumExportConfigDao, "datumExportConfigDao");
		this.dataConfigDao = requireNonNullArgument(dataConfigDao, "dataConfigDao");
		this.destinationConfigDao = requireNonNullArgument(destinationConfigDao, "destinationConfigDao");
		this.outputConfigDao = requireNonNullArgument(outputConfigDao, "outputConfigDao");
		this.taskDao = requireNonNullArgument(taskDao, "taskDao");
		this.adhocTaskDao = requireNonNullArgument(adhocTaskDao, "adhocTaskDao");
		this.userExportTaskBiz = requireNonNullArgument(userExportTaskBiz, "userExportTaskBiz");
		this.textEncryptor = requireNonNullArgument(textEncryptor, "textEncryptor");
		this.outputFormatServices = requireNonNullArgument(outputFormatServices, "outputFormatServices");
		this.destinationServices = requireNonNullArgument(destinationServices, "destinationServices");

		// create a map of all services to their corresponding secure keys
		// we assume here that all integration and datum stream identifiers are globally unique
		this.serviceSecureKeys = Stream.of(outputFormatServices, destinationServices)
				.flatMap(Collection::stream).map(SettingSpecifierProvider.class::cast)
				.collect(toUnmodifiableMap(SettingSpecifierProvider::getSettingUid,
						s -> SettingUtils.secureKeys(s.getSettingSpecifiers())));
	}

	@Override
	public Iterable<DatumExportOutputFormatService> availableOutputFormatServices() {
		List<DatumExportOutputFormatService> svcs = this.outputFormatServices;
		return (svcs != null ? svcs : List.of());
	}

	@Override
	public Iterable<DatumExportDestinationService> availableDestinationServices() {
		List<DatumExportDestinationService> svcs = this.destinationServices;
		return (svcs != null ? svcs : List.of());
	}

	@Override
	public Iterable<LocalizedServiceInfo> availableOutputCompressionTypes(Locale locale) {
		List<LocalizedServiceInfo> results = new ArrayList<>(OutputCompressionType.values().length);
		for ( OutputCompressionType type : OutputCompressionType.values() ) {
			String name = type.toString();
			String desc = null;
			if ( messageSource != null ) {
				name = messageSource.getMessage("compressionType." + type.name() + ".key", null, name,
						locale);
				desc = messageSource.getMessage("compressionType." + type.name() + ".desc", null, null,
						locale);
			}
			results.add(new BasicLocalizedServiceInfo(String.valueOf(type.getKey()), locale, name, desc,
					null));
		}
		return results;
	}

	@Override
	public Iterable<LocalizedServiceInfo> availableScheduleTypes(Locale locale) {
		List<LocalizedServiceInfo> results = new ArrayList<>(ScheduleType.values().length);
		for ( ScheduleType type : ScheduleType.values() ) {
			if ( type == ScheduleType.Adhoc ) {
				// ad hoc not a supported user export type here
				continue;
			}
			String name = type.toString();
			String desc = null;
			if ( messageSource != null ) {
				name = messageSource.getMessage("scheduleType." + type.name() + ".key", null, name,
						locale);
				desc = messageSource.getMessage("scheduleType." + type.name() + ".desc", null, null,
						locale);
			}
			results.add(new BasicLocalizedServiceInfo(String.valueOf(type.getKey()), locale, name, desc,
					null));
		}
		return results;
	}

	@Override
	public Iterable<LocalizedServiceInfo> availableAggregationTypes(Locale locale) {
		List<LocalizedServiceInfo> results = new ArrayList<>(ScheduleType.values().length);
		for ( Aggregation type : Aggregation.values() ) {
			String name = type.toString();
			String desc = null;
			if ( messageSource != null ) {
				name = messageSource.getMessage("aggregation." + type.name() + ".key", null, name,
						locale);
				desc = messageSource.getMessage("aggregation." + type.name() + ".desc", null, null,
						locale);
			}
			results.add(new BasicLocalizedServiceInfo(String.valueOf(type.getKey()), locale, name, desc,
					null));
		}
		return results;
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public @Nullable UserDatumExportConfiguration datumExportConfigurationForUser(Long userId, Long id) {
		return datumExportConfigDao.get(new UserLongCompositePK(userId, id), userId);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public Long saveDatumExportConfiguration(UserDatumExportConfiguration configuration) {
		if ( configuration.getSchedule() == ScheduleType.Adhoc ) {
			// nothing runs a saved configuration with this schedule
			final Errors errors = new BindException(configuration, "export");
			errors.reject("error.export.schedule.unsupported", null,
					"The Export Job schedule must be hourly, daily, weekly, or monthly.");
			throw new ValidationException(errors);
		}
		UserDatumExportConfiguration existing = null;
		if ( configuration.id().entityIdIsAssigned() ) {
			final Long id = configuration.getConfigId();
			existing = requireNonNullObject(
					datumExportConfigurationForUser(configuration.getUserId(), id), id);
		}
		requireUserConfiguration(configuration, configuration.getUserDataConfiguration());
		requireUserConfiguration(configuration, configuration.getUserOutputConfiguration());
		requireUserConfiguration(configuration, configuration.getUserDestinationConfiguration());
		configuration.setMinimumExportDate(minimumExportDate(configuration, existing));
		configuration.setTokenId(SecurityUtils.currentTokenId());
		return datumExportConfigDao.create(configuration.getUserId(), configuration).getEntityId();
	}

	/**
	 * Get the minimum export date to save an export with.
	 *
	 * <p>
	 * Without a date, a new export starts with the current hour, day, week, or
	 * month of its schedule, and an existing one continues from the date it
	 * has.
	 * </p>
	 *
	 * <p>
	 * A date is moved to the start of its hour, day, week, or month, in the
	 * time zone of the account. That does not change what is exported, but the
	 * export would run too late otherwise.
	 * </p>
	 *
	 * @param configuration
	 *        the export to save
	 * @param existing
	 *        the existing export, or {@code null} if {@code configuration} is
	 *        new
	 * @return the date to use, or {@code null} to leave the date of
	 *         {@code existing} as it is
	 */
	private @Nullable Instant minimumExportDate(UserDatumExportConfiguration configuration,
			@Nullable UserDatumExportConfiguration existing) {
		final Instant given = configuration.getMinimumExportDate();
		Instant date = given;
		if ( date == null ) {
			date = (existing != null ? existing.getMinimumExportDate() : clock.instant());
			if ( date == null ) {
				return null;
			}
		}
		final ZoneId zone;
		if ( existing != null ) {
			zone = existing.zone();
		} else {
			final User user = userDao.getUserWithLocation(configuration.getUserId());
			zone = (user != null ? user.timeZone() : ZoneOffset.UTC);
		}
		final Instant start = configuration.getSchedule().exportDate(date.atZone(zone)).toInstant();
		if ( given == null && existing != null && start.equals(date) ) {
			// a running export can change the date at any time, so do not store it again needlessly
			return null;
		}
		return start;
	}

	/**
	 * Verify that a configuration used by an export exists for the user that
	 * owns the export.
	 *
	 * @param export
	 *        the export
	 * @param configuration
	 *        the configuration the export refers to, or {@code null} if none
	 * @throws net.solarnetwork.central.security.AuthorizationException
	 *         if the owner of {@code export} has no such configuration
	 */
	private void requireUserConfiguration(UserDatumExportConfiguration export,
			@Nullable BaseExportConfigurationEntity<?> configuration) {
		if ( configuration == null ) {
			return;
		}
		final Long id = configuration.getConfigId();
		requireNonNullObject(configurationForUser(export.getUserId(), configuration.getClass(), id), id);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteDatumExportConfiguration(UserDatumExportConfiguration configuration) {
		datumExportConfigDao.delete(configuration);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public List<UserDatumExportConfiguration> datumExportsForUser(Long userId) {
		return datumExportConfigDao.findConfigurationsForUser(userId);
	}

	@SuppressWarnings("unchecked")
	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public <T extends UserRelatedIdentifiableConfigurationEntity<?>> @Nullable T configurationForUser(
			Long userId, Class<T> configurationClass, Long id) {
		final var pk = new UserLongCompositePK(userId, id);
		if ( UserDataConfiguration.class.isAssignableFrom(configurationClass) ) {
			return (T) dataConfigDao.get(pk, userId);
		} else if ( UserDestinationConfiguration.class.isAssignableFrom(configurationClass) ) {
			return (T) destinationConfigDao.get(pk, userId);
		} else if ( UserOutputConfiguration.class.isAssignableFrom(configurationClass) ) {
			return (T) outputConfigDao.get(pk, userId);
		}
		throw new IllegalArgumentException("Unsupported configurationClass: " + configurationClass);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteConfiguration(UserRelatedIdentifiableConfigurationEntity<?> configuration) {
		switch (configuration) {
			case UserDataConfiguration userDataConfiguration -> dataConfigDao
					.delete(userDataConfiguration);
			case UserDestinationConfiguration userDestinationConfiguration -> destinationConfigDao
					.delete(userDestinationConfiguration);
			case UserOutputConfiguration userOutputConfiguration -> outputConfigDao
					.delete(userOutputConfiguration);
			case null, default -> throw new IllegalArgumentException(
					"Unsupported configuration type: " + configuration);
		}
	}

	private static @Nullable String urlSetting(@Nullable Map<String, Object> serviceProps) {
		final Object url = (serviceProps != null ? serviceProps.get(URL_SETTING) : null);
		return StringUtils.nonEmptyString(url != null ? url.toString() : null);
	}

	/**
	 * Verify that sensitive properties are given again.
	 *
	 * @param entity
	 *        the configuration to save
	 * @param existingServiceProps
	 *        the existing service properties
	 * @param givenServiceProps
	 *        the given service properties
	 * @param secureKeys
	 *        the keys of the sensitive properties
	 * @throws ValidationException
	 *         if an existing sensitive property is not given, or given as an
	 *         empty value or a digest
	 */
	private static void requireSensitiveProperties(BaseExportConfigurationEntity<?> entity,
			Map<String, Object> existingServiceProps, Map<String, Object> givenServiceProps,
			Set<String> secureKeys) {
		final Errors errors = new BindException(entity, "configuration");
		for ( String key : new TreeSet<>(secureKeys) ) {
			final Object existing = existingServiceProps.get(key);
			final Object given = givenServiceProps.get(key);
			if ( existing != null && !existing.toString().isBlank()
					&& (given == null || given.toString().isEmpty()
							|| StringUtils.DIGEST_PREFIX_PATTERN.matcher(given.toString()).matches()) ) {
				errors.reject("error.export.secret.required", new Object[] { key },
						"The %s setting must be given again, because the url is changed."
								.formatted(key));
			}
		}
		if ( errors.hasErrors() ) {
			throw new ValidationException(errors);
		}
	}

	/**
	 * Merge the service properties of a configuration to save with those of the
	 * existing configuration it updates, if it has an assigned primary key.
	 *
	 * <p>
	 * The given properties replace the existing ones, but a sensitive property
	 * keeps its existing value if it is not given, or given as an empty value
	 * or a digest. It is removed if it is given as only white space.
	 * </p>
	 *
	 * <p>
	 * A sensitive property is not kept if the service is changed. If the
	 * {@code url} property is changed then it must be given again, or as only
	 * white space to remove it, as it must not be sent to another server than
	 * the one it was given for.
	 * </p>
	 *
	 * @param <T>
	 *        the configuration type
	 * @param entity
	 *        the configuration to save
	 * @return the configuration, with its sensitive properties encrypted
	 * @throws net.solarnetwork.central.security.AuthorizationException
	 *         if {@code entity} has an assigned primary key, and the user has
	 *         no configuration with that key
	 * @throws ValidationException
	 *         if a sensitive property must be given again, and is not
	 */
	private <T extends BaseExportConfigurationEntity<?>> T mergeServiceProperties(@Nullable T entity) {
		entity = requireNonNullArgument(entity, "entity");
		final BaseExportConfigurationEntity<?> existing = (entity.id().entityIdIsAssigned()
				? requireNonNullObject(configurationForUser(entity.getUserId(), entity.getClass(),
						entity.getConfigId()), entity.getConfigId())
				: null);
		final Map<String, Object> givenServiceProps = Objects
				.requireNonNullElseGet(entity.getServiceProps(), Map::of);
		final Map<String, Object> serviceProps = new LinkedHashMap<>(givenServiceProps);
		final Map<String, Object> existingServiceProps = (existing != null
				&& Objects.equals(entity.getServiceIdentifier(), existing.getServiceIdentifier())
						? existing.getServiceProps()
						: null);
		final Set<String> secureEntrySettings = serviceSecureKeys.get(entity.getServiceIdentifier());
		if ( secureEntrySettings != null && existingServiceProps != null
				&& !Objects.equals(urlSetting(givenServiceProps), urlSetting(existingServiceProps)) ) {
			requireSensitiveProperties(entity, existingServiceProps, givenServiceProps,
					secureEntrySettings);
		}
		for ( Iterator<Entry<String, Object>> propItr = serviceProps.entrySet().iterator(); propItr
				.hasNext(); ) {
			Entry<String, Object> prop = propItr.next();
			String propName = prop.getKey();
			String propStringVal = prop.getValue() != null ? prop.getValue().toString() : null;
			if ( secureEntrySettings != null && secureEntrySettings.contains(propName) ) {
				if ( propStringVal != null && !propStringVal.isEmpty() && propStringVal.isBlank() ) {
					// provided non-empty but blank password: remove password from config
					propItr.remove();
				} else if ( propStringVal == null || propStringVal.isEmpty()
						|| StringUtils.DIGEST_PREFIX_PATTERN.matcher(propStringVal).matches() ) {
					// secure value is provided that is empty or is already a digest value; do not change existing value
					Object existingVal = (existingServiceProps != null
							? existingServiceProps.get(propName)
							: null);
					if ( existingVal != null && !existingVal.toString().isBlank() ) {
						serviceProps.put(propName, existingVal);
					} else {
						// remove blank property
						propItr.remove();
					}
				}
			} else if ( prop.getValue() == null || (propStringVal != null && propStringVal.isBlank()) ) {
				// remove blank property
				propItr.remove();
			}
		}

		if ( secureEntrySettings != null && existingServiceProps != null ) {
			for ( String propName : secureEntrySettings ) {
				final Object existingVal = existingServiceProps.get(propName);
				if ( !givenServiceProps.containsKey(propName) && existingVal != null
						&& !existingVal.toString().isBlank() ) {
					// secure value is not provided; do not change existing value
					serviceProps.put(propName, existingVal);
				}
			}
		}

		if ( serviceProps.isEmpty() && givenServiceProps.isEmpty() ) {
			return entity;
		}

		if ( !serviceProps.equals(entity.getServiceProps()) ) {
			entity.setServiceProps(serviceProps);
		}

		// make sensitive properties
		entity.maskSensitiveInformation(serviceSecureKeys::get, textEncryptor);

		return entity;
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public Long saveConfiguration(UserRelatedIdentifiableConfigurationEntity<?> configuration) {
		requireSupportedConfiguration(configuration);
		if ( configuration instanceof BaseExportConfigurationEntity<?> c ) {
			c.setTokenId(SecurityUtils.currentTokenId());
		}
		return nonnull(switch (configuration) {
			case UserDataConfiguration c -> dataConfigDao.save(mergeServiceProperties(c)).getEntityId();
			case UserDestinationConfiguration c -> destinationConfigDao.save(mergeServiceProperties(c))
					.getEntityId();
			case UserOutputConfiguration c -> outputConfigDao.save(mergeServiceProperties(c))
					.getEntityId();
			case null, default -> throw new IllegalArgumentException(
					"Unsupported configuration: " + configuration);
		}, "Primary key");
	}

	@SuppressWarnings("unchecked")
	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public <T extends UserRelatedIdentifiableConfigurationEntity<?>> List<T> configurationsForUser(
			Long userId, Class<T> configurationClass) {
		if ( UserDataConfiguration.class.isAssignableFrom(configurationClass) ) {
			return (List<T>) dataConfigDao.findConfigurationsForUser(userId);
		} else if ( UserDestinationConfiguration.class.isAssignableFrom(configurationClass) ) {
			return (List<T>) destinationConfigDao.findConfigurationsForUser(userId);
		} else if ( UserOutputConfiguration.class.isAssignableFrom(configurationClass) ) {
			return (List<T>) outputConfigDao.findConfigurationsForUser(userId);
		}
		throw new IllegalArgumentException("Unsupported configurationClass: " + configurationClass);
	}

	@Transactional(propagation = Propagation.SUPPORTS)
	@Override
	public UserDatumExportTaskInfo saveDatumExportTaskForConfiguration(
			UserDatumExportConfiguration configuration, Instant exportDate) {
		return userExportTaskBiz.submitDatumExportConfiguration(configuration, exportDate);
	}

	/**
	 * Verify that an ad hoc export has everything it needs to run.
	 *
	 * @param config
	 *        the export
	 * @throws ValidationException
	 *         if {@code config} has no date range, or one that does not end
	 *         after it starts, or virtual IDs, or no output or destination with
	 *         a supported service, or destination settings the service does not
	 *         support
	 */
	private void requireCompleteExport(UserDatumExportConfiguration config) {
		final Errors errors = new BindException(config, "export");
		final BasicDatumCriteria criteria = (config.getUserDataConfiguration() != null
				? criteriaFromFilter(config.getUserDataConfiguration().getDatumFilter())
				: null);
		if ( criteria == null || !criteria.hasDateOrLocalDateRange() ) {
			errors.reject("error.export.dates.required", null,
					"The Export Data Set must have a start date and an end date.");
		} else if ( !hasPositiveDateRange(criteria) ) {
			errors.reject("error.export.dates.order", null,
					"The Export Data Set end date must be after the start date.");
		}
		validateNoVirtualIds(errors, criteria);
		validateService(errors, "Export Format", config.getUserOutputConfiguration(),
				outputFormatServices);
		validateDestination(errors, config.getUserDestinationConfiguration());
		if ( errors.hasErrors() ) {
			throw new ValidationException(errors);
		}
	}

	private static boolean hasPositiveDateRange(BasicDatumCriteria criteria) {
		final Instant start = criteria.getStartDate();
		final Instant end = criteria.getEndDate();
		if ( start != null && end != null && !end.isAfter(start) ) {
			return false;
		}
		final LocalDateTime localStart = criteria.getLocalStartDate();
		final LocalDateTime localEnd = criteria.getLocalEndDate();
		return (localStart == null || localEnd == null || localEnd.isAfter(localStart));
	}

	/**
	 * Verify that exports support a configuration.
	 *
	 * @param config
	 *        the configuration
	 * @throws ValidationException
	 *         if {@code config} has virtual IDs, or is for an output or
	 *         destination and does not have a supported service, or has
	 *         destination settings the service does not support
	 */
	private void requireSupportedConfiguration(UserRelatedIdentifiableConfigurationEntity<?> config) {
		final Errors errors = new BindException(config, "configuration");
		if ( config instanceof UserOutputConfiguration c ) {
			validateService(errors, "Export Format", c, outputFormatServices);
		} else if ( config instanceof UserDestinationConfiguration c ) {
			validateDestination(errors, c);
		} else if ( config instanceof UserDataConfiguration c ) {
			validateNoVirtualIds(errors, criteriaFromFilter(c.getDatumFilter()));
		}
		if ( errors.hasErrors() ) {
			throw new ValidationException(errors);
		}
	}

	private static void validateNoVirtualIds(Errors errors, @Nullable BasicDatumCriteria criteria) {
		// the DAO method that exports datum does not support virtual IDs
		if ( criteria != null && criteria.hasIdMappings() ) {
			errors.reject("error.export.virtualIds.unsupported", null,
					"The Export Data Set does not support virtual node or source IDs.");
		}
	}

	private void validateDestination(Errors errors, @Nullable UserDestinationConfiguration config) {
		validateService(errors, "Export Destination", config, destinationServices);
		if ( config == null ) {
			return;
		}
		for ( DatumExportDestinationService service : destinationServices ) {
			if ( Objects.equals(service.getId(), config.getServiceIdentifier()) ) {
				service.validate(config, errors);
			}
		}
	}

	private static void validateService(Errors errors, String name,
			@Nullable IdentifiableConfiguration config, List<? extends Identity<String>> services) {
		if ( config == null ) {
			errors.reject("error.export.configuration.required", new Object[] { name },
					"The %s is required.".formatted(name));
			return;
		}
		final String serviceId = config.getServiceIdentifier();
		if ( serviceId == null || serviceId.isBlank() ) {
			errors.reject("error.export.serviceIdentifier.required", new Object[] { name },
					"The %s service ID is required.".formatted(name));
		} else if ( services.stream().noneMatch(s -> serviceId.equals(s.getId())) ) {
			errors.reject("error.export.serviceIdentifier.unsupported", new Object[] { name, serviceId },
					"The %s service ID [%s] is not supported.".formatted(name, serviceId));
		}
	}

	@Transactional(propagation = Propagation.SUPPORTS)
	@Override
	public UserAdhocDatumExportTaskInfo saveAdhocDatumExportTaskForConfiguration(
			UserDatumExportConfiguration config) {
		requireCompleteExport(config);
		if ( config.getUserOutputConfiguration() != null ) {
			config.getUserOutputConfiguration().maskSensitiveInformation(serviceSecureKeys::get,
					textEncryptor);
		}
		if ( config.getUserDestinationConfiguration() != null ) {
			config.getUserDestinationConfiguration().maskSensitiveInformation(serviceSecureKeys::get,
					textEncryptor);
		}
		return userExportTaskBiz.submitAdhocDatumExportConfiguration(config);
	}

	@Transactional(propagation = Propagation.SUPPORTS)
	@Override
	public List<UserAdhocDatumExportTaskInfo> adhocExportTasksForUser(Long userId,
			@Nullable Set<DatumExportState> states, @Nullable Boolean success) {
		return adhocTaskDao.findTasksForUser(userId, states, success);
	}

	@Override
	public void handleEvent(AppEvent event) {
		if ( event == null || !DatumExportStatus.EVENT_TOPIC_JOB_STATUS_CHANGED.equals(event.getTopic())
				|| !(event.getProperty(DatumExportStatus.EVENT_PROP_JOB_STATE) instanceof Character
						&& event.getProperty(
								DatumExportStatus.EVENT_PROP_JOB_ID) instanceof String jobId) ) {
			return;
		}
		DatumExportState jobState = DatumExportState
				.forKey((char) event.getProperty(DatumExportStatus.EVENT_PROP_JOB_STATE));
		if ( jobState != DatumExportState.Completed ) {
			return;
		}

		// TODO: maybe rename this TASK_ID?
		UUID taskId = UUID.fromString(jobId);

		UserDatumExportTaskInfo info = taskDao.getForTaskId(taskId);
		if ( info == null || info.getConfig() == null
				|| info.getUserDatumExportConfigurationId() == null ) {
			log.info("Datum export job {} has no associated user export task", jobId);
			return;
		}

		boolean success = false;
		if ( event.getProperty(DatumExportStatus.EVENT_PROP_SUCCESS) instanceof Boolean ) {
			success = (Boolean) event.getProperty(DatumExportStatus.EVENT_PROP_SUCCESS);
		}
		if ( !success ) {
			log.info("Datum export job {} was not successful; not updating minimum export date: {}",
					jobId, event.getProperty(DatumExportStatus.EVENT_PROP_MESSAGE));
			return;
		}

		ScheduleType schedule = info.getConfig().getSchedule();
		if ( schedule == null ) {
			return;
		}

		ZoneId zone = (info.getConfig().getTimeZoneId() != null
				? ZoneId.of(info.getConfig().getTimeZoneId())
				: ZoneOffset.UTC);
		ZonedDateTime nextExportDate = schedule.nextExportDate(info.getExportDate().atZone(zone));
		log.info("Updating user {} export task {} minimum epxort date to {} for job {}",
				info.getUserId(), info.getUserDatumExportConfigurationId(), nextExportDate, jobId);
		datumExportConfigDao.updateMinimumExportDate(info.getUserDatumExportConfigurationId(),
				info.getUserId(), nextExportDate.toInstant());
	}

	/**
	 * A message source for resolving messages with.
	 *
	 * @param messageSource
	 *        the message source
	 */
	public final void setMessageSource(@Nullable MessageSource messageSource) {
		this.messageSource = messageSource;
	}

}
