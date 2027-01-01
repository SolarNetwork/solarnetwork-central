/* ==================================================================
 * ExternalSystemJobsTests.java - 1/01/2027 2:00:00 pm
 *
 * Copyright 2027 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.oscp.jobs.test;

import static net.solarnetwork.central.domain.UserLongCompositePK.unassignedEntityIdKey;
import static net.solarnetwork.central.oscp.domain.MeasurementPeriod.FiveMinute;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static org.assertj.core.api.BDDAssertions.then;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.oscp.dao.ExternalSystemConfigurationDao;
import net.solarnetwork.central.oscp.dao.MeasurementDao;
import net.solarnetwork.central.oscp.dao.jdbc.JdbcAssetConfigurationDao;
import net.solarnetwork.central.oscp.dao.jdbc.JdbcCapacityGroupConfigurationDao;
import net.solarnetwork.central.oscp.dao.jdbc.JdbcCapacityOptimizerConfigurationDao;
import net.solarnetwork.central.oscp.dao.jdbc.JdbcCapacityProviderConfigurationDao;
import net.solarnetwork.central.oscp.dao.jdbc.JdbcFlexibilityProviderDao;
import net.solarnetwork.central.oscp.dao.jdbc.test.OscpJdbcTestUtils;
import net.solarnetwork.central.oscp.domain.AssetConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityGroupConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityOptimizerConfiguration;
import net.solarnetwork.central.oscp.domain.CapacityProviderConfiguration;
import net.solarnetwork.central.oscp.domain.EnergyDirection;
import net.solarnetwork.central.oscp.domain.EnergyType;
import net.solarnetwork.central.oscp.domain.Measurement;
import net.solarnetwork.central.oscp.domain.MeasurementStyle;
import net.solarnetwork.central.oscp.domain.MeasurementUnit;
import net.solarnetwork.central.oscp.domain.OscpRole;
import net.solarnetwork.central.oscp.domain.Phase;
import net.solarnetwork.central.oscp.domain.RegistrationStatus;
import net.solarnetwork.central.oscp.domain.SystemSettings;
import net.solarnetwork.central.oscp.http.ExternalSystemClient;
import net.solarnetwork.central.oscp.jobs.CapacityGroupMeasurementJob;
import net.solarnetwork.central.oscp.jobs.HeartbeatJob;
import net.solarnetwork.central.test.AbstractJUnit5JdbcDaoTestSupport;

/**
 * Test cases for the {@link CapacityGroupMeasurementJob} and
 * {@link HeartbeatJob} classes with a database, for systems of different
 * accounts of which some fail.
 *
 * @author matt
 * @version 1.0
 */
public class ExternalSystemJobsTests extends AbstractJUnit5JdbcDaoTestSupport {

	private static final String FAILING = "failing";

	private static final int HEARTBEAT_SECS = 60;

	private JdbcFlexibilityProviderDao flexibilityProviderDao;
	private JdbcCapacityProviderConfigurationDao capacityProviderDao;
	private JdbcCapacityOptimizerConfigurationDao capacityOptimizerDao;
	private JdbcCapacityGroupConfigurationDao capacityGroupDao;
	private JdbcAssetConfigurationDao assetDao;

	/** The time that the database uses in this test. */
	private Instant now;

	/** The names of the systems that something was sent to, in order. */
	private List<String> systems;

	/** A client that can not reach systems with the name {@code FAILING}. */
	private ExternalSystemClient client;

	@BeforeEach
	public void setup() {
		flexibilityProviderDao = new JdbcFlexibilityProviderDao(jdbcTemplate);
		capacityProviderDao = new JdbcCapacityProviderConfigurationDao(jdbcTemplate);
		capacityOptimizerDao = new JdbcCapacityOptimizerConfigurationDao(jdbcTemplate);
		capacityGroupDao = new JdbcCapacityGroupConfigurationDao(jdbcTemplate);
		assetDao = new JdbcAssetConfigurationDao(jdbcTemplate);
		now = jdbcTemplate.queryForObject("SELECT CURRENT_TIMESTAMP", Timestamp.class).toInstant();
		systems = new ArrayList<>();
		client = (ctx, _, _, _) -> {
			systems.add(ctx.config().getName());
			if ( FAILING.equals(ctx.config().getName()) ) {
				throw new RuntimeException("Not available");
			}
		};
	}

	private ExternalSystemConfigurationDao<?> dao(OscpRole role) {
		return (role == OscpRole.CapacityProvider ? capacityProviderDao : capacityOptimizerDao);
	}

	/**
	 * Create an account with a provider, optimizer, group, and asset.
	 *
	 * @param role
	 *        the role of the systems to test
	 * @param name
	 *        the name of the systems
	 * @return the group
	 */
	private CapacityGroupConfiguration createSystem(OscpRole role, String name) {
		final Long userId = randomLong();
		setupTestUser(userId);
		final Long fpId = flexibilityProviderDao
				.idForToken(flexibilityProviderDao.createAuthToken(unassignedEntityIdKey(userId)), false)
				.getEntityId();
		final SystemSettings settings = new SystemSettings(HEARTBEAT_SECS,
				EnumSet.of(MeasurementStyle.Continuous));

		final CapacityProviderConfiguration cp = OscpJdbcTestUtils.newCapacityProviderConf(userId, fpId,
				now);
		cp.setName(name);
		cp.setEnabled(true);
		cp.setRegistrationStatus(RegistrationStatus.Registered);
		final UserLongCompositePK cpId = capacityProviderDao.create(userId, cp);
		capacityProviderDao.saveSettings(cpId, settings);

		final CapacityOptimizerConfiguration co = OscpJdbcTestUtils.newCapacityOptimizerConf(userId,
				fpId, now);
		co.setName(name);
		co.setEnabled(true);
		co.setRegistrationStatus(RegistrationStatus.Registered);
		final UserLongCompositePK coId = capacityOptimizerDao.create(userId, co);
		capacityOptimizerDao.saveSettings(coId, settings);

		final CapacityGroupConfiguration group = OscpJdbcTestUtils.newCapacityGroupConfiguration(userId,
				cpId.getEntityId(), coId.getEntityId(), now);
		group.setCapacityProviderMeasurementPeriod(FiveMinute);
		group.setCapacityOptimizerMeasurementPeriod(FiveMinute);
		final UserLongCompositePK groupId = capacityGroupDao.create(userId, group);
		assetDao.create(userId,
				OscpJdbcTestUtils.newAssetConfiguration(userId, now, groupId.getEntityId(), role));
		return capacityGroupDao.get(groupId);
	}

	/**
	 * Create an account with the date of the last measurement, and the date
	 * from which the next one can be tried.
	 */
	private CapacityGroupConfiguration createSystemWithMeasurement(OscpRole role, String name,
			@Nullable Instant date, Instant nextDate) {
		final CapacityGroupConfiguration group = createSystem(role, name);
		jdbcTemplate.update(
				"UPDATE solaroscp.oscp_cg_%s_meas SET meas_at = ?, next_at = ? WHERE cg_id = ?"
						.formatted(role.getAlias()),
				date != null ? Timestamp.from(date) : null, Timestamp.from(nextDate),
				group.getEntityId());
		return group;
	}

	/**
	 * Create an account with the date of the last heartbeat, and the date from
	 * which the next one can be tried.
	 */
	private CapacityGroupConfiguration createSystemWithHeartbeat(OscpRole role, String name,
			@Nullable Instant date, Instant nextDate) {
		final CapacityGroupConfiguration group = createSystem(role, name);
		jdbcTemplate.update(
				"UPDATE solaroscp.oscp_%s_heartbeat SET heartbeat_at = ?, next_at = ? WHERE id = ?"
						.formatted(role.getAlias()),
				date != null ? Timestamp.from(date) : null, Timestamp.from(nextDate),
				systemId(role, group).getEntityId());
		return group;
	}

	private UserLongCompositePK systemId(OscpRole role, CapacityGroupConfiguration group) {
		return new UserLongCompositePK(group.getUserId(),
				role == OscpRole.CapacityProvider ? group.getCapacityProviderId()
						: group.getCapacityOptimizerId());
	}

	private @Nullable Instant measurementDate(OscpRole role, CapacityGroupConfiguration group,
			String column) {
		final Timestamp ts = jdbcTemplate
				.queryForObject("SELECT %s FROM solaroscp.oscp_cg_%s_meas WHERE cg_id = ?"
						.formatted(column, role.getAlias()), Timestamp.class, group.getEntityId());
		return (ts != null ? ts.toInstant() : null);
	}

	private @Nullable Instant heartbeatDate(OscpRole role, CapacityGroupConfiguration group,
			String column) {
		final Timestamp ts = jdbcTemplate.queryForObject(
				"SELECT %s FROM solaroscp.oscp_%s_heartbeat WHERE id = ?".formatted(column,
						role.getAlias()),
				Timestamp.class, systemId(role, group).getEntityId());
		return (ts != null ? ts.toInstant() : null);
	}

	private CapacityGroupMeasurementJob measurementJob(OscpRole role, MeasurementDao measurementDao) {
		return new CapacityGroupMeasurementJob(role, dao(role), capacityGroupDao, assetDao,
				measurementDao, client);
	}

	@ParameterizedTest
	@EnumSource(names = { "CapacityProvider", "CapacityOptimizer" })
	public void measurements_systemFails(OscpRole role) {
		// GIVEN
		final Instant date = FiveMinute.previousPeriodStart(now);
		final var failing = createSystemWithMeasurement(role, FAILING, date, now.minusSeconds(3));
		createSystemWithMeasurement(role, "a", date, now.minusSeconds(2));
		final var b = createSystemWithMeasurement(role, "b", date, now.minusSeconds(1));
		final CapacityGroupMeasurementJob job = measurementJob(role, (_, _) -> List.of());

		// WHEN
		job.run();

		// THEN
		// @formatter:off
		then(systems)
			.as("Failing system tried once, and all others processed after it")
			.containsExactly(FAILING, "a", "b")
			;
		then(measurementDate(role, failing, "meas_at"))
			.as("Failing system can catch up later")
			.isEqualTo(date)
			;
		then(measurementDate(role, failing, "next_at"))
			.as("Failing system postponed")
			.isAfterOrEqualTo(now.plusSeconds(60))
			;
		then(measurementDate(role, b, "meas_at"))
			.as("Other system is up to date")
			.isEqualTo(FiveMinute.periodStart(now))
			;
		then(measurementDate(role, b, "next_at"))
			.as("Other system is next at the end of the current period")
			.isEqualTo(FiveMinute.periodStart(now).plusSeconds(300))
			;
		// @formatter:on

		// WHEN
		systems.clear();
		job.run();

		// THEN
		then(systems).as("Nothing to do in next run").isEmpty();
	}

	/** An energy measurement can not have watts as unit. */
	@ParameterizedTest
	@EnumSource(names = { "CapacityProvider", "CapacityOptimizer" })
	public void measurements_measurementFails(OscpRole role) {
		// GIVEN
		final Instant date = FiveMinute.previousPeriodStart(now);
		final var watts = createSystemWithMeasurement(role, "watts", date, now.minusSeconds(2));
		createSystemWithMeasurement(role, "a", date, now.minusSeconds(1));

		// WHEN
		measurementJob(role,
				(asset, criteria) -> List.of(Measurement.energyMeasurement(BigDecimal.ONE, Phase.All,
						asset.getUserId().equals(watts.getUserId()) ? MeasurementUnit.W
								: MeasurementUnit.Wh,
						criteria.getEndDate(), EnergyType.Total, EnergyDirection.Import,
						criteria.getStartDate()))).run();

		// THEN
		// @formatter:off
		then(systems)
			.as("Other system processed")
			.containsExactly("a")
			;
		then(measurementDate(role, watts, "meas_at"))
			.as("Group with wrong unit not processed")
			.isEqualTo(date)
			;
		then(measurementDate(role, watts, "next_at"))
			.as("Group with wrong unit postponed")
			.isAfterOrEqualTo(now.plusSeconds(60))
			;
		// @formatter:on
	}

	/** A system that has to catch up takes turns with the others. */
	@ParameterizedTest
	@EnumSource(names = { "CapacityProvider", "CapacityOptimizer" })
	public void measurements_catchUp(OscpRole role) {
		// GIVEN
		final Instant date = FiveMinute.previousPeriodStart(now);
		createSystemWithMeasurement(role, "late", date.minusSeconds(600), now.minusSeconds(600));
		createSystemWithMeasurement(role, "a", date, now.minusSeconds(1));
		createSystemWithMeasurement(role, "new", null, now.minusSeconds(2));

		// WHEN
		measurementJob(role, (_, _) -> List.of()).run();

		// THEN
		// @formatter:off
		then(systems)
			.as("Oldest date first, and late system goes behind others that are due after each period")
			.containsExactly("late", "new", "a", "late", "late")
			;
		// @formatter:on
	}

	private void setEnabled(String table, Long id, boolean enabled) {
		jdbcTemplate.update("UPDATE solaroscp.%s SET enabled = ? WHERE id = ?".formatted(table), enabled,
				id);
	}

	/**
	 * A group is only measured if it is enabled, and has an enabled asset for
	 * the type of system.
	 */
	@ParameterizedTest
	@EnumSource(names = { "CapacityProvider", "CapacityOptimizer" })
	public void measurements_notEnabled(OscpRole role) {
		// GIVEN
		final Instant date = FiveMinute.previousPeriodStart(now);
		final var group = createSystemWithMeasurement(role, "group", date, now.minusSeconds(3));
		setEnabled("oscp_cg_conf", group.getEntityId(), false);
		final var asset = createSystemWithMeasurement(role, "asset", date, now.minusSeconds(2));
		final Long assetId = assetDao.findAll(asset.getUserId(), null).iterator().next().getEntityId();
		setEnabled("oscp_asset_conf", assetId, false);
		// an asset for the other type of system does not count
		assetDao.create(asset.getUserId(),
				OscpJdbcTestUtils.newAssetConfiguration(asset.getUserId(), now, asset.getEntityId(),
						role == OscpRole.CapacityProvider ? OscpRole.CapacityOptimizer
								: OscpRole.CapacityProvider));
		createSystemWithMeasurement(role, "enabled", date, now.minusSeconds(1));
		final CapacityGroupMeasurementJob job = measurementJob(role, (_, _) -> List.of());

		// WHEN
		job.run();

		// THEN
		// @formatter:off
		then(systems)
			.as("Only the group that is enabled, and has an enabled asset, is measured")
			.containsExactly("enabled")
			;
		for ( CapacityGroupConfiguration g : List.of(group, asset) ) {
			then(measurementDate(role, g, "meas_at"))
				.as("Date not changed")
				.isEqualTo(date)
				;
		}
		// @formatter:on

		// WHEN
		systems.clear();
		setEnabled("oscp_cg_conf", group.getEntityId(), true);
		setEnabled("oscp_asset_conf", assetId, true);
		job.run();

		// THEN
		then(systems).as("Measured once enabled").containsExactly("group", "asset");
	}

	@ParameterizedTest
	@EnumSource(names = { "CapacityProvider", "CapacityOptimizer" })
	public void measurements_assetNotEnabled(OscpRole role) {
		// GIVEN
		final var group = createSystemWithMeasurement(role, "a", FiveMinute.previousPeriodStart(now),
				now.minusSeconds(1));
		final Long assetId = assetDao.findAll(group.getUserId(), null).iterator().next().getEntityId();
		final AssetConfiguration disabled = OscpJdbcTestUtils.newAssetConfiguration(group.getUserId(),
				now, group.getEntityId(), role);
		disabled.setEnabled(false);
		assetDao.create(group.getUserId(), disabled);

		// WHEN
		final List<Long> measured = new ArrayList<>();
		measurementJob(role, (a, _) -> {
			measured.add(a.getEntityId());
			return List.of();
		}).run();

		// THEN
		// @formatter:off
		then(systems)
			.as("Measurements of the group sent")
			.containsExactly("a")
			;
		then(measured)
			.as("Asset that is not enabled is left out")
			.containsExactly(assetId)
			;
		// @formatter:on
	}

	/** Both the date of the next try and the period count. */
	@ParameterizedTest
	@EnumSource(names = { "CapacityProvider", "CapacityOptimizer" })
	public void measurements_notDue(OscpRole role) {
		// GIVEN
		createSystemWithMeasurement(role, "period", FiveMinute.periodStart(now), now.minusSeconds(3600));
		createSystemWithMeasurement(role, "postponed", FiveMinute.previousPeriodStart(now),
				now.plusSeconds(1));

		// WHEN
		measurementJob(role, (_, _) -> List.of()).run();

		// THEN
		then(systems).as("Nothing to do").isEmpty();
	}

	@ParameterizedTest
	@EnumSource(names = { "CapacityProvider", "CapacityOptimizer" })
	public void heartbeats_systemFails(OscpRole role) {
		// GIVEN
		final var failing = createSystemWithHeartbeat(role, FAILING, now.minusSeconds(65),
				now.minusSeconds(5));
		final var a = createSystemWithHeartbeat(role, "a", now.minusSeconds(64), now.minusSeconds(4));
		createSystemWithHeartbeat(role, "new", null, now.minusSeconds(3));
		createSystemWithHeartbeat(role, "not due", now.minusSeconds(1), now.minusSeconds(6));
		createSystemWithHeartbeat(role, "postponed", now.minusSeconds(3600), now.plusSeconds(1));
		final HeartbeatJob job = new HeartbeatJob(role, dao(role), client);

		// WHEN
		job.run();

		// THEN
		// @formatter:off
		then(systems)
			.as("Failing system tried once, and all others processed after it")
			.containsExactly(FAILING, "a", "new")
			;
		then(heartbeatDate(role, failing, "next_at"))
			.as("Failing system postponed")
			.isEqualTo(now.plusSeconds(60))
			;
		then(heartbeatDate(role, a, "next_at"))
			.as("Next heartbeat after the time the system asked for")
			.isEqualTo(heartbeatDate(role, a, "heartbeat_at").plusSeconds(HEARTBEAT_SECS))
			;
		// @formatter:on
	}

	/**
	 * The longer something is overdue, the longer the next try is postponed.
	 */
	@ParameterizedTest
	@CsvSource({ "1,60", "120,120", "599,599", "601,600", "86400,600" })
	public void retryDelay(long secondsOverdue, long expectedDelay) {
		// GIVEN
		final OscpRole role = OscpRole.CapacityProvider;
		final var measurement = createSystemWithMeasurement(role, FAILING,
				now.minusSeconds(300 + secondsOverdue), now);
		final var newMeasurement = createSystemWithMeasurement(role, FAILING, null, now);
		final var heartbeat = createSystemWithHeartbeat(role, FAILING,
				now.minusSeconds(HEARTBEAT_SECS + secondsOverdue), now);
		final var newHeartbeat = createSystemWithHeartbeat(role, FAILING, null, now);
		for ( String table : List.of("oscp_cg_cp_meas", "oscp_cp_heartbeat") ) {
			jdbcTemplate.update("UPDATE solaroscp." + table + " SET created = ?",
					Timestamp.from(now.minusSeconds(secondsOverdue)));
		}

		// WHEN
		measurementJob(role, (_, _) -> List.of()).run();
		new HeartbeatJob(role, dao(role), client).run();

		// THEN
		// @formatter:off
		final Instant expected = now.plusSeconds(expectedDelay);
		then(measurementDate(role, measurement, "next_at"))
			.as("Measurement postponed")
			.isEqualTo(expected)
			;
		then(measurementDate(role, newMeasurement, "next_at"))
			.as("First measurement postponed, based on the creation date")
			.isEqualTo(expected)
			;
		then(heartbeatDate(role, heartbeat, "next_at"))
			.as("Heartbeat postponed")
			.isEqualTo(expected)
			;
		then(heartbeatDate(role, newHeartbeat, "next_at"))
			.as("First heartbeat postponed, based on the creation date")
			.isEqualTo(expected)
			;
		// @formatter:on
	}

	/**
	 * Failures count as iterations, so the number of them in a run is limited.
	 */
	@Test
	public void maximumIterations() {
		// GIVEN
		for ( int i = 0; i < 3; i++ ) {
			createSystemWithHeartbeat(OscpRole.CapacityProvider, FAILING, null, now);
		}
		final HeartbeatJob job = new HeartbeatJob(OscpRole.CapacityProvider, capacityProviderDao,
				client);
		job.setMaximumIterations(2);

		// WHEN
		job.run();

		// THEN
		then(systems).as("Stopped after maximum iterations").hasSize(2);
	}

	/**
	 * A change can fix what failed, or shorten a period, so there is a new try
	 * soon after it.
	 */
	@Test
	public void saveMakesNextTry() {
		// GIVEN
		final Instant later = now.plusSeconds(3600);
		final var group = createSystem(OscpRole.CapacityProvider, "a");
		final var otherGroup = createSystem(OscpRole.CapacityProvider, "b");
		final Runnable postpone = () -> {
			for ( String table : List.of("cg_cp_meas", "cg_co_meas", "cp_heartbeat", "co_heartbeat") ) {
				jdbcTemplate.update("UPDATE solaroscp.oscp_" + table + " SET next_at = ?",
						Timestamp.from(later));
			}
		};
		final Function<CapacityGroupConfiguration, List<Instant>> nextDates = g -> List.of(
				measurementDate(OscpRole.CapacityProvider, g, "next_at"),
				measurementDate(OscpRole.CapacityOptimizer, g, "next_at"),
				heartbeatDate(OscpRole.CapacityProvider, g, "next_at"),
				heartbeatDate(OscpRole.CapacityOptimizer, g, "next_at"));

		// WHEN
		postpone.run();
		capacityGroupDao.save(group);
		final List<Instant> afterGroup = nextDates.apply(group);

		postpone.run();
		capacityProviderDao.save(capacityProviderDao.get(systemId(OscpRole.CapacityProvider, group)));
		final List<Instant> afterProvider = nextDates.apply(group);

		postpone.run();
		capacityOptimizerDao.save(capacityOptimizerDao.get(systemId(OscpRole.CapacityOptimizer, group)));
		final List<Instant> afterOptimizer = nextDates.apply(group);

		postpone.run();
		capacityOptimizerDao.saveSettings(systemId(OscpRole.CapacityOptimizer, group),
				new SystemSettings(30, null));
		final List<Instant> afterSettings = nextDates.apply(group);

		// THEN
		// @formatter:off
		then(afterGroup)
			.as("Both measurements of the group")
			.containsExactly(now, now, later, later)
			;
		then(afterProvider)
			.as("Measurement and heartbeat of the provider")
			.containsExactly(now, later, now, later)
			;
		then(afterOptimizer)
			.as("Measurement and heartbeat of the optimizer")
			.containsExactly(later, now, later, now)
			;
		then(afterSettings)
			.as("Heartbeat of the optimizer, whose frequency is one of the settings")
			.containsExactly(later, later, later, now)
			;
		then(nextDates.apply(otherGroup))
			.as("Other account not changed")
			.containsOnly(later)
			;
		// @formatter:on
	}

}
