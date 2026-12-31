/* ==================================================================
 * OcppSessionManager.java - 27/02/2020 7:56:35 pm
 *
 * Copyright 2020 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.ocpp.service;

import static java.util.Collections.singleton;
import static net.solarnetwork.domain.datum.Datum.REVERSE_ACCUMULATING_SUFFIX_KEY;
import static net.solarnetwork.util.ObjectUtils.nonnull;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import static net.solarnetwork.util.StringUtils.expandTemplateString;
import java.io.Serial;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.StreamSupport;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import net.solarnetwork.central.datum.biz.DatumProcessor;
import net.solarnetwork.central.datum.domain.GeneralNodeDatum;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumPK;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.ocpp.dao.CentralChargeSessionDao;
import net.solarnetwork.central.ocpp.dao.ChargePointSettingsDao;
import net.solarnetwork.central.ocpp.domain.CentralChargePoint;
import net.solarnetwork.central.ocpp.domain.ChargePointSettings;
import net.solarnetwork.central.ocpp.domain.UserSettings;
import net.solarnetwork.domain.datum.AcEnergyDatum;
import net.solarnetwork.domain.datum.AtmosphericDatum;
import net.solarnetwork.domain.datum.DatumSamples;
import net.solarnetwork.domain.datum.DatumSamplesType;
import net.solarnetwork.domain.datum.EnergyDatum;
import net.solarnetwork.ocpp.dao.ChargePointDao;
import net.solarnetwork.ocpp.dao.PurgePostedChargeSessionsTask;
import net.solarnetwork.ocpp.domain.AuthorizationInfo;
import net.solarnetwork.ocpp.domain.AuthorizationStatus;
import net.solarnetwork.ocpp.domain.ChargePoint;
import net.solarnetwork.ocpp.domain.ChargePointIdentity;
import net.solarnetwork.ocpp.domain.ChargeSession;
import net.solarnetwork.ocpp.domain.ChargeSessionEndInfo;
import net.solarnetwork.ocpp.domain.ChargeSessionStartInfo;
import net.solarnetwork.ocpp.domain.Location;
import net.solarnetwork.ocpp.domain.Measurand;
import net.solarnetwork.ocpp.domain.Phase;
import net.solarnetwork.ocpp.domain.ReadingContext;
import net.solarnetwork.ocpp.domain.SampledValue;
import net.solarnetwork.ocpp.domain.UnitOfMeasure;
import net.solarnetwork.ocpp.service.AuthorizationException;
import net.solarnetwork.ocpp.service.AuthorizationService;
import net.solarnetwork.ocpp.service.cs.ChargeSessionManager;
import net.solarnetwork.service.ServiceLifecycleObserver;
import net.solarnetwork.service.support.BasicIdentifiable;
import net.solarnetwork.settings.SettingsChangeObserver;
import net.solarnetwork.util.NumberUtils;

/**
 * A {@link ChargeSessionManager} that generates datum from charge session
 * transaction data.
 *
 * @author matt
 * @version 2.7
 */
public class OcppSessionDatumManager extends BasicIdentifiable
		implements ChargeSessionManager, SettingsChangeObserver, ServiceLifecycleObserver {

	/**
	 * Datum property name enumeration.
	 */
	public enum DatumProperty {

		/** An authorization token, e.g. RFID ID. */
		AuthorizationToken("token", DatumSamplesType.Status),

		/** The reservation ID. */
		ReservationId("reservationId", DatumSamplesType.Status),

		/** A charging session ID. */
		SessionId("sessionId", DatumSamplesType.Status),

		/** The session duration, in seconds. */
		SessionDuration("duration", DatumSamplesType.Status),

		/**
		 * The session end authorization token, if different from the starting
		 * token.
		 */
		SessionEndAuthorizationToken("endToken", DatumSamplesType.Status),

		/** The session end date. */
		SessionEndDate("endDate", DatumSamplesType.Status),

		/** The session end reason. */
		SessionEndReason("endReason", DatumSamplesType.Status),

		/** The charging session transaction ID. */
		TransactionId("transactionId", DatumSamplesType.Status),

		;

		private final String propertyName;
		private final DatumSamplesType classification;

		DatumProperty(String propertyName, DatumSamplesType classification) {
			this.propertyName = propertyName;
			this.classification = classification;
		}

		/**
		 * Get the property name.
		 *
		 * @return the property name
		 */
		public String getPropertyName() {
			return propertyName;
		}

		/**
		 * Get the property classification.
		 *
		 * @return the classification
		 */
		public DatumSamplesType getClassification() {
			return classification;
		}

	}

	/** The default {@code maxTemperatureScale} value. */
	public static final int DEFAULT_MAX_TEMPERATURE_SCALE = 1;

	private final Logger log = LoggerFactory.getLogger(getClass());

	private final AuthorizationService authService;
	private final ChargePointDao chargePointDao;
	private final CentralChargeSessionDao chargeSessionDao;
	private final DatumEntityDao datumDao;
	private final ChargePointSettingsDao chargePointSettingsDao;
	private @Nullable DatumProcessor fluxPublisher;
	private String sourceIdTemplate = UserSettings.DEFAULT_SOURCE_ID_TEMPLATE;
	private int maxTemperatureScale = DEFAULT_MAX_TEMPERATURE_SCALE;
	private @Nullable TaskScheduler taskScheduler;

	private final PurgePostedChargeSessionsTask purgePostedTask = new PurgePostedChargeSessionsTask();
	private @Nullable ScheduledFuture<?> configurationFuture;
	private @Nullable ScheduledFuture<?> purgePostedFuture;

	/**
	 * Constructor.
	 *
	 * @param authService
	 *        the authorization service to use
	 * @param chargePointDao
	 *        the charge point DAO to use; its {@code objectType} must be
	 *        {@link CentralChargePoint}
	 * @param chargeSessionDao
	 *        the charge session DAO to use
	 * @param datumDao
	 *        the DAO for saving Datum
	 * @param chargePointSettingsDao
	 *        the charge point settings DAO
	 * @throws IllegalArgumentException
	 *         if any parameter is {@code null}
	 */
	public OcppSessionDatumManager(AuthorizationService authService, ChargePointDao chargePointDao,
			CentralChargeSessionDao chargeSessionDao, DatumEntityDao datumDao,
			ChargePointSettingsDao chargePointSettingsDao) {
		super();
		this.authService = requireNonNullArgument(authService, "authService");
		this.chargePointDao = requireNonNullArgument(chargePointDao, "chargePointDao");
		if ( !CentralChargePoint.class.isAssignableFrom(chargePointDao.getObjectType()) ) {
			throw new IllegalArgumentException(
					"The chargePointDao objectType must be CentralChargePoint.");
		}
		this.chargeSessionDao = requireNonNullArgument(chargeSessionDao, "chargeSessionDao");
		this.datumDao = requireNonNullArgument(datumDao, "datumDao");
		this.chargePointSettingsDao = requireNonNullArgument(chargePointSettingsDao,
				"chargePointSettingsDao");
	}

	@Override
	public void serviceDidStartup() {
		reconfigure();

	}

	@Override
	public void serviceDidShutdown() {
		stopTasks();
	}

	@Override
	public synchronized void configurationChanged(@Nullable Map<String, Object> properties) {
		if ( properties == null || properties.isEmpty() ) {
			return;
		}
		reconfigure();
	}

	private synchronized void stopTasks() {
		if ( purgePostedFuture != null ) {
			if ( !purgePostedFuture.isDone() ) {
				purgePostedFuture.cancel(true);
			}
			purgePostedFuture = null;
		}
	}

	private synchronized void reconfigure() {
		if ( taskScheduler != null ) {
			stopTasks();
			if ( configurationFuture != null ) {
				if ( !configurationFuture.isDone() ) {
					configurationFuture.cancel(true);
				}
			}
			configurationFuture = taskScheduler.schedule(new ConfigurationTask(),
					Instant.ofEpochMilli(System.currentTimeMillis() + 1000));
		}
	}

	private final class ConfigurationTask implements Runnable {

		@Override
		public void run() {
			TaskScheduler scheduler = getTaskScheduler();
			if ( scheduler == null ) {
				return;
			}
			synchronized ( OcppSessionDatumManager.this ) {
				configurationFuture = null;
				stopTasks();
				int purgeHours = getPurgePostedChargeSessionsExpirationHours();
				if ( purgeHours > 0 ) {
					log.info("Scheduling OCPP posted charge session purge task at {} hours.",
							purgeHours);
					long purgeMs = TimeUnit.HOURS.toMillis(purgeHours) / 4;
					purgePostedFuture = scheduler.scheduleWithFixedDelay(purgePostedTask,
							Instant.ofEpochMilli(System.currentTimeMillis() + purgeMs),
							Duration.ofMillis(purgeMs));
				}
			}
		}

	}

	private @Nullable CentralChargePoint chargePoint(ChargePointIdentity identifier) {
		return (CentralChargePoint) chargePointDao.getForIdentity(identifier);
	}

	private CentralChargePoint chargePoint(ChargePointIdentity identifier, String authId,
			final @Nullable String txId) {
		CentralChargePoint cp = chargePoint(identifier);
		if ( cp == null ) {
			throw new AuthorizationException(
					String.format("ChargePoint %s not available.", identifier.getIdentifier()),
					new AuthorizationInfo(authId, AuthorizationStatus.Invalid), txId);
		}
		return cp;
	}

	@Transactional(propagation = Propagation.REQUIRED, noRollbackFor = AuthorizationException.class)
	@Override
	public ChargeSession startChargingSession(ChargeSessionStartInfo info)
			throws AuthorizationException {
		// get next transaction ID; this is required even if authorization/session checks fail
		// to adhere to OCPP spec
		final String txId = (info.getTransactionId() == null
				? String.valueOf(chargeSessionDao.nextTransactionId())
				: info.getTransactionId());

		final String authId = info.getAuthorizationId();
		if ( authId == null ) {
			throw new AuthorizationException("Missing authorization.",
					new AuthorizationInfo("", AuthorizationStatus.Invalid));
		}
		final CentralChargePoint cp = chargePoint(info.getChargePointId(), authId, txId);

		// persist a new session
		final ChargeSession sess;
		try {
			sess = nonnull(
					chargeSessionDao.get(chargeSessionDao
							.save(new ChargeSession(UUID.randomUUID(), info.getTimestampStart(), authId,
									cp.id(), info.getEvseId(), info.getConnectorId(), txId))),
					"ChargeSession");
		} catch ( DataIntegrityViolationException e ) {
			// assume this is from no matching Charge Point for the given chargePointId value
			throw new AuthorizationException(
					new AuthorizationInfo(authId, AuthorizationStatus.Invalid, null, null));
		}

		// check authorization
		AuthorizationInfo authInfo = authService.authorize(info.getChargePointId(), authId);
		if ( authInfo == null || AuthorizationStatus.Accepted != authInfo.getStatus() ) {
			throw new AuthorizationException(authInfo, txId);
		}

		// generate Datum from start meter value

		// @formatter:off
		SampledValue reading = SampledValue.builder()
				.withSessionId(sess.id())
				.withTimestamp(sess.getCreated())
				.withContext(ReadingContext.TransactionBegin)
				.withLocation(Location.Outlet)
				.withMeasurand(Measurand.EnergyActiveImportRegister)
				.withUnit(UnitOfMeasure.Wh)
				.withValue(String.valueOf(info.getMeterStart()))
				.build();
		// @formatter:on
		chargeSessionDao.addReadings(singleton(reading));

		ChargePointSettings cps = settingsForChargePoint(cp.getUserId(), cp.id());
		publishDatum(datum(cp, cps, sess, reading));

		return sess;
	}

	private void publishDatum(@Nullable Datum d) {
		if ( d == null ) {
			return;
		}
		if ( d.settings.isPublishToSolarIn() ) {
			datumDao.store(d);
		}
		if ( d.settings.isPublishToSolarFlux() ) {
			final DatumProcessor publisher = getFluxPublisher();
			if ( publisher != null && publisher.isConfigured() ) {
				publisher.processDatum(d);
			}
		}
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public @Nullable ChargeSession getActiveChargingSession(ChargePointIdentity identifier,
			String transactionId) throws AuthorizationException {
		ChargePoint cp = chargePoint(identifier, "", transactionId);
		return chargeSessionDao.getIncompleteChargeSessionForTransaction(cp.id(), transactionId);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public Collection<ChargeSession> getActiveChargingSessions(ChargePointIdentity identifier) {
		if ( identifier != null ) {
			ChargePoint cp = chargePoint(identifier, "", null);
			return chargeSessionDao.getIncompleteChargeSessionsForChargePoint(cp.id());
		}
		return chargeSessionDao.getIncompleteChargeSessions();
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public @Nullable AuthorizationInfo endChargingSession(ChargeSessionEndInfo info) {
		final @Nullable CentralChargePoint cp = chargePoint(info.getChargePointId());
		if ( cp == null ) {
			return null;
		}
		final ChargeSession sess = (info.getTransactionId() != null
				? chargeSessionDao.getIncompleteChargeSessionForTransaction(cp.id(),
						info.getTransactionId())
				: null);
		if ( sess == null ) {
			return null;
		}

		sess.setEndAuthId(info.getAuthorizationId());
		sess.setEnded(info.getTimestampEnd());
		sess.setEndReason(info.getReason());
		sess.setPosted(Instant.now());
		chargeSessionDao.save(sess);

		// generate reading from end meter value

		// @formatter:off
		SampledValue reading = SampledValue.builder()
				.withSessionId(sess.id())
				.withTimestamp(sess.getEnded())
				.withContext(ReadingContext.TransactionEnd)
				.withLocation(Location.Outlet)
				.withMeasurand(Measurand.EnergyActiveImportRegister)
				.withUnit(UnitOfMeasure.Wh)
				.withValue(String.valueOf(info.getMeterEnd()))
				.build();
		// @formatter:on

		// add all provided readings, plus our final TransactionEnd reading
		List<SampledValue> readings = new ArrayList<>();
		if ( info.getTransactionData() != null ) {
			for ( SampledValue v : info.getTransactionData() ) {
				readings.add(v);
			}
		}
		readings.add(reading);
		Map<UUID, ChargeSession> sessions = new HashMap<>(2);
		sessions.put(sess.getId(), sess);
		Map<ChargePointIdentity, CentralChargePoint> chargePoints = new HashMap<>(2);
		chargePoints.put(info.getChargePointId(), cp);
		addReadings(info.getChargePointId(), sess.getEvseId(), sess.getConnectorId(), readings, sessions,
				chargePoints, new HashMap<>(2));

		return new AuthorizationInfo(info.getAuthorizationId() != null ? info.getAuthorizationId() : "",
				AuthorizationStatus.Accepted, null, null);
	}

	/** Class to associate settings with datum. */
	private static class Datum extends GeneralNodeDatum {

		@Serial
		private static final long serialVersionUID = 7826346170884900517L;

		private final ChargePointSettings settings;

		private Datum(GeneralNodeDatumPK id, ChargePointSettings settings) {
			super(id);
			this.settings = settings;
		}

	}

	private @Nullable Datum datum(CentralChargePoint chargePoint,
			ChargePointSettings chargePointSettings, ChargeSession sess, SampledValue reading) {
		final String ident = nonnull(chargePoint.getInfo().getId(), "ChargePoint identifier");
		final String sourceId = sourceId(chargePointSettings, ident, sess != null ? sess.getEvseId() : 0,
				sess != null ? sess.getConnectorId() : 0, reading.getLocation());
		return datum(sourceId, chargePoint, chargePointSettings, sess, reading);
	}

	@SuppressWarnings("JavaDurationGetSecondsToToSeconds")
	private @Nullable Datum datum(String sourceId, CentralChargePoint chargePoint,
			ChargePointSettings chargePointSettings, @Nullable ChargeSession sess,
			SampledValue reading) {
		final Long nodeId = chargePoint.getNodeId();
		final DatumSamples samples = new DatumSamples();
		populateProperty(samples, reading.getMeasurand(), reading.getUnit(), reading.getPhase(),
				reading.getValue());
		if ( samples.isEmpty() ) {
			return null;
		}
		if ( sess != null ) {
			samples.putSampleValue(DatumProperty.AuthorizationToken.getClassification(),
					DatumProperty.AuthorizationToken.getPropertyName(), sess.getAuthId());
			// TODO - implement support for reservation ID
			//d.getSamples().putSampleValue(DatumProperty.ReservationId.getClassification(),
			//		DatumProperty.ReservationId.getPropertyName(), sess.getReservationId());
			samples.putSampleValue(DatumProperty.SessionId.getClassification(),
					DatumProperty.SessionId.getPropertyName(), sess.id().toString());
			samples.putSampleValue(DatumProperty.TransactionId.getClassification(),
					DatumProperty.TransactionId.getPropertyName(),
					String.valueOf(sess.getTransactionId()));
			if ( sess.getEnded() != null ) {
				samples.putSampleValue(DatumProperty.SessionEndDate.getClassification(),
						DatumProperty.SessionEndDate.getPropertyName(), sess.getEnded().toEpochMilli());
			}
			samples.putSampleValue(DatumProperty.SessionEndAuthorizationToken.getClassification(),
					DatumProperty.SessionEndAuthorizationToken.getPropertyName(), sess.getEndAuthId());
			if ( sess.getEndReason() != null ) {
				samples.putSampleValue(DatumProperty.SessionEndReason.getClassification(),
						DatumProperty.SessionEndReason.getPropertyName(),
						sess.getEndReason().toString());
			}
			if ( sess.getCreated() != null
					&& (sess.getEnded() != null || reading.getTimestamp() != null) ) {
				Duration dur = Duration.between(sess.getCreated(),
						sess.getEnded() != null ? sess.getEnded() : reading.getTimestamp());
				samples.putSampleValue(DatumProperty.SessionDuration.getClassification(),
						DatumProperty.SessionDuration.getPropertyName(), dur.getSeconds());
			}
		}
		Datum d = new Datum(new GeneralNodeDatumPK(nodeId,
				reading.getTimestamp() != null ? reading.getTimestamp() : Instant.now(), sourceId),
				chargePointSettings);
		d.setSamples(samples);
		return d;
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public Collection<SampledValue> getChargingSessionReadings(UUID sessionId) {
		return chargeSessionDao.findReadingsForSession(sessionId);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void addChargingSessionReadings(ChargePointIdentity chargePointId, @Nullable Integer evseId,
			@Nullable Integer connectorId, Iterable<SampledValue> readings) {
		addReadings(chargePointId, evseId, connectorId, readings, new HashMap<>(2), new HashMap<>(2),
				new HashMap<>(2));
	}

	// NOTE that the Map implementations passed here MUST support null key and values,
	// in order to support meter values not associated with a charge session
	private void addReadings(ChargePointIdentity chargePointId, @Nullable Integer evseId,
			@Nullable Integer connectorId, Iterable<SampledValue> readings,
			Map<UUID, ChargeSession> sessions, Map<ChargePointIdentity, CentralChargePoint> chargePoints,
			Map<Long, ChargePointSettings> settings) {
		if ( readings == null ) {
			return;
		}
		Map<UUID, Set<SampledValue>> currentReadings = new HashMap<>(2);
		List<SampledValue> sorted = StreamSupport.stream(readings.spliterator(), false).sorted()
				.toList();
		List<SampledValue> newReadings = new ArrayList<>();
		for ( SampledValue r : sorted ) {
			final UUID sessionId = r.getSessionId(); // may be null
			Set<SampledValue> current = currentReadings.get(sessionId);
			if ( current == null ) {
				if ( sessionId != null && !sessions.containsKey(sessionId) ) {
					sessions.put(sessionId, chargeSessionDao.get(sessionId));
				}
				current = (sessionId != null ? new HashSet<>(getChargingSessionReadings(sessionId))
						: new HashSet<>(4));
				currentReadings.put(sessionId, current);
			}
			if ( !current.contains(r) ) {
				newReadings.add(r);
			}
		}
		if ( !newReadings.isEmpty() ) {
			// readings may not have a session associated, but we can only persist session-related
			// readings so filter the non-session related readings out here
			List<SampledValue> sessionReadings = newReadings.stream()
					.filter(r -> r.getSessionId() != null).toList();
			if ( !sessionReadings.isEmpty() ) {
				chargeSessionDao.addReadings(sessionReadings);
			}

			// group readings by timestamp and source ID into Datum
			Map<String, Datum> datumBySourceId = new LinkedHashMap<>(4);
			for ( SampledValue reading : newReadings ) {
				CentralChargePoint cp = chargePoints.get(chargePointId);
				if ( cp == null ) {
					cp = (CentralChargePoint) chargePointDao.getForIdentity(chargePointId);
					if ( cp == null ) {
						throw new AuthorizationException(
								String.format("ChargePoint %s not available.", chargePointId),
								new AuthorizationInfo(chargePointId.getIdentifier(),
										AuthorizationStatus.Invalid));
					}
					chargePoints.put(chargePointId, cp);
				}
				final UUID sessionId = reading.getSessionId(); // may be null
				final ChargeSession s = sessions.get(sessionId);

				ChargePointSettings cps = settings.get(cp.getId());
				if ( cps == null ) {
					cps = settingsForChargePoint(cp.getUserId(), cp.id());
					settings.put(cp.getId(), cps);
				}
				final String cpIdent = nonnull(cp.getInfo().getId(), "ChargePoint identifier");
				final String sourceId = sourceId(cps, cpIdent,
						s != null ? s.getEvseId() : evseId != null ? evseId : 0,
						s != null ? s.getConnectorId() : connectorId != null ? connectorId : 0,
						reading.getLocation());
				Datum d = datumBySourceId.get(sourceId);
				if ( d == null || !d.getCreated().equals(reading.getTimestamp()) ) {
					if ( d != null ) {
						publishDatum(d);
						datumBySourceId.remove(sourceId);
					}

					d = datum(sourceId, cp, cps, s, reading);
					datumBySourceId.put(sourceId, d);
				} else {
					populateProperty(d.getSamples(), reading.getMeasurand(), reading.getUnit(),
							reading.getPhase(), reading.getValue());
				}
			}
			for ( Datum d : datumBySourceId.values() ) {
				publishDatum(d);
			}
		}
	}

	/**
	 * Resolve settings for a charge point.
	 *
	 * @param id
	 *        the charge point ID
	 * @return the settings, never {@code null}
	 */
	private ChargePointSettings settingsForChargePoint(Long userId, Long id) {
		ChargePointSettings cps = chargePointSettingsDao.resolveSettings(userId, id);
		if ( cps == null ) {
			// use default fallback
			cps = new ChargePointSettings(id, userId, Instant.now());
			cps.setSourceIdTemplate(sourceIdTemplate);
		}
		return cps;
	}

	/**
	 * Get the source ID template to use.
	 *
	 * @param chargePointSettings
	 *        the settings
	 * @return the template, never {@code null}
	 */
	private String sourceIdTemplate(ChargePointSettings chargePointSettings) {
		return chargePointSettings.getSourceIdTemplate() != null
				? chargePointSettings.getSourceIdTemplate()
				: sourceIdTemplate;
	}

	/**
	 * Resolve a datum source ID from configurable properties.
	 *
	 * @param chargePointSettings
	 *        the settings
	 * @param identifier
	 *        the charge point identifier
	 * @param evseId
	 *        the EVSE ID
	 * @param connectorId
	 *        the connector ID
	 * @param location
	 *        the location
	 * @return the source ID, never {@code null}
	 */
	private String sourceId(ChargePointSettings chargePointSettings, String identifier, int evseId,
			int connectorId, @Nullable Location location) {
		Map<String, Object> params = new HashMap<>(4);
		params.put("chargerIdentifier", identifier);
		params.put("chargePointId", chargePointSettings.getId());
		params.put("evseId", evseId);
		params.put("connectorId", connectorId);
		if ( location != null ) {
			params.put("location", location);
		}
		return UserSettings.removeEmptySourceIdSegments(
				nonnull(expandTemplateString(sourceIdTemplate(chargePointSettings), params),
						"Source ID template"));
	}

	private void populateProperty(DatumSamples samples, @Nullable Measurand measurand,
			@Nullable UnitOfMeasure unit, @Nullable Phase phase, @Nullable Object value) {
		if ( value == null ) {
			return;
		}
		BigDecimal num;
		if ( value instanceof Number n ) {
			num = nonnull(NumberUtils.bigDecimalForNumber(n), "Value");
		} else {
			try {
				num = new BigDecimal(value.toString());
			} catch ( NumberFormatException e ) {
				log.debug("Error parsing OCPP {} sampled value [{}]: {}", measurand, value,
						e.getMessage());
				return;
			}
		}
		num = normalizedUnit(num, unit);
		String propName = propertyName(measurand, phase);
		if ( propName != null ) {
			samples.putSampleValue(propertyType(measurand), propName, num);
		}
	}

	private BigDecimal normalizedUnit(BigDecimal num, @Nullable UnitOfMeasure unit) {
		if ( unit == null ) {
			return num;
		}
		return switch (unit) {
			case Fahrenheit -> {
				// convert to C
				BigDecimal celsius = num.subtract(new BigDecimal("32")).multiply(new BigDecimal("5"))
						.divide(new BigDecimal("9"), 6, RoundingMode.HALF_UP);
				if ( maxTemperatureScale >= 0 && celsius.scale() > maxTemperatureScale ) {
					celsius = celsius.setScale(maxTemperatureScale, RoundingMode.HALF_UP);
				}
				yield celsius;
			}

			case K -> {
				BigDecimal celsius = num.subtract(new BigDecimal("273.15"));
				if ( maxTemperatureScale >= 0 && celsius.scale() > maxTemperatureScale ) {
					celsius = celsius.setScale(maxTemperatureScale, RoundingMode.HALF_UP);
				}
				yield celsius;
			}

			case kVA, kvar, kvarh, kW, kWh -> num.movePointRight(3);

			default -> num;
		};
	}

	private DatumSamplesType propertyType(@Nullable Measurand measurand) {
		return switch (measurand) {
			case EnergyActiveExportRegister, EnergyActiveImportRegister, EnergyReactiveExportRegister, EnergyReactiveImportRegister, PowerReactiveExport, PowerReactiveImport -> DatumSamplesType.Accumulating;
			case null, default -> DatumSamplesType.Instantaneous;
		};
	}

	@SuppressWarnings("StatementSwitchToExpressionSwitch")
	private @Nullable String propertyName(@Nullable Measurand measurand, @Nullable Phase phase) {
		if ( phase == null || phase == Phase.Unknown ) {
			return propertyName(measurand);
		}
		String propName = propertyName(measurand);
		if ( propName == null ) {
			return null;
		}
		StringBuilder buf = new StringBuilder(propName);
		buf.append('_');
		switch (phase) {
			case N:
				buf.append('n');
				break;

			case L1:
			case L1N:
				buf.append('a');
				break;

			case L2:
			case L2N:
				buf.append('b');
				break;

			case L3:
			case L3N:
				buf.append('c');
				break;

			case L1L2:
				buf.append("ab");
				break;

			case L2L3:
				buf.append("bc");
				break;

			case L3L1:
				buf.append("ca");
				break;

			default:
				break;

		}
		return buf.toString();
	}

	private @Nullable String propertyName(@Nullable Measurand measurand) {
		return switch (measurand) {
			case CurrentExport -> AcEnergyDatum.CURRENT_KEY + REVERSE_ACCUMULATING_SUFFIX_KEY;
			case CurrentImport -> AcEnergyDatum.CURRENT_KEY;
			case CurrentOffered -> AcEnergyDatum.CURRENT_KEY + "Offered";
			case EnergyActiveExportInterval -> EnergyDatum.WATT_HOUR_READING_KEY + "Diff"
					+ REVERSE_ACCUMULATING_SUFFIX_KEY;
			case EnergyActiveExportRegister -> EnergyDatum.WATT_HOUR_READING_KEY
					+ REVERSE_ACCUMULATING_SUFFIX_KEY;
			case EnergyActiveImportInterval -> EnergyDatum.WATT_HOUR_READING_KEY + "Diff";
			case EnergyActiveImportRegister -> EnergyDatum.WATT_HOUR_READING_KEY;
			case EnergyReactiveExportInterval -> "reactiveEnergyDiff" + REVERSE_ACCUMULATING_SUFFIX_KEY;
			case EnergyReactiveExportRegister -> "reactiveEnergy" + REVERSE_ACCUMULATING_SUFFIX_KEY;
			case EnergyReactiveImportInterval -> "reactiveEnergyDiff";
			case EnergyReactiveImportRegister -> "reactiveEnergy";
			case Frequency -> AcEnergyDatum.FREQUENCY_KEY;
			case PowerActiveExport -> EnergyDatum.WATTS_KEY + REVERSE_ACCUMULATING_SUFFIX_KEY;
			case PowerActiveImport -> EnergyDatum.WATTS_KEY;
			case PowerFactor -> AcEnergyDatum.POWER_FACTOR_KEY;
			case PowerOffered -> EnergyDatum.WATTS_KEY + "Offered";
			case PowerReactiveExport -> AcEnergyDatum.REACTIVE_POWER_KEY
					+ REVERSE_ACCUMULATING_SUFFIX_KEY;
			case PowerReactiveImport -> AcEnergyDatum.REACTIVE_POWER_KEY;
			case RPM -> "rpm";
			case SoC -> "soc";
			case Temperature -> AtmosphericDatum.TEMPERATURE_KEY;
			case Voltage -> AcEnergyDatum.VOLTAGE_KEY;
			case null, default -> null;
		};
	}

	/**
	 * Get the SolarFlux publisher.
	 *
	 * @return the publisher, or {@code null}
	 */
	public final @Nullable DatumProcessor getFluxPublisher() {
		return fluxPublisher;
	}

	/**
	 * Set the SolarFlux publisher.
	 *
	 * @param fluxPublisher
	 *        the publisher to set
	 */
	public final void setFluxPublisher(@Nullable DatumProcessor fluxPublisher) {
		this.fluxPublisher = fluxPublisher;
	}

	/**
	 * Get the source ID template.
	 *
	 * @return the template; defaults to
	 *         {@link UserSettings#DEFAULT_SOURCE_ID_TEMPLATE}
	 */
	public final String getSourceIdTemplate() {
		return sourceIdTemplate;
	}

	/**
	 * Set the source ID template.
	 *
	 * <p>
	 * This template string allows for these parameters:
	 * </p>
	 *
	 * <ol>
	 * <li><code>{chargePointId}</code> - the Charge Point ID (number)</li>
	 * <li><code>{chargerIdentifier}</code> - the Charge Point info identifier
	 * (string)</li>
	 * <li><code>{connectorId}</code> - the connector ID (integer)</li>
	 * <li><code>{location}</code> - the location (string)</li>
	 * </ol>
	 *
	 * @param sourceIdTemplate
	 *        the template to set
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public final void setSourceIdTemplate(String sourceIdTemplate) {
		this.sourceIdTemplate = requireNonNullArgument(sourceIdTemplate, "sourceIdTemplate");
	}

	/**
	 * Get the maximum temperature decimal scale.
	 *
	 * @return the maximum scale; defaults to
	 *         {@link #DEFAULT_MAX_TEMPERATURE_SCALE}
	 */
	public final int getMaxTemperatureScale() {
		return maxTemperatureScale;
	}

	/**
	 * Set the maximum temperature decimal scale.
	 *
	 * <p>
	 * This sets the maximum number of decimal digits for normalized temperature
	 * values. Set to {@literal -1} for no maximum.
	 * </p>
	 *
	 * @param maxTemperatureScale
	 *        the maximum scale to set
	 */
	public final void setMaxTemperatureScale(int maxTemperatureScale) {
		this.maxTemperatureScale = maxTemperatureScale;
	}

	/**
	 * Get the task scheduler.
	 *
	 * @return the task scheduler
	 */
	public final @Nullable TaskScheduler getTaskScheduler() {
		return taskScheduler;
	}

	/**
	 * Set the task scheduler.
	 *
	 * @param taskScheduler
	 *        the task scheduler to set
	 */
	public final void setTaskScheduler(@Nullable TaskScheduler taskScheduler) {
		this.taskScheduler = taskScheduler;
	}

	/**
	 * Get the number of hours after which posted charge sessions may be purged
	 * (deleted).
	 *
	 * @return the posted charge sessions expiration time, in hours
	 */
	public final int getPurgePostedChargeSessionsExpirationHours() {
		return purgePostedTask.getExpirationHours();
	}

	/**
	 * Set the number of hours after which posted charge sessions may be purged
	 * (deleted).
	 *
	 * @param hours
	 *        posted charge sessions expiration time, in hours
	 */
	public final void setPurgePostedChargeSessionsExpirationHours(int hours) {
		purgePostedTask.setExpirationHours(hours);
	}

}
