/* ==================================================================
 * JdbcCloudDatumStreamRakeTaskDaoTests.java - 21/09/2025 6:38:58 am
 *
 * Copyright 2025 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.c2c.dao.jdbc.test;

import static java.util.stream.Collectors.toSet;
import static net.solarnetwork.central.c2c.biz.CloudDatumStreamService.SOURCE_ID_MAP_SETTING;
import static net.solarnetwork.central.c2c.dao.jdbc.test.CinJdbcTestUtils.allCloudDatumStreamRakeTaskEntityData;
import static net.solarnetwork.central.c2c.dao.jdbc.test.CinJdbcTestUtils.newCloudDatumStreamRakeTaskEntity;
import static net.solarnetwork.central.domain.UserLongCompositePK.unassignedEntityIdKey;
import static net.solarnetwork.central.test.CommonDbTestUtils.MS_CLOCK;
import static net.solarnetwork.central.test.CommonTestUtils.RNG;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomSourceId;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.within;
import static org.assertj.core.api.InstanceOfAssertFactories.list;
import static org.assertj.core.api.InstanceOfAssertFactories.map;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import net.solarnetwork.central.c2c.dao.BasicFilter;
import net.solarnetwork.central.c2c.dao.jdbc.JdbcCloudDatumStreamConfigurationDao;
import net.solarnetwork.central.c2c.dao.jdbc.JdbcCloudDatumStreamMappingConfigurationDao;
import net.solarnetwork.central.c2c.dao.jdbc.JdbcCloudDatumStreamRakeTaskDao;
import net.solarnetwork.central.c2c.dao.jdbc.JdbcCloudIntegrationConfigurationDao;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamMappingConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamRakeTaskEntity;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.common.dao.jdbc.sql.CommonJdbcUtils;
import net.solarnetwork.central.domain.BasicClaimableJobState;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.test.AbstractJUnit5JdbcDaoTestSupport;
import net.solarnetwork.central.test.CommonDbTestUtils;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.dao.Entity;
import net.solarnetwork.domain.datum.ObjectDatumKind;

/**
 * Test cases for the {@link JdbcCloudDatumStreamRakeTaskDao} class.
 *
 * @author matt
 * @version 1.2
 */
public class JdbcCloudDatumStreamRakeTaskDaoTests extends AbstractJUnit5JdbcDaoTestSupport {

	private JdbcCloudIntegrationConfigurationDao integrationDao;
	private JdbcCloudDatumStreamConfigurationDao datumStreamDao;
	private JdbcCloudDatumStreamMappingConfigurationDao datumStreamMappingDao;
	private JdbcCloudDatumStreamRakeTaskDao dao;
	private Long userId;

	private CloudDatumStreamMappingConfiguration lastMapping;
	private CloudDatumStreamRakeTaskEntity last;

	@BeforeEach
	public void setup() {
		dao = new JdbcCloudDatumStreamRakeTaskDao(jdbcTemplate);
		userId = CommonDbTestUtils.insertUser(jdbcTemplate);
		integrationDao = new JdbcCloudIntegrationConfigurationDao(jdbcTemplate);
		datumStreamDao = new JdbcCloudDatumStreamConfigurationDao(jdbcTemplate);
		datumStreamMappingDao = new JdbcCloudDatumStreamMappingConfigurationDao(jdbcTemplate);
	}

	private CloudIntegrationConfiguration createIntegration(Long userId, Map<String, Object> props) {
		CloudIntegrationConfiguration conf = CinJdbcTestUtils.newCloudIntegrationConfiguration(userId,
				randomString(), randomString(), props);
		CloudIntegrationConfiguration entity = integrationDao.get(integrationDao.save(conf));
		return entity;
	}

	@FunctionalInterface
	public static interface DatumStreamPopulatorCallback {

		void populate(CloudDatumStreamConfiguration conf);

	}

	private CloudDatumStreamConfiguration createDatumStream(Long userId, Long datumStreamMappingId,
			Map<String, Object> props) {
		return createDatumStream(userId, datumStreamMappingId, props, null);
	}

	private CloudDatumStreamConfiguration createDatumStream(Long userId, Long datumStreamMappingId,
			Map<String, Object> props, DatumStreamPopulatorCallback callback) {
		CloudDatumStreamConfiguration conf = CinJdbcTestUtils.newCloudDatumStreamConfiguration(userId,
				datumStreamMappingId, randomString(), ObjectDatumKind.Node, randomLong(), randomString(),
				randomString(), randomString(), props);
		if ( callback != null ) {
			callback.populate(conf);
		}
		CloudDatumStreamConfiguration entity = datumStreamDao.get(datumStreamDao.save(conf));
		return entity;
	}

	private CloudDatumStreamMappingConfiguration createDatumStreamMapping(Long userId,
			Long integrationId, Map<String, Object> props) {
		CloudDatumStreamMappingConfiguration conf = CinJdbcTestUtils
				.newCloudDatumStreamMappingConfiguration(userId, integrationId, randomString(), props);
		CloudDatumStreamMappingConfiguration entity = datumStreamMappingDao
				.get(datumStreamMappingDao.save(conf));
		lastMapping = entity;
		return entity;
	}

	@Test
	public void entityKey() {
		UserLongCompositePK id = new UserLongCompositePK(randomLong(), randomLong());
		CloudDatumStreamRakeTaskEntity result = dao.entityKey(id);

		// @formatter:off
		then(result)
			.as("Entity for key returned")
			.isNotNull()
			.as("ID of entity from provided value")
			.returns(id, Entity::getId)
			;
		// @formatter:on
	}

	@Test
	public void insert() {
		// GIVEN
		final CloudIntegrationConfiguration integration = createIntegration(userId, null);
		CloudDatumStreamMappingConfiguration mapping = createDatumStreamMapping(userId,
				integration.getConfigId(), null);
		final CloudDatumStreamConfiguration datumStream = createDatumStream(userId,
				mapping.getConfigId(), null);

		Map<String, Object> props = Map.of("foo", "bar");
		// @formatter:off
		CloudDatumStreamRakeTaskEntity conf = newCloudDatumStreamRakeTaskEntity(userId,
				datumStream.getConfigId(),
				BasicClaimableJobState.Queued,
				MS_CLOCK.instant().truncatedTo(ChronoUnit.SECONDS).minus(1L, ChronoUnit.DAYS),
				Period.ofDays(1),
				randomString(),
				props)
				;
		// @formatter:on

		// WHEN
		UserLongCompositePK result = dao.create(userId, conf);

		// THEN

		// @formatter:off
		then(result).as("Primary key")
			.isNotNull()
			.as("User ID as provided")
			.returns(userId, UserLongCompositePK::getUserId)
			.extracting(UserLongCompositePK::getEntityId)
			.as("Config ID generated")
			.isNotNull()
			;

		List<Map<String, Object>> data = allCloudDatumStreamRakeTaskEntityData(jdbcTemplate);
		then(data).as("Table has 1 row").hasSize(1).asInstanceOf(list(Map.class))
			.element(0, map(String.class, Object.class))
			.as("Row user ID")
			.containsEntry("user_id", userId)
			.as("Row datum stream ID generated")
			.containsKey("ds_id")
			.as("No creation date")
			.doesNotContainKey("created")
			.as("No modification date")
			.doesNotContainKey("modified")
			.as("Row status")
			.containsEntry("status", conf.getState().keyValue())
			.as("Row execution date")
			.containsEntry("exec_at", Timestamp.from(conf.getExecuteAt()))
			.as("Row offset")
			.hasEntrySatisfying("start_offset", o -> {
				then(CommonJdbcUtils.getIntervalPeriod(o))
					.as("Row start_offset")
					.isEqualTo(conf.getOffset())
					;
			})
			.as("Row message")
			.containsEntry("message", conf.getMessage())
			.as("Row service properties")
			.hasEntrySatisfying("sprops", o -> {
				then(JsonUtils.getStringMap(o.toString()))
					.as("Row service props")
					.isEqualTo(props)
					;
			})
			;
		// @formatter:on
		last = conf.copyWithId(result);
	}

	@Test
	public void get() {
		// GIVEN
		insert();

		// WHEN
		CloudDatumStreamRakeTaskEntity result = dao.get(last.getId());

		// THEN
		then(result).as("Retrieved entity matches source").isEqualTo(last);
	}

	@Test
	public void findFiltered_forUser() throws Exception {
		final int userCount = 2;
		final int integrationCount = 2;
		final int streamCount = 2;
		final List<CloudDatumStreamRakeTaskEntity> confs = new ArrayList<>(
				userCount * integrationCount * streamCount);

		for ( int u = 0; u < userCount; u++ ) {
			final Long userId = CommonDbTestUtils.insertUser(jdbcTemplate);
			for ( int g = 0; g < integrationCount; g++ ) {
				final Long integrationId = createIntegration(userId, Map.of("foo", "bar")).getConfigId();
				for ( int s = 0; s < streamCount; s++ ) {
					final Long mappingId = createDatumStreamMapping(userId, integrationId, null)
							.getConfigId();
					final Long streamId = createDatumStream(userId, mappingId, Map.of("bim", "bam"))
							.getConfigId();
					// @formatter:off
					CloudDatumStreamRakeTaskEntity entity = newCloudDatumStreamRakeTaskEntity(
							userId,
							streamId,
							BasicClaimableJobState.Queued,
							MS_CLOCK.instant(),
							Period.ofDays(1),
							randomString(),
							null
							);
					// @formatter:on
					var pk = dao.save(entity);
					confs.add(dao.get(pk));
				}
			}
		}

		// WHEN
		final CloudDatumStreamRakeTaskEntity randomConf = confs.get(RNG.nextInt(confs.size()));
		final BasicFilter filter = new BasicFilter();
		filter.setUserId(randomConf.getUserId());
		var results = dao.findFiltered(filter);

		// THEN
		CloudDatumStreamRakeTaskEntity[] expected = confs.stream()
				.filter(e -> randomConf.getUserId().equals(e.getUserId()))
				.toArray(CloudDatumStreamRakeTaskEntity[]::new);
		then(results).as("Results for single user returned").containsExactly(expected);
	}

	@Test
	public void findFiltered_forUserAndState() throws Exception {
		final int userCount = 2;
		final int integrationCount = 2;
		final int streamCount = 10;
		final List<CloudDatumStreamRakeTaskEntity> confs = new ArrayList<>(
				userCount * integrationCount * streamCount);

		for ( int u = 0; u < userCount; u++ ) {
			final Long userId = CommonDbTestUtils.insertUser(jdbcTemplate);
			for ( int g = 0; g < integrationCount; g++ ) {
				final Long integrationId = createIntegration(userId, Map.of("foo", "bar")).getConfigId();
				for ( int s = 0; s < streamCount; s++ ) {
					final Long mappingId = createDatumStreamMapping(userId, integrationId, null)
							.getConfigId();
					final Long streamId = createDatumStream(userId, mappingId, Map.of("bim", "bam"))
							.getConfigId();
					// @formatter:off
					CloudDatumStreamRakeTaskEntity entity = newCloudDatumStreamRakeTaskEntity(
							userId,
							streamId,
							BasicClaimableJobState.values()[s % BasicClaimableJobState.values().length],
							MS_CLOCK.instant(),
							Period.ofDays(1),
							randomString(),
							null
							);
					// @formatter:on
					var pk = dao.save(entity);
					confs.add(dao.get(pk));
				}
			}
		}

		// WHEN
		final CloudDatumStreamRakeTaskEntity randomConf = confs.get(RNG.nextInt(confs.size()));
		final BasicFilter filter = new BasicFilter();
		filter.setUserId(randomConf.getUserId());
		filter.setClaimableJobStates(new BasicClaimableJobState[] { BasicClaimableJobState.Claimed,
				BasicClaimableJobState.Executing });
		var results = dao.findFiltered(filter);

		// THEN
		CloudDatumStreamRakeTaskEntity[] expected = confs.stream()
				.filter(e -> randomConf.getUserId().equals(e.getUserId())
						&& EnumSet.of(BasicClaimableJobState.Claimed, BasicClaimableJobState.Executing)
								.contains(e.getState()))
				.toArray(CloudDatumStreamRakeTaskEntity[]::new);
		then(results).as("Results for single user and specified states returned")
				.containsExactly(expected);
	}

	@Test
	public void findFiltered_forUserAndDatumStreamAndState() throws Exception {
		final int userCount = 2;
		final int integrationCount = 2;
		final int streamCount = 2;
		final int rakeCount = 4;
		final List<CloudDatumStreamRakeTaskEntity> confs = new ArrayList<>(
				userCount * integrationCount * streamCount);

		for ( int u = 0; u < userCount; u++ ) {
			final Long userId = CommonDbTestUtils.insertUser(jdbcTemplate);
			for ( int g = 0; g < integrationCount; g++ ) {
				final Long integrationId = createIntegration(userId, Map.of("foo", "bar")).getConfigId();
				for ( int s = 0; s < streamCount; s++ ) {
					final Long mappingId = createDatumStreamMapping(userId, integrationId, null)
							.getConfigId();
					final Long streamId = createDatumStream(userId, mappingId, Map.of("bim", "bam"))
							.getConfigId();
					for ( int r = 0; r < rakeCount; r++ ) {
						// @formatter:off
						CloudDatumStreamRakeTaskEntity entity = newCloudDatumStreamRakeTaskEntity(
								userId,
								streamId,
								BasicClaimableJobState.values()[r % (BasicClaimableJobState.values().length - 1) + 1],
								MS_CLOCK.instant(),
								Period.ofDays(r + 1),
								randomString(),
								null
								);
						// @formatter:on
						var pk = dao.save(entity);
						confs.add(dao.get(pk));
					}
				}
			}
		}

		// WHEN
		final CloudDatumStreamRakeTaskEntity randomConf = confs.get(RNG.nextInt(confs.size()));
		final BasicFilter filter = new BasicFilter();
		filter.setUserId(randomConf.getUserId());
		filter.setDatumStreamId(randomConf.getDatumStreamId());
		filter.setClaimableJobStates(new BasicClaimableJobState[] { BasicClaimableJobState.Claimed,
				BasicClaimableJobState.Executing });
		var results = dao.findFiltered(filter);

		// THEN
		CloudDatumStreamRakeTaskEntity[] expected = confs
				.stream().filter(
						e -> randomConf.getUserId().equals(e.getUserId())
								&& randomConf.getDatumStreamId().equals(e.getDatumStreamId())
								&& EnumSet.of(BasicClaimableJobState.Claimed,
										BasicClaimableJobState.Executing).contains(e.getState()))
				.toArray(CloudDatumStreamRakeTaskEntity[]::new);
		then(results).as("Results for single user and datum stream and specified states returned")
				.containsExactly(expected);
	}

	@Test
	public void findFiltered_forUserAndNode() throws Exception {
		final int userCount = 2;
		final int integrationCount = 2;
		final int streamCount = 5;
		final List<CloudDatumStreamRakeTaskEntity> confs = new ArrayList<>(
				userCount * integrationCount * streamCount);
		final List<CloudDatumStreamConfiguration> datumStreams = new ArrayList<>();

		for ( int u = 0; u < userCount; u++ ) {
			final Long userId = CommonDbTestUtils.insertUser(jdbcTemplate);
			for ( int g = 0; g < integrationCount; g++ ) {
				final Long integrationId = createIntegration(userId, Map.of("foo", "bar")).getConfigId();
				for ( int s = 0; s < streamCount; s++ ) {
					final Long mappingId = createDatumStreamMapping(userId, integrationId, null)
							.getConfigId();
					final var datumStream = createDatumStream(userId, mappingId, Map.of("bim", "bam"));
					datumStreams.add(datumStream);

					// @formatter:off
					CloudDatumStreamRakeTaskEntity entity = newCloudDatumStreamRakeTaskEntity(
							userId,
							datumStream.getConfigId(),
							BasicClaimableJobState.Queued,
							MS_CLOCK.instant(),
							Period.ofDays(1),
							randomString(),
							null
							);
					// @formatter:on
					var pk = dao.save(entity);
					confs.add(dao.get(pk));
				}
			}
		}

		// WHEN
		final Long randomUserId = confs.get(RNG.nextInt(confs.size())).getUserId();
		final List<CloudDatumStreamConfiguration> userDatumStreams = datumStreams.stream()
				.filter(c -> randomUserId.equals(c.getUserId())).toList();
		final List<Long> userDatumStreamNodeIds = userDatumStreams.stream()
				.map(CloudDatumStreamConfiguration::getObjectId).toList();

		final Set<Long> randomNodeIds = new HashSet<>();
		while ( randomNodeIds.size() < 2 ) {
			randomNodeIds.add(userDatumStreamNodeIds.get(RNG.nextInt(userDatumStreamNodeIds.size())));
		}

		final BasicFilter filter = new BasicFilter();
		filter.setUserId(randomUserId);
		filter.setNodeIds(randomNodeIds.toArray(Long[]::new));
		var results = dao.findFiltered(filter);

		// THEN
		CloudDatumStreamRakeTaskEntity[] expected = confs.stream().filter(e -> {
			if ( !randomUserId.equals(e.getUserId()) ) {
				return false;
			}
			return userDatumStreams.stream().filter(ds -> e.getDatumStreamId().equals(ds.getConfigId())
					&& randomNodeIds.contains(ds.getObjectId())).findAny().isPresent();
		}).toArray(CloudDatumStreamRakeTaskEntity[]::new);
		then(results).as("Results for single user and node IDs returned").containsExactly(expected);
	}

	@Test
	public void findFiltered_forUserAndSources() throws Exception {
		final int userCount = 2;
		final int integrationCount = 2;
		final int streamCount = 5;
		final List<CloudDatumStreamRakeTaskEntity> confs = new ArrayList<>(
				userCount * integrationCount * streamCount);
		final List<CloudDatumStreamConfiguration> datumStreams = new ArrayList<>();

		for ( int u = 0; u < userCount; u++ ) {
			final Long userId = CommonDbTestUtils.insertUser(jdbcTemplate);
			for ( int g = 0; g < integrationCount; g++ ) {
				final Long integrationId = createIntegration(userId, Map.of("foo", "bar")).getConfigId();
				for ( int s = 0; s < streamCount; s++ ) {
					final Long mappingId = createDatumStreamMapping(userId, integrationId, null)
							.getConfigId();

					final var datumStream = createDatumStream(userId, mappingId, null, conf -> {
						conf.setSourceId("unused");
						conf.setServiceProps(Map.of(SOURCE_ID_MAP_SETTING, Map.of(randomString(),
								randomSourceId(), randomString(), randomSourceId())));
					});
					datumStreams.add(datumStream);

					for ( Period p : List.of(Period.ofDays(1), Period.ofDays(10)) ) {
						// @formatter:off
						CloudDatumStreamRakeTaskEntity entity = newCloudDatumStreamRakeTaskEntity(
								userId,
								datumStream.getConfigId(),
								BasicClaimableJobState.Queued,
								MS_CLOCK.instant(),
								p,
								randomString(),
								null
								);
						// @formatter:on
						confs.add(dao.get(dao.save(entity)));
					}
				}
			}
		}

		final Long randomUserId = confs.get(RNG.nextInt(confs.size())).getUserId();
		final List<CloudDatumStreamConfiguration> userDatumStreams = datumStreams.stream()
				.filter(c -> randomUserId.equals(c.getUserId())).toList();

		final Set<String> randomSourceIds = new HashSet<>(3);
		while ( randomSourceIds.size() < 3 ) {
			CloudDatumStreamConfiguration conf = userDatumStreams
					.get(RNG.nextInt(userDatumStreams.size()));
			final List<String> sources = conf.servicePropertyStringMap(SOURCE_ID_MAP_SETTING).values()
					.stream().toList();
			randomSourceIds.add(sources.get(RNG.nextInt(sources.size())));
		}

		// WHEN
		final BasicFilter filter = new BasicFilter();
		filter.setUserId(randomUserId);
		filter.setSourceIds(randomSourceIds.toArray(String[]::new));
		var results = dao.findFiltered(filter);

		// THEN
		final Set<Long> expectedDatumStreamIds = userDatumStreams.stream().filter(conf -> {
			final Map<String, String> mappings = conf.servicePropertyStringMap(SOURCE_ID_MAP_SETTING);
			for ( String mapped : mappings.values() ) {
				if ( randomSourceIds.contains(mapped) ) {
					return true;
				}
			}
			return false;
		}).map(conf -> conf.getDatumStreamId()).collect(toSet());

		CloudDatumStreamRakeTaskEntity[] expected = confs.stream().filter(e -> {
			if ( !randomUserId.equals(e.getUserId()) ) {
				return false;
			}
			return expectedDatumStreamIds.contains(e.getDatumStreamId());
		}).sorted().toArray(CloudDatumStreamRakeTaskEntity[]::new);
		then(results).as("Results for single user and source ID prefix returned")
				.containsExactly(expected);
	}

	@Test
	public void findFiltered_forUserAndSourcePattern() throws Exception {
		final int userCount = 2;
		final int integrationCount = 2;
		final int streamCount = 5;
		final List<String> sourceIdPrefixes = List.of("/AAA", "/BBB", "/CCC");
		final List<CloudDatumStreamRakeTaskEntity> confs = new ArrayList<>(
				userCount * integrationCount * streamCount);
		final List<CloudDatumStreamConfiguration> datumStreams = new ArrayList<>();

		for ( int u = 0; u < userCount; u++ ) {
			final Long userId = CommonDbTestUtils.insertUser(jdbcTemplate);
			for ( int g = 0; g < integrationCount; g++ ) {
				final Long integrationId = createIntegration(userId, Map.of("foo", "bar")).getConfigId();
				for ( int s = 0; s < streamCount; s++ ) {
					final Long mappingId = createDatumStreamMapping(userId, integrationId, null)
							.getConfigId();

					final var datumStream = createDatumStream(userId, mappingId, null, conf -> {
						String randomPrefix = sourceIdPrefixes.get(RNG.nextInt(sourceIdPrefixes.size()));
						conf.setSourceId("unused");
						conf.setServiceProps(Map.of(SOURCE_ID_MAP_SETTING,
								Map.of(randomString(), randomPrefix + randomSourceId(), randomString(),
										randomPrefix + randomSourceId())));
					});
					datumStreams.add(datumStream);

					for ( Period p : List.of(Period.ofDays(1), Period.ofDays(10)) ) {
						// @formatter:off
						CloudDatumStreamRakeTaskEntity entity = newCloudDatumStreamRakeTaskEntity(
								userId,
								datumStream.getConfigId(),
								BasicClaimableJobState.Queued,
								MS_CLOCK.instant(),
								p,
								randomString(),
								null
								);
						// @formatter:on
						confs.add(dao.get(dao.save(entity)));
					}
				}
			}
		}

		final Long randomUserId = confs.get(RNG.nextInt(confs.size())).getUserId();
		final List<CloudDatumStreamConfiguration> userDatumStreams = datumStreams.stream()
				.filter(c -> randomUserId.equals(c.getUserId())).toList();

		final String randomSourceIdPrefix = sourceIdPrefixes.get(RNG.nextInt(sourceIdPrefixes.size()));

		// WHEN
		final BasicFilter filter = new BasicFilter();
		filter.setUserId(randomUserId);
		filter.setSourceId(randomSourceIdPrefix + "/**");
		var results = dao.findFiltered(filter);

		// THEN
		final Set<Long> expectedDatumStreamIds = userDatumStreams.stream().filter(conf -> {
			final Map<String, String> mappings = conf.servicePropertyStringMap(SOURCE_ID_MAP_SETTING);
			for ( String mapped : mappings.values() ) {
				if ( mapped.startsWith(randomSourceIdPrefix) ) {
					return true;
				}
			}
			return false;
		}).map(conf -> conf.getDatumStreamId()).collect(toSet());

		CloudDatumStreamRakeTaskEntity[] expected = confs.stream().filter(e -> {
			if ( !randomUserId.equals(e.getUserId()) ) {
				return false;
			}
			return expectedDatumStreamIds.contains(e.getDatumStreamId());
		}).sorted().toArray(CloudDatumStreamRakeTaskEntity[]::new);
		then(results).as("Results for single user and source ID prefix returned")
				.containsExactly(expected);
	}

	@Test
	public void findFiltered_forUserAndNodesAndSources() throws Exception {
		final int userCount = 2;
		final int integrationCount = 2;
		final int streamCount = 5;
		final List<String> sourceIdPrefixes = List.of("/AAA", "/BBB", "/CCC");
		final List<CloudDatumStreamRakeTaskEntity> confs = new ArrayList<>(
				userCount * integrationCount * streamCount);
		final List<CloudDatumStreamConfiguration> datumStreams = new ArrayList<>();

		for ( int u = 0; u < userCount; u++ ) {
			final Long userId = CommonDbTestUtils.insertUser(jdbcTemplate);
			for ( int g = 0; g < integrationCount; g++ ) {
				final Long integrationId = createIntegration(userId, Map.of("foo", "bar")).getConfigId();
				for ( int s = 0; s < streamCount; s++ ) {
					final Long mappingId = createDatumStreamMapping(userId, integrationId, null)
							.getConfigId();

					final var datumStream = createDatumStream(userId, mappingId, null, conf -> {
						String randomPrefix = sourceIdPrefixes.get(RNG.nextInt(sourceIdPrefixes.size()));
						conf.setSourceId("unused");
						conf.setServiceProps(Map.of(SOURCE_ID_MAP_SETTING,
								Map.of(randomString(), randomPrefix + randomSourceId(), randomString(),
										randomPrefix + randomSourceId())));
					});
					datumStreams.add(datumStream);

					for ( Period p : List.of(Period.ofDays(1), Period.ofDays(10)) ) {
						// @formatter:off
						CloudDatumStreamRakeTaskEntity entity = newCloudDatumStreamRakeTaskEntity(
								userId,
								datumStream.getConfigId(),
								BasicClaimableJobState.Queued,
								MS_CLOCK.instant(),
								p,
								randomString(),
								null
								);
						// @formatter:on
						confs.add(dao.get(dao.save(entity)));
					}
				}
			}
		}

		final Long randomUserId = confs.get(RNG.nextInt(confs.size())).getUserId();
		final List<CloudDatumStreamConfiguration> userDatumStreams = datumStreams.stream()
				.filter(c -> randomUserId.equals(c.getUserId())).toList();

		final String randomSourceIdPrefix = sourceIdPrefixes.get(RNG.nextInt(sourceIdPrefixes.size()));
		final Set<Long> randomNodeIds = new HashSet<>(3);
		while ( randomNodeIds.size() < 3 ) {
			randomNodeIds.add(userDatumStreams.get(RNG.nextInt(userDatumStreams.size())).getObjectId());
		}

		// WHEN
		final BasicFilter filter = new BasicFilter();
		filter.setUserId(randomUserId);
		filter.setNodeIds(randomNodeIds.toArray(Long[]::new));
		filter.setSourceId(randomSourceIdPrefix + "/**");
		var results = dao.findFiltered(filter);

		// THEN
		final Set<Long> expectedDatumStreamIds = userDatumStreams.stream().filter(conf -> {
			if ( !randomNodeIds.contains(conf.getObjectId()) ) {
				return false;
			}
			final Map<String, String> mappings = conf.servicePropertyStringMap(SOURCE_ID_MAP_SETTING);
			for ( String mapped : mappings.values() ) {
				if ( mapped.startsWith(randomSourceIdPrefix) ) {
					return true;
				}
			}
			return false;
		}).map(conf -> conf.getDatumStreamId()).collect(toSet());

		CloudDatumStreamRakeTaskEntity[] expected = confs.stream().filter(e -> {
			if ( !randomUserId.equals(e.getUserId()) ) {
				return false;
			}
			return expectedDatumStreamIds.contains(e.getDatumStreamId());
		}).sorted().toArray(CloudDatumStreamRakeTaskEntity[]::new);
		then(results).as("Results for single user and nodes source ID prefix returned")
				.containsExactly(expected);
	}

	@Test
	public void update() {
		// GIVEN
		insert();

		// WHEN
		CloudDatumStreamRakeTaskEntity conf = last.copyWithId(last.getId());
		conf.setState(BasicClaimableJobState.Completed);
		conf.setExecuteAt(MS_CLOCK.instant().plusMillis(474));
		conf.setOffset(Period.ofDays(4747474));
		conf.setMessage(randomString());

		Map<String, Object> props = Map.of("bar", "foo");
		conf.setServiceProps(props);

		UserLongCompositePK result = dao.save(conf);
		CloudDatumStreamRakeTaskEntity updated = dao.get(result);

		// THEN
		List<Map<String, Object>> data = allCloudDatumStreamRakeTaskEntityData(jdbcTemplate);
		then(data).as("Table has 1 row").hasSize(1);
		// @formatter:off
		then(updated).as("Retrieved entity matches updated source")
			.isEqualTo(conf)
			.as("Entity saved updated values")
			.matches(c -> c.isSameAs(conf));
		// @formatter:on
	}

	@Test
	public void update_forState() {
		// GIVEN
		insert();

		// insert a 2nd row to validate not updated
		CloudDatumStreamRakeTaskEntity conf2 = last.copyWithId(unassignedEntityIdKey(userId));
		conf2.setOffset(Period.ofDays(99));
		UserLongCompositePK conf2Pk = dao.save(conf2);

		// WHEN
		CloudDatumStreamRakeTaskEntity conf = last.copyWithId(last.getId());
		conf.setState(BasicClaimableJobState.Claimed);
		conf.setExecuteAt(MS_CLOCK.instant().plusMillis(474));
		conf.setMessage(randomString());

		Map<String, Object> props = Map.of("bar", "foo");
		conf.setServiceProps(props);

		boolean result = dao.updateTask(conf, BasicClaimableJobState.Queued);
		CloudDatumStreamRakeTaskEntity updated = dao.get(conf.getId());

		// THEN
		List<Map<String, Object>> data = allCloudDatumStreamRakeTaskEntityData(jdbcTemplate);
		then(data).as("Table has 2 rows").hasSize(2);

		// @formatter:off
		then(result)
			.as("True returned because row updated")
			.isTrue()
			;

		then(updated)
			.as("Retrieved entity matches updated source")
			.isEqualTo(conf)
			.as("Entity saved updated values")
			.matches(c -> c.isSameAs(conf))
			;

		CloudDatumStreamRakeTaskEntity unchanged = dao.get(conf2Pk);
		then(unchanged)
			.as("Update did not change other entity")
			.matches(c -> c.isSameAs(conf2))
			;
		// @formatter:on
	}

	@Test
	public void update_forState_noMatch() {
		// GIVEN
		insert();

		// WHEN
		CloudDatumStreamRakeTaskEntity conf = last.copyWithId(last.getId());
		conf.setState(BasicClaimableJobState.Completed);
		conf.setExecuteAt(MS_CLOCK.instant().plusMillis(474));
		conf.setOffset(Period.ofDays(4747474));
		conf.setMessage(randomString());

		Map<String, Object> props = Map.of("bar", "foo");
		conf.setServiceProps(props);

		boolean result = dao.updateTask(conf, BasicClaimableJobState.Claimed);
		CloudDatumStreamRakeTaskEntity updated = dao.get(conf.getId());

		// THEN
		List<Map<String, Object>> data = allCloudDatumStreamRakeTaskEntityData(jdbcTemplate);
		then(data).as("Table has 1 row").hasSize(1);

		// @formatter:off
		then(result)
			.as("False returned because row not updated because state did not match")
			.isFalse()
			;

		then(updated).as("Retrieved entity matches updated source")
			.isEqualTo(conf)
			.matches(c -> c.isSameAs(last), "Entity keeps original values")
			;
		// @formatter:on
	}

	/**
	 * Create a copy of a task with new values for every property.
	 */
	private CloudDatumStreamRakeTaskEntity newConfiguration(CloudDatumStreamRakeTaskEntity task,
			BasicClaimableJobState state) {
		final CloudDatumStreamConfiguration datumStream = createDatumStream(userId,
				lastMapping.getConfigId(), null);
		final CloudDatumStreamRakeTaskEntity conf = task.copyWithId(task.getId());
		conf.setDatumStreamId(datumStream.getConfigId());
		conf.setState(state);
		conf.setExecuteAt(MS_CLOCK.instant().plusMillis(474));
		conf.setOffset(Period.ofDays(47));
		conf.setMessage(randomString());
		conf.setServiceProps(Map.of("bar", "foo"));
		return conf;
	}

	@ParameterizedTest
	@MethodSource("expectedStatesWithQueued")
	public void updateConfiguration(BasicClaimableJobState[] expectedStates) {
		// GIVEN
		insert();
		final CloudDatumStreamRakeTaskEntity otherTask = dao
				.get(dao.save(last.copyWithId(unassignedEntityIdKey(userId))));

		// WHEN
		final CloudDatumStreamRakeTaskEntity conf = newConfiguration(last,
				BasicClaimableJobState.Completed);
		final boolean result = dao.updateTaskConfiguration(conf, expectedStates);

		// THEN
		// @formatter:off
		then(result)
			.as("True returned because row updated")
			.isTrue()
			;

		then(dao.get(last.getId()))
			.as("Given task has updated datum stream")
			.returns(conf.getDatumStreamId(), CloudDatumStreamRakeTaskEntity::getDatumStreamId)
			.as("Given task has updated offset")
			.returns(conf.getOffset(), CloudDatumStreamRakeTaskEntity::getOffset)
			.as("Given task has all updated values")
			.matches(c -> c.isSameAs(conf), "same as given task")
			;

		then(dao.get(otherTask.getId()))
			.as("Other task of same account and state keeps original values")
			.returns(otherTask.getDatumStreamId(), CloudDatumStreamRakeTaskEntity::getDatumStreamId)
			.matches(c -> c.isSameAs(otherTask), "same as original other task")
			;
		// @formatter:on
	}

	private static List<Arguments> expectedStatesWithQueued() {
		// @formatter:off
		return List.of(
				argumentSet("same state",
					(Object) new BasicClaimableJobState[] { BasicClaimableJobState.Queued }),
				argumentSet("several states",
					(Object) new BasicClaimableJobState[] { BasicClaimableJobState.Completed,
							BasicClaimableJobState.Queued }),
				argumentSet("empty", (Object) new BasicClaimableJobState[0]),
				argumentSet("null", (Object) null)
				);
		// @formatter:on
	}

	@Test
	public void updateConfiguration_noMatch() {
		// GIVEN
		insert();

		// WHEN
		final boolean result = dao.updateTaskConfiguration(
				newConfiguration(last, BasicClaimableJobState.Queued), BasicClaimableJobState.Claimed,
				BasicClaimableJobState.Completed);

		// THEN
		// @formatter:off
		then(result)
			.as("False returned because row not updated because state did not match")
			.isFalse()
			;

		then(dao.get(last.getId()))
			.as("Task keeps original values")
			.returns(last.getDatumStreamId(), CloudDatumStreamRakeTaskEntity::getDatumStreamId)
			.matches(c -> c.isSameAs(last), "same as original task")
			;
		// @formatter:on
	}

	@Test
	public void updateState() {
		// GIVEN
		insert();

		// WHEN
		final BasicClaimableJobState newState = BasicClaimableJobState.Claimed;
		boolean result = dao.updateTaskState(last.getId(), newState, BasicClaimableJobState.Queued);
		CloudDatumStreamRakeTaskEntity updated = dao.get(last.getId());

		// THEN
		List<Map<String, Object>> data = allCloudDatumStreamRakeTaskEntityData(jdbcTemplate);
		then(data).as("Table has 1 row").hasSize(1);

		// @formatter:off
		then(result)
			.as("True returned because row updated")
			.isTrue()
			;

		CloudDatumStreamRakeTaskEntity expected = last.clone();
		expected.setState(newState);

		then(updated)
			.as("Retrieved entity matches updated source")
			.isEqualTo(last)
			.as("Entity saved updated state")
			.matches(c -> c.isSameAs(expected))
			;
		// @formatter:on
	}

	@Test
	public void updateState_noMatch() {
		// GIVEN
		insert();

		// WHEN
		final BasicClaimableJobState newState = BasicClaimableJobState.Completed;
		boolean result = dao.updateTaskState(last.getId(), newState, BasicClaimableJobState.Claimed);
		CloudDatumStreamRakeTaskEntity updated = dao.get(last.getId());

		// THEN
		List<Map<String, Object>> data = allCloudDatumStreamRakeTaskEntityData(jdbcTemplate);
		then(data).as("Table has 1 row").hasSize(1);

		// @formatter:off
		then(result)
			.as("False returned because row not updated because state did not match")
			.isFalse()
			;

		then(updated).as("Retrieved entity matches updated source")
			.isEqualTo(last)
			.matches(c -> c.isSameAs(last), "Entity keeps original values")
			;
		// @formatter:on
	}

	@Test
	public void delete() {
		// GIVEN
		insert();

		// WHEN
		dao.delete(last);

		// THEN
		List<Map<String, Object>> data = allCloudDatumStreamRakeTaskEntityData(jdbcTemplate);
		then(data).as("Row deleted from db").isEmpty();
	}

	@Test
	public void delete_filter_datumStream() {
		final int userCount = 2;
		final int integrationCount = 2;
		final int streamCount = 2;
		final int taskCount = 2;
		final List<CloudDatumStreamRakeTaskEntity> confs = new ArrayList<>(
				userCount * integrationCount * streamCount);

		for ( int u = 0; u < userCount; u++ ) {
			final Long userId = CommonDbTestUtils.insertUser(jdbcTemplate);
			for ( int g = 0; g < integrationCount; g++ ) {
				final Long integrationId = createIntegration(userId, Map.of("foo", "bar")).getConfigId();
				for ( int s = 0; s < streamCount; s++ ) {
					final Long mappingId = createDatumStreamMapping(userId, integrationId, null)
							.getConfigId();
					final Long streamId = createDatumStream(userId, mappingId, Map.of("bim", "bam"))
							.getConfigId();
					for ( int t = 0; t < taskCount; t++ ) {
						// @formatter:off
						CloudDatumStreamRakeTaskEntity entity = newCloudDatumStreamRakeTaskEntity(
								userId,
								streamId,
								BasicClaimableJobState.Queued,
								MS_CLOCK.instant(),
								Period.ofDays(t + 1),
								randomString(),
								null
								);
						// @formatter:on
						var pk = dao.save(entity);
						confs.add(dao.get(pk));
					}
				}
			}
		}

		// WHEN
		final CloudDatumStreamRakeTaskEntity randomConf = confs.get(RNG.nextInt(confs.size()));
		final BasicFilter filter = new BasicFilter();
		filter.setUserId(randomConf.getUserId());
		filter.setDatumStreamId(randomConf.getDatumStreamId());
		int result = dao.delete(filter);

		// THEN
		// @formatter:off
		then(result)
			.as("Count of tasks for given datum stream deleted")
			.isEqualTo(taskCount)
			;
		// @formatter:on
		CloudDatumStreamRakeTaskEntity[] expected = confs.stream()
				.filter(e -> !(randomConf.getUserId().equals(e.getUserId())
						&& randomConf.getDatumStreamId().equals(e.getDatumStreamId())))
				.toArray(CloudDatumStreamRakeTaskEntity[]::new);
		then(dao.getAll(null)).as("Expected tasks deleted").containsOnlyOnce(expected);
	}

	@Test
	public void delete_filter_user() {
		final int userCount = 2;
		final int integrationCount = 2;
		final int streamCount = 2;
		final int taskCount = 2;
		final List<CloudDatumStreamRakeTaskEntity> confs = new ArrayList<>(
				userCount * integrationCount * streamCount);

		for ( int u = 0; u < userCount; u++ ) {
			final Long userId = CommonDbTestUtils.insertUser(jdbcTemplate);
			for ( int g = 0; g < integrationCount; g++ ) {
				final Long integrationId = createIntegration(userId, Map.of("foo", "bar")).getConfigId();
				for ( int s = 0; s < streamCount; s++ ) {
					final Long mappingId = createDatumStreamMapping(userId, integrationId, null)
							.getConfigId();
					final Long streamId = createDatumStream(userId, mappingId, Map.of("bim", "bam"))
							.getConfigId();
					for ( int t = 0; t < taskCount; t++ ) {
						// @formatter:off
						CloudDatumStreamRakeTaskEntity entity = newCloudDatumStreamRakeTaskEntity(
								userId,
								streamId,
								BasicClaimableJobState.Queued,
								MS_CLOCK.instant(),
								Period.ofDays(t + 1),
								randomString(),
								null
								);
						// @formatter:on
						var pk = dao.save(entity);
						confs.add(dao.get(pk));
					}
				}
			}
		}

		// WHEN
		final CloudDatumStreamRakeTaskEntity randomConf = confs.get(RNG.nextInt(confs.size()));
		final BasicFilter filter = new BasicFilter();
		filter.setUserId(randomConf.getUserId());
		int result = dao.delete(filter);

		// THEN
		// @formatter:off
		then(result)
			.as("Count of tasks for given user deleted")
			.isEqualTo(integrationCount * streamCount * taskCount)
			;
		// @formatter:on
		CloudDatumStreamRakeTaskEntity[] expected = confs.stream()
				.filter(e -> !randomConf.getUserId().equals(e.getUserId()))
				.toArray(CloudDatumStreamRakeTaskEntity[]::new);
		then(dao.getAll(null)).as("Expected tasks deleted").containsOnlyOnce(expected);
	}

	@Test
	public void claimTask_noRows() {
		// GIVEN

		// WHEN
		CloudDatumStreamRakeTaskEntity result = dao.claimQueuedTask();

		// THEN
		// @formatter:off
		then(result)
			.as("Null returned when no rows exist")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void claimTask() {
		// GIVEN
		insert();

		// add another, but not in Queued state so not claimable
		final CloudDatumStreamConfiguration datumStream2 = createDatumStream(userId,
				lastMapping.getConfigId(), null);
		datumStream2.setDatumStreamMappingId(lastMapping.getConfigId());
		// @formatter:off
		CloudDatumStreamRakeTaskEntity conf2 = newCloudDatumStreamRakeTaskEntity(userId,
				datumStream2.getConfigId(),
				BasicClaimableJobState.Completed,
				MS_CLOCK.instant().truncatedTo(ChronoUnit.SECONDS),
				Period.ofDays(1),
				randomString(),
				null)
				;
		// @formatter:on
		dao.save(conf2);

		allCloudDatumStreamRakeTaskEntityData(jdbcTemplate);

		// WHEN
		CloudDatumStreamRakeTaskEntity result = dao.claimQueuedTask();

		// THEN
		final Instant afterClaim = MS_CLOCK.instant();
		CloudDatumStreamRakeTaskEntity expected = last.clone();
		expected.setState(BasicClaimableJobState.Claimed);

		// @formatter:off
		then(result)
			.as("Retrieved entity matches with with Queued state")
			.isEqualTo(expected)
			.matches(c -> c.isSameAs(expected), "Claimed entity has Claimed state")
			;

		var pollData = allCloudDatumStreamRakeTaskEntityData(jdbcTemplate);
		then(pollData)
			.as("Table has rows for each task")
			.hasSize(2)
			.satisfies(l -> {
				then(l).element(0, map(String.class, Object.class))
					.containsEntry("ds_id", last.getDatumStreamId())
					.as("Queued task row claimed")
					.containsEntry("status", BasicClaimableJobState.Claimed.keyValue())
					.hasEntrySatisfying("exec_at", ts -> {
						then(((Timestamp)ts).toInstant())
							.as("Queued task row execution date reset to 'now'")
							.isCloseTo(afterClaim, within(Duration.ofSeconds(1)))
							;
					})
					;
				then(l).element(1, map(String.class, Object.class))
					.containsEntry("ds_id", conf2.getDatumStreamId())
					.as("Completed task row not claimed")
					.containsEntry("status", BasicClaimableJobState.Completed.keyValue())
					.as("Completed task row execution date unchanged")
					.containsEntry("exec_at", Timestamp.from(conf2.getExecuteAt()))
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void claimTask_execAtInPast() {
		// GIVEN
		final CloudIntegrationConfiguration integration = createIntegration(userId, null);
		final CloudDatumStreamMappingConfiguration mapping = createDatumStreamMapping(userId,
				integration.getConfigId(), null);
		final CloudDatumStreamConfiguration datumStream1 = createDatumStream(userId,
				mapping.getConfigId(), null);
		final CloudDatumStreamConfiguration datumStream2 = createDatumStream(userId,
				mapping.getConfigId(), null);

		// @formatter:off
		// 1st task executeAt in future: cannot be claimed
		CloudDatumStreamRakeTaskEntity c1 = newCloudDatumStreamRakeTaskEntity(userId,
				datumStream1.getConfigId(),
				BasicClaimableJobState.Queued,
				MS_CLOCK.instant().truncatedTo(ChronoUnit.SECONDS).plus(1L, ChronoUnit.DAYS),
				Period.ofDays(1),
				randomString(),
				null)
				;

		// 2nd task executeAt in past: can be claimed
		CloudDatumStreamRakeTaskEntity c2 = newCloudDatumStreamRakeTaskEntity(userId,
				datumStream2.getConfigId(),
				BasicClaimableJobState.Queued,
				MS_CLOCK.instant().truncatedTo(ChronoUnit.SECONDS).minus(1L, ChronoUnit.DAYS),
				Period.ofDays(1),
				randomString(),
				null)
				;
		// @formatter:on

		var conf1 = dao.get(dao.save(c1));
		var conf2 = dao.get(dao.save(c2));

		allCloudDatumStreamRakeTaskEntityData(jdbcTemplate);

		// WHEN
		CloudDatumStreamRakeTaskEntity result = dao.claimQueuedTask();

		// THEN
		final Instant afterClaim = MS_CLOCK.instant();
		CloudDatumStreamRakeTaskEntity expected = conf2.clone();
		expected.setState(BasicClaimableJobState.Claimed);

		// @formatter:off
		then(result)
			.as("Retrieved entity matches row with executeAt in the past")
			.isEqualTo(expected)
			.matches(c -> c.isSameAs(expected), "Claimed entity has Claimed state")
			;

		var pollData = allCloudDatumStreamRakeTaskEntityData(jdbcTemplate);
		then(pollData)
			.as("Table has rows for each task")
			.hasSize(2)
			.satisfies(l -> {
				then(l).element(0, map(String.class, Object.class))
					.containsEntry("ds_id", conf1.getDatumStreamId())
					.as("Future task row not claimed")
					.containsEntry("status", BasicClaimableJobState.Queued.keyValue())
					.as("Future task row execution date unchanged")
					.containsEntry("exec_at", Timestamp.from(conf1.getExecuteAt()))
					;
				then(l).element(1, map(String.class, Object.class))
					.containsEntry("ds_id", conf2.getDatumStreamId())
					.as("Past task row claimed")
					.containsEntry("status", BasicClaimableJobState.Claimed.keyValue())
					.hasEntrySatisfying("exec_at", ts -> {
						then(((Timestamp)ts).toInstant())
							.as("Past task row execution date reset to 'now'")
							.isCloseTo(afterClaim, within(Duration.ofSeconds(1)))
							;
					})
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void claimTask_withinDatumStreamGroup_executing() {
		// GIVEN
		insert();

		// add another for same datum stream, but not in Executing state so not claimable
		// @formatter:off
		CloudDatumStreamRakeTaskEntity conf2 = newCloudDatumStreamRakeTaskEntity(userId,
				last.getDatumStreamId(),
				BasicClaimableJobState.Executing,
				MS_CLOCK.instant().truncatedTo(ChronoUnit.SECONDS),
				Period.ofDays(2),
				randomString(),
				null)
				;
		// @formatter:on
		conf2 = dao.get(dao.save(conf2));

		allCloudDatumStreamRakeTaskEntityData(jdbcTemplate);

		// WHEN
		CloudDatumStreamRakeTaskEntity result = dao.claimQueuedTask();

		// THEN
		// @formatter:off
		then(result)
			.as("No task claimed because another for same datum stream is Executing")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void claimTask_withinDatumStreamGroup_claimed() {
		// GIVEN
		insert();

		// add another for same datum stream, but not in Claimed state so not claimable
		// @formatter:off
		CloudDatumStreamRakeTaskEntity conf2 = newCloudDatumStreamRakeTaskEntity(userId,
				last.getDatumStreamId(),
				BasicClaimableJobState.Claimed,
				MS_CLOCK.instant().truncatedTo(ChronoUnit.SECONDS),
				Period.ofDays(2),
				randomString(),
				null)
				;
		// @formatter:on
		conf2 = dao.get(dao.save(conf2));

		allCloudDatumStreamRakeTaskEntityData(jdbcTemplate);

		// WHEN
		CloudDatumStreamRakeTaskEntity result = dao.claimQueuedTask();

		// THEN
		// @formatter:off
		then(result)
			.as("No task claimed because another for same datum stream is Claimed")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void claimTask_withinDatumStreamGroup_oldestOffsetFirst() {
		// GIVEN
		insert();

		// add other for same datum stream; purposefully make sure offset order != id order,
		// to make sure query returns largest offset, not ID
		// @formatter:off
		CloudDatumStreamRakeTaskEntity conf2 = newCloudDatumStreamRakeTaskEntity(userId,
				last.getDatumStreamId(),
				BasicClaimableJobState.Queued,
				last.getExecuteAt(),
				Period.ofDays(21),
				randomString(),
				null)
				;
		CloudDatumStreamRakeTaskEntity conf3 = newCloudDatumStreamRakeTaskEntity(userId,
				last.getDatumStreamId(),
				BasicClaimableJobState.Queued,
				last.getExecuteAt(),
				Period.ofDays(7),
				randomString(),
				null)
				;
		// @formatter:on
		conf2 = dao.get(dao.save(conf2));
		conf3 = dao.get(dao.save(conf3));

		allCloudDatumStreamRakeTaskEntityData(jdbcTemplate);

		// WHEN
		CloudDatumStreamRakeTaskEntity result = dao.claimQueuedTask();

		// THEN
		CloudDatumStreamRakeTaskEntity expected = conf2.clone();
		expected.setState(BasicClaimableJobState.Claimed);

		// @formatter:off
		then(result)
			.as("Retrieved entity matches")
			.isEqualTo(expected)
			.matches(c -> c.isSameAs(expected), "Claimed entity has largest offset and is Claimed state")
			;
		// @formatter:on
	}

	@Test
	public void claimTask_withinDatumStreamGroup_differentGroup() {
		// GIVEN
		insert();

		// add another for same datum stream, but not in Claimed state so not claimable
		// @formatter:off
		CloudDatumStreamRakeTaskEntity conf2 = newCloudDatumStreamRakeTaskEntity(userId,
				last.getDatumStreamId(),
				BasicClaimableJobState.Claimed,
				MS_CLOCK.instant().truncatedTo(ChronoUnit.SECONDS),
				Period.ofDays(2),
				randomString(),
				null)
				;
		// @formatter:on
		conf2 = dao.get(dao.save(conf2));

		// add another for DIFFERENT datum stream
		final CloudDatumStreamConfiguration datumStream2 = createDatumStream(userId,
				lastMapping.getConfigId(), null);
		datumStream2.setDatumStreamMappingId(lastMapping.getConfigId());
		// @formatter:off
		CloudDatumStreamRakeTaskEntity conf3 = newCloudDatumStreamRakeTaskEntity(userId,
				datumStream2.getConfigId(),
				BasicClaimableJobState.Queued,
				MS_CLOCK.instant().truncatedTo(ChronoUnit.SECONDS),
				Period.ofDays(1),
				randomString(),
				null)
				;
		// @formatter:on
		conf3 = dao.get(dao.save(conf3));

		allCloudDatumStreamRakeTaskEntityData(jdbcTemplate);

		// WHEN
		CloudDatumStreamRakeTaskEntity result = dao.claimQueuedTask();

		//TestTransaction.flagForCommit();

		// THEN
		CloudDatumStreamRakeTaskEntity expected = conf3.clone();
		expected.setState(BasicClaimableJobState.Claimed);

		// @formatter:off
		then(result)
			.as("Retrieved entity matches with with Queued state from other datum stream")
			.isEqualTo(expected)
			.matches(c -> c.isSameAs(expected), "Claimed entity has Claimed state")
			;
		// @formatter:on
	}

	@Test
	public void resetAbandoned() {
		// GIVEN
		final int datumStreamCount = 10;
		final Instant start = MS_CLOCK.instant().truncatedTo(ChronoUnit.HOURS);
		final CloudIntegrationConfiguration integration = createIntegration(userId, null);
		final CloudDatumStreamMappingConfiguration mapping = createDatumStreamMapping(userId,
				integration.getConfigId(), null);

		final List<CloudDatumStreamRakeTaskEntity> rakeTasks = new ArrayList<>(datumStreamCount);

		for ( int i = 0; i < datumStreamCount; i++ ) {
			final CloudDatumStreamConfiguration datumStream = createDatumStream(userId,
					mapping.getConfigId(), null);
			CloudDatumStreamRakeTaskEntity conf = newCloudDatumStreamRakeTaskEntity(userId,
					datumStream.getConfigId(),
					i == 0 || RNG.nextBoolean() ? BasicClaimableJobState.Executing
							: RNG.nextBoolean() ? BasicClaimableJobState.Claimed
									: BasicClaimableJobState.Queued,
					start.plusSeconds(60 * i), Period.ofDays(1), randomString(), null);
			rakeTasks.add(dao.get(dao.save(conf)));
		}

		final List<CloudDatumStreamRakeTaskEntity> tasksToReset = rakeTasks.stream()
				.filter(e -> e.getState() == BasicClaimableJobState.Executing
						|| e.getState() == BasicClaimableJobState.Claimed)
				.toList();
		final CloudDatumStreamRakeTaskEntity randomExecutingTask = tasksToReset
				.get(RNG.nextInt(tasksToReset.size()));

		allCloudDatumStreamRakeTaskEntityData(jdbcTemplate);

		// WHEN
		final Instant minimumDate = randomExecutingTask.getExecuteAt().plusSeconds(1);
		int count = dao.resetAbandondedExecutingTasks(minimumDate);

		// THEN
		final int expectedCount = (int) tasksToReset.stream()
				.filter(e -> e.getExecuteAt().isBefore(minimumDate)).count();
		// @formatter:off
		then(count)
			.as("Should reset all tasks in executing state older than given minimum date")
			.isEqualTo(expectedCount)
			;
		// @formatter:on
	}

}
