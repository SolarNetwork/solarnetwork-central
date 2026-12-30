/* ==================================================================
 * JdbcCloudIntegrationConfigurationDaoTests.java - 2/10/2024 8:55:51 am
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

package net.solarnetwork.central.c2c.dao.jdbc.test;

import static net.solarnetwork.central.c2c.biz.CloudIntegrationService.OAUTH_STATE_SETTING;
import static net.solarnetwork.central.c2c.dao.jdbc.test.CinJdbcTestUtils.allCloudDatumStreamConfigurationData;
import static net.solarnetwork.central.c2c.dao.jdbc.test.CinJdbcTestUtils.allCloudDatumStreamMappingConfigurationData;
import static net.solarnetwork.central.c2c.dao.jdbc.test.CinJdbcTestUtils.allCloudIntegrationConfigurationData;
import static net.solarnetwork.central.c2c.dao.jdbc.test.CinJdbcTestUtils.newCloudIntegrationConfiguration;
import static net.solarnetwork.central.test.CommonTestUtils.RNG;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.InstanceOfAssertFactories.list;
import static org.assertj.core.api.InstanceOfAssertFactories.map;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import net.solarnetwork.central.c2c.dao.BasicFilter;
import net.solarnetwork.central.c2c.dao.jdbc.JdbcCloudDatumStreamConfigurationDao;
import net.solarnetwork.central.c2c.dao.jdbc.JdbcCloudDatumStreamMappingConfigurationDao;
import net.solarnetwork.central.c2c.dao.jdbc.JdbcCloudIntegrationConfigurationDao;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamMappingConfiguration;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.dao.ModifiableServicePropertiesDao.MergeMode;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.test.AbstractJUnit5JdbcDaoTestSupport;
import net.solarnetwork.central.test.CommonDbTestUtils;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.dao.Entity;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.datum.ObjectDatumKind;

/**
 * Test cases for the {@link JdbcCloudIntegrationConfigurationDao} class.
 *
 * @author matt
 * @version 1.2
 */
public class JdbcCloudIntegrationConfigurationDaoTests extends AbstractJUnit5JdbcDaoTestSupport {

	private JdbcCloudDatumStreamMappingConfigurationDao datumStreamMappingDao;
	private JdbcCloudDatumStreamConfigurationDao datumStreamDao;
	private JdbcCloudIntegrationConfigurationDao dao;
	private Long userId;

	private CloudIntegrationConfiguration last;

	@BeforeEach
	public void setup() {
		dao = new JdbcCloudIntegrationConfigurationDao(jdbcTemplate);
		userId = CommonDbTestUtils.insertUser(jdbcTemplate);
		datumStreamMappingDao = new JdbcCloudDatumStreamMappingConfigurationDao(jdbcTemplate);
		datumStreamDao = new JdbcCloudDatumStreamConfigurationDao(jdbcTemplate);
	}

	private CloudDatumStreamMappingConfiguration createDatumStreamMapping(Long userId,
			Long integrationId) {
		CloudDatumStreamMappingConfiguration conf = CinJdbcTestUtils
				.newCloudDatumStreamMappingConfiguration(userId, integrationId, randomString(), null);
		CloudDatumStreamMappingConfiguration entity = datumStreamMappingDao
				.get(datumStreamMappingDao.save(conf));
		return entity;
	}

	private CloudDatumStreamConfiguration createDatumStream(Long userId, Long datumStreamMappingId) {
		CloudDatumStreamConfiguration conf = CinJdbcTestUtils.newCloudDatumStreamConfiguration(userId,
				datumStreamMappingId, randomString(), ObjectDatumKind.Node, randomLong(), randomString(),
				randomString(), randomString(), null);
		conf.setEnabled(true);
		CloudDatumStreamConfiguration entity = datumStreamDao.get(datumStreamDao.save(conf));
		return entity;
	}

	@Test
	public void entityKey() {
		UserLongCompositePK id = new UserLongCompositePK(randomLong(), randomLong());
		CloudIntegrationConfiguration result = dao.entityKey(id);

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
		Map<String, Object> props = Map.of("foo", "bar");
		CloudIntegrationConfiguration conf = newCloudIntegrationConfiguration(userId, randomString(),
				randomString(), props);

		// WHEN
		UserLongCompositePK result = dao.create(userId, conf);

		// THEN

		// @formatter:off
		then(result).as("Primary key")
			.isNotNull()
			.as("User ID as provided")
			.returns(userId, UserLongCompositePK::getUserId)
			.as("ID generated")
			.doesNotReturn(null, UserLongCompositePK::getEntityId)
			;

		List<Map<String, Object>> data = allCloudIntegrationConfigurationData(jdbcTemplate);
		then(data).as("Table has 1 row").hasSize(1).asInstanceOf(list(Map.class))
			.element(0, map(String.class, Object.class))
			.as("Row user ID")
			.containsEntry("user_id", userId)
			.as("Row ID generated")
			.containsKey("id")
			.as("Row creation date")
			.containsEntry("created", Timestamp.from(conf.getCreated()))
			.as("Row modification date")
			.containsEntry("modified", Timestamp.from(conf.getModified()))
			.as("Row name")
			// the name citext column returned as PGObject
			.hasEntrySatisfying("cname", n -> then(n.toString()).isEqualTo(conf.getName()))
			.as("Row service ID")
			.containsEntry("sident", conf.getServiceIdentifier())
			.as("Row service properties")
			.hasEntrySatisfying("sprops", o -> {
				then(JsonUtils.getStringMap(o.toString()))
					.as("Row service props")
					.isEqualTo(props);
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
		CloudIntegrationConfiguration result = dao.get(last.getId());

		// THEN
		then(result).as("Retrieved entity matches source").isEqualTo(last);
	}

	@Test
	public void update() {
		// GIVEN
		insert();

		// WHEN
		CloudIntegrationConfiguration conf = last.copyWithId(last.getId());
		conf.setModified(Instant.now().plusMillis(474));
		conf.setName(randomString());
		conf.setServiceIdentifier(randomString());

		Map<String, Object> props = Map.of("bar", "foo");
		conf.setServiceProps(props);

		UserLongCompositePK result = dao.save(conf);
		CloudIntegrationConfiguration updated = dao.get(result);

		// THEN
		List<Map<String, Object>> data = allCloudIntegrationConfigurationData(jdbcTemplate);
		then(data).as("Table has 1 row").hasSize(1);
		// @formatter:off
		then(updated).as("Retrieved entity matches updated source")
			.isEqualTo(conf)
			.as("Entity saved updated values")
			.matches(c -> c.isSameAs(conf));
		// @formatter:on
	}

	@Test
	public void delete() {
		// GIVEN
		insert();

		// WHEN
		dao.delete(last);

		// THEN
		List<Map<String, Object>> data = allCloudIntegrationConfigurationData(jdbcTemplate);
		then(data).as("Row deleted from db").isEmpty();
	}

	@Test
	public void findForUser() throws Exception {
		// GIVEN
		final int count = 3;
		final int userCount = 3;
		final List<Long> userIds = new ArrayList<>(userCount);
		final List<CloudIntegrationConfiguration> confs = new ArrayList<>(count);

		final Map<String, Object> props = Map.of("foo", "bar");

		for ( int i = 0; i < count; i++ ) {
			for ( int u = 0; u < userCount; u++ ) {
				Long userId;
				if ( i == 0 ) {
					userId = CommonDbTestUtils.insertUser(jdbcTemplate);
					userIds.add(userId);
				} else {
					userId = userIds.get(u);
				}

				CloudIntegrationConfiguration conf = newCloudIntegrationConfiguration(userId,
						randomString(), randomString(), props);
				UserLongCompositePK id = dao.create(userId, conf);
				conf = conf.copyWithId(id);
				confs.add(conf);
			}
		}

		// WHEN
		final Long userId = userIds.get(1);
		Collection<CloudIntegrationConfiguration> results = dao.findAll(userId, null);

		// THEN
		CloudIntegrationConfiguration[] expected = confs.stream()
				.filter(e -> userId.equals(e.getUserId())).toArray(CloudIntegrationConfiguration[]::new);
		then(results).as("Results for single user returned").containsExactly(expected);
	}

	@Test
	public void findFiltered_forUser() throws Exception {
		// GIVEN
		final int count = 3;
		final int userCount = 3;
		final List<Long> userIds = new ArrayList<>(userCount);
		final List<CloudIntegrationConfiguration> confs = new ArrayList<>(count);

		final Map<String, Object> props = Map.of("foo", "bar");

		for ( int i = 0; i < count; i++ ) {
			for ( int u = 0; u < userCount; u++ ) {
				Long userId;
				if ( i == 0 ) {
					userId = CommonDbTestUtils.insertUser(jdbcTemplate);
					userIds.add(userId);
				} else {
					userId = userIds.get(u);
				}

				CloudIntegrationConfiguration conf = newCloudIntegrationConfiguration(userId,
						randomString(), randomString(), props);
				UserLongCompositePK id = dao.create(userId, conf);
				conf = conf.copyWithId(id);
				confs.add(conf);
			}
		}

		// WHEN
		final Long userId = userIds.get(1);
		final BasicFilter filter = new BasicFilter();
		filter.setUserId(userId);
		FilterResults<CloudIntegrationConfiguration, UserLongCompositePK> results = dao
				.findFiltered(filter);

		// THEN
		CloudIntegrationConfiguration[] expected = confs.stream()
				.filter(e -> userId.equals(e.getUserId())).toArray(CloudIntegrationConfiguration[]::new);
		then(results).as("Results for single user returned").containsExactly(expected);
	}

	@Test
	public void findFiltered_forEnabled() throws Exception {
		// GIVEN
		final int count = 10;
		final int userCount = 2;
		final List<CloudIntegrationConfiguration> confs = new ArrayList<>(count);

		for ( int u = 0; u < userCount; u++ ) {
			Long userId = CommonDbTestUtils.insertUser(jdbcTemplate);
			for ( int i = 0; i < count; i++ ) {
				CloudIntegrationConfiguration conf = newCloudIntegrationConfiguration(userId,
						randomString(), randomString(), null);
				conf.setEnabled(RNG.nextBoolean());
				UserLongCompositePK id = dao.create(userId, conf);
				conf = conf.copyWithId(id);
				confs.add(conf);
			}
		}

		// WHEN
		final Long randomUserId = confs.get(RNG.nextInt(confs.size())).getUserId();
		final boolean randomEnabled = RNG.nextBoolean();

		final BasicFilter filter = new BasicFilter();
		filter.setUserId(randomUserId);
		filter.setEnabled(randomEnabled);
		FilterResults<CloudIntegrationConfiguration, UserLongCompositePK> results = dao
				.findFiltered(filter);

		// THEN
		final CloudIntegrationConfiguration[] expected = confs.stream()
				.filter(e -> randomUserId.equals(e.getUserId()) && randomEnabled == e.isEnabled())
				.toArray(CloudIntegrationConfiguration[]::new);
		then(results).as("Results for enabled critertia returned").containsExactly(expected);
	}

	@Test
	public void findFiltered_forName() throws Exception {
		// GIVEN
		final int count = 10;
		final int userCount = 2;
		final List<CloudIntegrationConfiguration> confs = new ArrayList<>(count);

		// a limited set of key substrings we'll search on
		final List<String> keySubstrings = List.of("AbCdEfG", "HiJkLmN", "OpQrStU");

		for ( int u = 0; u < userCount; u++ ) {
			Long userId = CommonDbTestUtils.insertUser(jdbcTemplate);
			for ( int i = 0; i < count; i++ ) {
				// put one of the key substrings in the middle of our random names
				final String name = "%s %s %s".formatted(randomString(),
						keySubstrings.get(RNG.nextInt(keySubstrings.size())), randomString());
				CloudIntegrationConfiguration conf = newCloudIntegrationConfiguration(userId, name,
						randomString(), null);
				conf.setEnabled(RNG.nextBoolean());
				UserLongCompositePK id = dao.create(userId, conf);
				conf = conf.copyWithId(id);
				confs.add(conf);
			}
		}

		// WHEN
		final Long randomUserId = confs.get(RNG.nextInt(confs.size())).getUserId();
		final String randomSubstring = keySubstrings.get(RNG.nextInt(keySubstrings.size()))
				.toLowerCase(Locale.ENGLISH);

		final BasicFilter filter = new BasicFilter();
		filter.setUserId(randomUserId);
		filter.setName(randomSubstring);
		FilterResults<CloudIntegrationConfiguration, UserLongCompositePK> results = dao
				.findFiltered(filter);

		// THEN
		final CloudIntegrationConfiguration[] expected = confs.stream()
				.filter(e -> randomUserId.equals(e.getUserId())
						&& e.getName().toLowerCase().contains(randomSubstring))
				.toArray(CloudIntegrationConfiguration[]::new);
		then(results).as("Results for name substring returned").containsExactly(expected);
	}

	@Test
	public void findFiltered_forName_reservedCharacter() throws Exception {
		// GIVEN
		final int count = 10;
		final int userCount = 2;
		final List<CloudIntegrationConfiguration> confs = new ArrayList<>(count);

		// a limited set of key substrings we'll search on
		final List<String> keySubstrings = List.of("100% Fresh", "100 Percent Fresh", "OpQrStU");

		for ( int u = 0; u < userCount; u++ ) {
			Long userId = CommonDbTestUtils.insertUser(jdbcTemplate);
			for ( int i = 0; i < count; i++ ) {
				// put one of the key substrings in the middle of our random names
				final String name = "%s %s %s".formatted(randomString(),
						keySubstrings.get(RNG.nextInt(keySubstrings.size())), randomString());
				CloudIntegrationConfiguration conf = newCloudIntegrationConfiguration(userId, name,
						randomString(), null);
				conf.setEnabled(RNG.nextBoolean());
				UserLongCompositePK id = dao.create(userId, conf);
				conf = conf.copyWithId(id);
				confs.add(conf);
			}
		}

		// WHEN
		final Long randomUserId = confs.get(RNG.nextInt(confs.size())).getUserId();

		final BasicFilter filter = new BasicFilter();
		filter.setUserId(randomUserId);
		filter.setName(keySubstrings.getFirst().toLowerCase(Locale.ENGLISH));
		FilterResults<CloudIntegrationConfiguration, UserLongCompositePK> results = dao
				.findFiltered(filter);

		// THEN
		final CloudIntegrationConfiguration[] expected = confs.stream()
				.filter(e -> randomUserId.equals(e.getUserId())
						&& e.getName().toLowerCase().contains(filter.getName()))
				.toArray(CloudIntegrationConfiguration[]::new);
		then(results).as("Results for name substring with reserved character returned")
				.containsExactly(expected);
	}

	@Test
	public void findFiltered_forNames() throws Exception {
		// GIVEN
		final int count = 10;
		final int userCount = 2;
		final List<CloudIntegrationConfiguration> confs = new ArrayList<>(count);

		// a limited set of key substrings we'll search on
		final List<String> keySubstrings = List.of("AbCdEfG", "HiJkLmN", "OpQrStU");

		for ( int u = 0; u < userCount; u++ ) {
			Long userId = CommonDbTestUtils.insertUser(jdbcTemplate);
			for ( int i = 0; i < count; i++ ) {
				// put one of the key substrings in the middle of our random names
				final String name = "%s %s %s".formatted(randomString(),
						keySubstrings.get(RNG.nextInt(keySubstrings.size())), randomString());
				CloudIntegrationConfiguration conf = newCloudIntegrationConfiguration(userId, name,
						randomString(), null);
				conf.setEnabled(RNG.nextBoolean());
				UserLongCompositePK id = dao.create(userId, conf);
				conf = conf.copyWithId(id);
				confs.add(conf);
			}
		}

		// WHEN
		final Long randomUserId = confs.get(RNG.nextInt(confs.size())).getUserId();

		final BasicFilter filter = new BasicFilter();
		filter.setUserId(randomUserId);
		filter.setNames(new String[] { keySubstrings.getFirst().toLowerCase(Locale.ENGLISH),
				keySubstrings.getLast().toLowerCase(Locale.ENGLISH) });
		FilterResults<CloudIntegrationConfiguration, UserLongCompositePK> results = dao
				.findFiltered(filter);

		// THEN
		final CloudIntegrationConfiguration[] expected = confs.stream().filter(e -> {
			if ( !randomUserId.equals(e.getUserId()) ) {
				return false;
			}
			final String lcName = e.getName().toLowerCase(Locale.ENGLISH);
			for ( String name : filter.getNames() ) {
				if ( lcName.contains(name) ) {
					return true;
				}
			}
			return false;
		}).toArray(CloudIntegrationConfiguration[]::new);
		then(results).as("Results for name substrings returned").containsExactly(expected);
	}

	@Test
	public void findFiltered_forDatumStream() {
		// GIVEN
		final int userCount = 2;
		final int integrationCount = 2;
		final int datumStreamCount = 2;

		final List<CloudIntegrationConfiguration> integrations = new ArrayList<>(
				userCount * integrationCount);
		final Map<UserLongCompositePK, List<CloudDatumStreamConfiguration>> datumStreamsByIntegrationIds = new LinkedHashMap<>(
				userCount * integrationCount);

		for ( int u = 0; u < userCount; u++ ) {
			Long userId = CommonDbTestUtils.insertUser(jdbcTemplate);
			for ( int i = 0; i < integrationCount; i++ ) {
				CloudIntegrationConfiguration integration = newCloudIntegrationConfiguration(userId,
						randomString(), randomString(), null);
				UserLongCompositePK integrationId = dao.create(userId, integration);
				integration = integration.copyWithId(integrationId);
				integrations.add(integration);
				for ( int d = 0; d < datumStreamCount; d++ ) {
					CloudDatumStreamMappingConfiguration mapping = createDatumStreamMapping(userId,
							integration.getConfigId());
					CloudDatumStreamConfiguration datumStream = createDatumStream(userId,
							mapping.getConfigId());
					datumStreamsByIntegrationIds
							.computeIfAbsent(integration.getId(), _ -> new ArrayList<>(datumStreamCount))
							.add(datumStream);
				}
			}
		}

		allCloudIntegrationConfigurationData(jdbcTemplate);
		allCloudDatumStreamMappingConfigurationData(jdbcTemplate);
		allCloudDatumStreamConfigurationData(jdbcTemplate);

		// WHEN
		var randomIntegration = integrations.get(RNG.nextInt(integrations.size()));
		var randomDatumStream = datumStreamsByIntegrationIds.get(randomIntegration.getId())
				.get(RNG.nextInt(datumStreamsByIntegrationIds.get(randomIntegration.getId()).size()));

		log.info("Querying for datum stream {}", randomDatumStream.getConfigId());

		BasicFilter filter = new BasicFilter();
		filter.setUserId(randomDatumStream.getUserId());
		filter.setDatumStreamId(randomDatumStream.getConfigId());
		FilterResults<CloudIntegrationConfiguration, UserLongCompositePK> results = dao
				.findFiltered(filter);

		// THEN
		then(results).as("Result for integration for datum stream returned")
				.containsExactly(new CloudIntegrationConfiguration[] { randomIntegration });
	}

	@Test
	public void findFiltered_forDatumStreamMapping() {
		// GIVEN
		final int userCount = 2;
		final int integrationCount = 2;
		final int datumStreamCount = 2;

		final List<CloudIntegrationConfiguration> integrations = new ArrayList<>(
				userCount * integrationCount);
		final Map<UserLongCompositePK, List<CloudDatumStreamConfiguration>> datumStreamsByIntegrationIds = new LinkedHashMap<>(
				userCount * integrationCount);

		for ( int u = 0; u < userCount; u++ ) {
			Long userId = CommonDbTestUtils.insertUser(jdbcTemplate);
			for ( int i = 0; i < integrationCount; i++ ) {
				CloudIntegrationConfiguration integration = newCloudIntegrationConfiguration(userId,
						randomString(), randomString(), null);
				UserLongCompositePK integrationId = dao.create(userId, integration);
				integration = integration.copyWithId(integrationId);
				integrations.add(integration);
				for ( int d = 0; d < datumStreamCount; d++ ) {
					CloudDatumStreamMappingConfiguration mapping = createDatumStreamMapping(userId,
							integration.getConfigId());
					CloudDatumStreamConfiguration datumStream = createDatumStream(userId,
							mapping.getConfigId());
					datumStreamsByIntegrationIds
							.computeIfAbsent(integration.getId(), _ -> new ArrayList<>(datumStreamCount))
							.add(datumStream);
				}
			}
		}

		allCloudIntegrationConfigurationData(jdbcTemplate);
		allCloudDatumStreamMappingConfigurationData(jdbcTemplate);
		allCloudDatumStreamConfigurationData(jdbcTemplate);

		// WHEN
		var randomIntegration = integrations.get(RNG.nextInt(integrations.size()));
		var randomDatumStream = datumStreamsByIntegrationIds.get(randomIntegration.getId())
				.get(RNG.nextInt(datumStreamsByIntegrationIds.get(randomIntegration.getId()).size()));

		log.info("Querying for datum stream {}", randomDatumStream.getConfigId());

		BasicFilter filter = new BasicFilter();
		filter.setUserId(randomDatumStream.getUserId());
		filter.setDatumStreamMappingId(randomDatumStream.getDatumStreamMappingId());
		FilterResults<CloudIntegrationConfiguration, UserLongCompositePK> results = dao
				.findFiltered(filter);

		// THEN
		then(results).as("Result for integration for datum stream mapping returned")
				.containsExactly(new CloudIntegrationConfiguration[] { randomIntegration });
	}

	private CloudIntegrationConfiguration createIntegration() {
		return dao.get(dao.create(userId,
				newCloudIntegrationConfiguration(userId, randomString(), randomString(), null)));
	}

	@Test
	public void findFiltered_forDatumStreams_onceEach() {
		// GIVEN
		// integration 1 has 2 mappings, one of them used by 2 datum streams
		final CloudIntegrationConfiguration integration1 = createIntegration();
		final Long mappingId1 = createDatumStreamMapping(userId, integration1.getConfigId())
				.getConfigId();
		final Long mappingId2 = createDatumStreamMapping(userId, integration1.getConfigId())
				.getConfigId();
		final Long datumStreamId1 = createDatumStream(userId, mappingId1).getConfigId();
		final Long datumStreamId2 = createDatumStream(userId, mappingId1).getConfigId();
		final Long datumStreamId3 = createDatumStream(userId, mappingId2).getConfigId();

		final CloudIntegrationConfiguration integration2 = createIntegration();
		final Long datumStreamId4 = createDatumStream(userId,
				createDatumStreamMapping(userId, integration2.getConfigId()).getConfigId())
						.getConfigId();

		// integration 3 has a datum stream that is not asked for
		createDatumStream(userId,
				createDatumStreamMapping(userId, createIntegration().getConfigId()).getConfigId());

		// WHEN
		final BasicFilter filter = new BasicFilter();
		filter.setUserId(userId);
		filter.setDatumStreamIds(
				new Long[] { datumStreamId1, datumStreamId2, datumStreamId3, datumStreamId4 });
		final FilterResults<CloudIntegrationConfiguration, UserLongCompositePK> results = dao
				.findFiltered(filter);

		filter.setMax(1);
		filter.setOffset(1L);
		final FilterResults<CloudIntegrationConfiguration, UserLongCompositePK> page = dao
				.findFiltered(filter);

		// THEN
		// @formatter:off
		then(results)
			.as("Each integration returned once")
			.containsExactly(integration1, integration2)
			;
		then(page)
			.as("Second page has the second integration")
			.containsExactly(integration2)
			;
		then(page.getTotalResults())
			.as("Each integration counted once")
			.isEqualTo(2L)
			;
		// @formatter:on
	}

	@Test
	public void findFiltered_forDatumStreamMappings_onceEach() {
		// GIVEN
		final CloudIntegrationConfiguration integration = createIntegration();
		final Long mappingId1 = createDatumStreamMapping(userId, integration.getConfigId())
				.getConfigId();
		final Long mappingId2 = createDatumStreamMapping(userId, integration.getConfigId())
				.getConfigId();
		createDatumStreamMapping(userId, createIntegration().getConfigId());

		// WHEN
		final BasicFilter filter = new BasicFilter();
		filter.setUserId(userId);
		filter.setDatumStreamMappingIds(new Long[] { mappingId1, mappingId2 });
		final FilterResults<CloudIntegrationConfiguration, UserLongCompositePK> results = dao
				.findFiltered(filter);

		// THEN
		then(results).as("Integration returned once").containsExactly(integration);
	}

	@Test
	public void findFiltered_forDatumStreamAndMapping() {
		// GIVEN
		final CloudIntegrationConfiguration integration = createIntegration();
		final Long mappingId1 = createDatumStreamMapping(userId, integration.getConfigId())
				.getConfigId();
		final Long mappingId2 = createDatumStreamMapping(userId, integration.getConfigId())
				.getConfigId();
		final Long datumStreamId = createDatumStream(userId, mappingId1).getConfigId();

		// WHEN
		final BasicFilter filter = new BasicFilter();
		filter.setUserId(userId);
		filter.setName(integration.getName());
		filter.setServiceIdentifier(integration.getServiceIdentifier());
		filter.setEnabled(integration.isEnabled());
		filter.setIntegrationId(integration.getConfigId());
		filter.setDatumStreamId(datumStreamId);
		filter.setDatumStreamMappingId(mappingId1);
		final var results = dao.findFiltered(filter);

		filter.setDatumStreamMappingId(mappingId2);
		final var otherMappingResults = dao.findFiltered(filter);

		// THEN
		// @formatter:off
		then(results)
			.as("Integration returned when datum stream uses the mapping, and all else matches")
			.containsExactly(integration)
			;
		then(otherMappingResults)
			.as("Integration not returned when datum stream uses another mapping")
			.isEmpty()
			;
		// @formatter:on
	}

	private String[] randomServiceIdentifiers(List<CloudIntegrationConfiguration> confs) {
		String[] randomServiceIdents = confs.stream().filter(_ -> RNG.nextBoolean())
				.map(c -> c.getServiceIdentifier()).toArray(String[]::new);
		if ( randomServiceIdents.length < 1 ) {
			randomServiceIdents = new String[] {
					confs.get(RNG.nextInt(confs.size())).getServiceIdentifier() };
		}
		return randomServiceIdents;
	}

	@Test
	public void findFiltered_forServiceIdentifiers() throws Exception {
		// GIVEN
		final int count = 3;
		final int userCount = 3;
		final List<Long> userIds = new ArrayList<>(userCount);
		final List<CloudIntegrationConfiguration> confs = new ArrayList<>(count);

		final Map<String, Object> props = Map.of("foo", "bar");

		for ( int i = 0; i < count; i++ ) {
			for ( int u = 0; u < userCount; u++ ) {
				Long userId;
				if ( i == 0 ) {
					userId = CommonDbTestUtils.insertUser(jdbcTemplate);
					userIds.add(userId);
				} else {
					userId = userIds.get(u);
				}

				CloudIntegrationConfiguration conf = newCloudIntegrationConfiguration(userId,
						randomString(), randomString(), props);
				UserLongCompositePK id = dao.create(userId, conf);
				conf = conf.copyWithId(id);
				confs.add(conf);
			}
		}

		final String[] randomServiceIdents = randomServiceIdentifiers(confs);
		Arrays.sort(randomServiceIdents);

		// WHEN
		final Long userId = userIds.get(1);
		final BasicFilter filter = new BasicFilter();
		filter.setUserId(userId);
		filter.setServiceIdentifiers(randomServiceIdents);
		FilterResults<CloudIntegrationConfiguration, UserLongCompositePK> results = dao
				.findFiltered(filter);

		// THEN
		CloudIntegrationConfiguration[] expected = confs.stream()
				.filter(e -> userId.equals(e.getUserId())
						&& Arrays.binarySearch(randomServiceIdents, e.getServiceIdentifier()) >= 0)
				.toArray(CloudIntegrationConfiguration[]::new);
		then(results).as("Results for user + service identifiers returned")
				.containsExactlyInAnyOrder(expected);
	}

	@Test
	public void saveOAuthAuthorizationState_notFound() {
		// GIVEN
		final UserLongCompositePK id = new UserLongCompositePK(randomLong(), randomLong());
		final String state = randomString();

		// WHEN
		boolean result = dao.saveOAuthAuthorizationState(id, state, null);

		// THEN
		then(result).as("No record updated").isFalse();
	}

	@Test
	public void saveOAuthAuthorizationState_noProps() {
		// GIVEN
		CloudIntegrationConfiguration conf = newCloudIntegrationConfiguration(userId, randomString(),
				randomString(), null);
		UserLongCompositePK id = dao.create(userId, conf);

		final String state = randomString();

		// WHEN
		boolean result = dao.saveOAuthAuthorizationState(id, state, null);

		// THEN
		then(result).as("Record updated").isTrue();

		var rows = CinJdbcTestUtils.allCloudIntegrationConfigurationData(jdbcTemplate);

		// @formatter:off
		then(rows)
			.as("Integration row in database")
			.hasSize(1)
			.element(0)
			.satisfies(r -> {
				Map<String, Object> props = JsonUtils.getStringMap(r.get("sprops").toString());
				then(props)
					.as("OAuth state property created")
					.hasSize(1)
					.as("OAuth state property saved")
					.containsEntry(OAUTH_STATE_SETTING, state)
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void saveOAuthAuthorizationState_addProp() {
		// GIVEN
		CloudIntegrationConfiguration conf = newCloudIntegrationConfiguration(userId, randomString(),
				randomString(), Map.of("foo", randomString()));
		UserLongCompositePK id = dao.create(userId, conf);

		final String state = randomString();

		// WHEN
		boolean result = dao.saveOAuthAuthorizationState(id, state, null);

		// THEN
		then(result).as("Record updated").isTrue();

		var rows = CinJdbcTestUtils.allCloudIntegrationConfigurationData(jdbcTemplate);

		// @formatter:off
		then(rows)
			.as("Integration row in database")
			.hasSize(1)
			.element(0)
			.satisfies(r -> {
				Map<String, Object> props = JsonUtils.getStringMap(r.get("sprops").toString());
				then(props)
					.as("OAuth state property created")
					.hasSize(2)
					.as("Existing property preserved")
					.containsEntry("foo", conf.getServiceProps().get("foo"))
					.as("OAuth state property saved")
					.containsEntry(OAUTH_STATE_SETTING, state)
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void saveOAuthAuthorizationState_replaceProp() {
		// GIVEN
		CloudIntegrationConfiguration conf = newCloudIntegrationConfiguration(userId, randomString(),
				randomString(), Map.of(OAUTH_STATE_SETTING, randomString()));
		UserLongCompositePK id = dao.create(userId, conf);

		final String state = randomString();

		// WHEN
		boolean result = dao.saveOAuthAuthorizationState(id, state, null);

		// THEN
		then(result).as("Record updated").isTrue();

		var rows = CinJdbcTestUtils.allCloudIntegrationConfigurationData(jdbcTemplate);

		// @formatter:off
		then(rows)
			.as("Integration row in database")
			.hasSize(1)
			.element(0)
			.satisfies(r -> {
				Map<String, Object> props = JsonUtils.getStringMap(r.get("sprops").toString());
				then(props)
					.as("OAuth state property created")
					.hasSize(1)
					.as("OAuth state property saved")
					.containsEntry(OAUTH_STATE_SETTING, state)
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void saveOAuthAuthorizationState_removeProp() {
		// GIVEN
		CloudIntegrationConfiguration conf = newCloudIntegrationConfiguration(userId, randomString(),
				randomString(), Map.of(OAUTH_STATE_SETTING, randomString()));
		UserLongCompositePK id = dao.create(userId, conf);

		// WHEN
		boolean result = dao.saveOAuthAuthorizationState(id, null, null);

		// THEN
		then(result).as("Record updated").isTrue();

		var rows = CinJdbcTestUtils.allCloudIntegrationConfigurationData(jdbcTemplate);

		// @formatter:off
		then(rows)
			.as("Integration row in database")
			.hasSize(1)
			.element(0)
			.satisfies(r -> {
				Map<String, Object> props = JsonUtils.getStringMap(r.get("sprops").toString());
				then(props)
					.as("OAuth state property removed")
					.isEmpty()
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void saveOAuthAuthorizationState_replaceProp_whenExpected() {
		// GIVEN
		final String initialState = randomString();
		CloudIntegrationConfiguration conf = newCloudIntegrationConfiguration(userId, randomString(),
				randomString(), Map.of(OAUTH_STATE_SETTING, initialState));
		UserLongCompositePK id = dao.create(userId, conf);

		final String state = randomString();

		// WHEN
		boolean result = dao.saveOAuthAuthorizationState(id, state, initialState);

		// THEN
		then(result).as("Record updated").isTrue();

		var rows = CinJdbcTestUtils.allCloudIntegrationConfigurationData(jdbcTemplate);

		// @formatter:off
		then(rows)
			.as("Integration row in database")
			.hasSize(1)
			.element(0)
			.satisfies(r -> {
				Map<String, Object> props = JsonUtils.getStringMap(r.get("sprops").toString());
				then(props)
					.as("OAuth state property created")
					.hasSize(1)
					.as("OAuth state property saved")
					.containsEntry(OAUTH_STATE_SETTING, state)
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void saveOAuthAuthorizationState_replaceProp_whenNotExpected() {
		// GIVEN
		final String initialState = randomString();
		CloudIntegrationConfiguration conf = newCloudIntegrationConfiguration(userId, randomString(),
				randomString(), Map.of(OAUTH_STATE_SETTING, initialState));
		UserLongCompositePK id = dao.create(userId, conf);

		final String state = randomString();

		// WHEN
		boolean result = dao.saveOAuthAuthorizationState(id, state, randomString());

		// THEN
		then(result).as("Record NOT updated with expectedState does not match").isFalse();

		var rows = CinJdbcTestUtils.allCloudIntegrationConfigurationData(jdbcTemplate);

		// @formatter:off
		then(rows)
			.as("Integration row in database")
			.hasSize(1)
			.element(0)
			.satisfies(r -> {
				Map<String, Object> props = JsonUtils.getStringMap(r.get("sprops").toString());
				then(props)
					.as("OAuth state property preserved")
					.hasSize(1)
					.as("OAuth state property unchanged")
					.containsEntry(OAUTH_STATE_SETTING, initialState)
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void saveOAuthAuthorizationState_removeProp_whenExpected() {
		// GIVEN
		final String initialState = randomString();
		CloudIntegrationConfiguration conf = newCloudIntegrationConfiguration(userId, randomString(),
				randomString(), Map.of(OAUTH_STATE_SETTING, initialState));
		UserLongCompositePK id = dao.create(userId, conf);

		// WHEN
		boolean result = dao.saveOAuthAuthorizationState(id, null, initialState);

		// THEN
		then(result).as("Record updated").isTrue();

		var rows = CinJdbcTestUtils.allCloudIntegrationConfigurationData(jdbcTemplate);

		// @formatter:off
		then(rows)
			.as("Integration row in database")
			.hasSize(1)
			.element(0)
			.satisfies(r -> {
				Map<String, Object> props = JsonUtils.getStringMap(r.get("sprops").toString());
				then(props)
					.as("OAuth state property removed")
					.isEmpty()
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void saveOAuthAuthorizationState_removeProp_whenNotExpected() {
		// GIVEN
		final String initialState = randomString();
		CloudIntegrationConfiguration conf = newCloudIntegrationConfiguration(userId, randomString(),
				randomString(), Map.of(OAUTH_STATE_SETTING, initialState));
		UserLongCompositePK id = dao.create(userId, conf);

		// WHEN
		boolean result = dao.saveOAuthAuthorizationState(id, null, randomString());

		// THEN
		then(result).as("Record NOT updated with expectedState does not match").isFalse();

		var rows = CinJdbcTestUtils.allCloudIntegrationConfigurationData(jdbcTemplate);

		// @formatter:off
		then(rows)
			.as("Integration row in database")
			.hasSize(1)
			.element(0)
			.satisfies(r -> {
				Map<String, Object> props = JsonUtils.getStringMap(r.get("sprops").toString());
				then(props)
					.as("OAuth state property preserved")
					.hasSize(1)
					.as("OAuth state property unchanged")
					.containsEntry(OAUTH_STATE_SETTING, initialState)
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void mergeServiceProperties_merge() {
		// GIVEN
		CloudIntegrationConfiguration conf = newCloudIntegrationConfiguration(userId, randomString(),
				randomString(), Map.of("foo", randomString()));
		UserLongCompositePK id = dao.create(userId, conf);

		final Map<String, Object> newProps = Map.of("bim", randomString(), "baz", randomString());

		// WHEN
		boolean result = dao.mergeServiceProperties(id, newProps);

		// THEN
		then(result).as("Record updated").isTrue();

		var rows = CinJdbcTestUtils.allCloudIntegrationConfigurationData(jdbcTemplate);

		// @formatter:off
		then(rows)
			.as("Integration row in database")
			.hasSize(1)
			.element(0)
			.satisfies(r -> {
				Map<String, Object> props = JsonUtils.getStringMap(r.get("sprops").toString());
				then(props)
					.as("OAuth state property is merged old with new")
					.isEqualTo(Map.of(
						"foo", conf.getServiceProperties().get("foo"),
						"bim", newProps.get("bim"),
						"baz", newProps.get("baz")
					))
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void mergeServiceProperties_replace() {
		// GIVEN
		CloudIntegrationConfiguration conf = newCloudIntegrationConfiguration(userId, randomString(),
				randomString(),
				Map.of("foo", randomString(), "baz", randomString(), "other", randomString()));
		UserLongCompositePK id = dao.create(userId, conf);

		final Map<String, Object> newProps = Map.of("foo", randomString(), "baz", randomString());

		// WHEN
		boolean result = dao.mergeServiceProperties(id, newProps);

		// THEN
		then(result).as("Record updated").isTrue();

		var rows = CinJdbcTestUtils.allCloudIntegrationConfigurationData(jdbcTemplate);

		// @formatter:off
		then(rows)
			.as("Integration row in database")
			.hasSize(1)
			.element(0)
			.satisfies(r -> {
				Map<String, Object> props = JsonUtils.getStringMap(r.get("sprops").toString());
				then(props)
					.as("OAuth state property is merged old with new")
					.isEqualTo(Map.of(
						"other", conf.getServiceProperties().get("other"),
						"foo", newProps.get("foo"),
						"baz", newProps.get("baz")
					))
					;
			})
			;
		// @formatter:on
	}

	@Test
	public void mergeServiceProps_mode_simple() {
		// GIVEN
		CloudIntegrationConfiguration conf = newCloudIntegrationConfiguration(userId, randomString(),
				randomString(),
				Map.of("foo", randomString(), "baz", randomString(), "other", randomString()));
		UserLongCompositePK id = dao.create(userId, conf);

		final Map<String, Object> newProps = Map.of("foo", randomString(), "baz", randomString());

		// WHEN
		final Map<String, Object> result = dao.mergeServiceProperties(id, MergeMode.Simple, newProps);

		// THEN
		// @formatter:off
		then(result)
			.as("Record updated")
			.isNotNull()
			.as("Service properties are merged")
			.containsExactlyInAnyOrderEntriesOf(Map.of(
				"other", conf.getServiceProperties().get("other"),
				"foo", newProps.get("foo"),
				"baz", newProps.get("baz")
			))
			;
		// @formatter:on
	}

	@Test
	public void mergeServiceProps_mode_recursive() {
		// GIVEN
		final String n1 = randomString();
		final String n2 = randomString();

		// @formatter:off
		CloudIntegrationConfiguration conf = newCloudIntegrationConfiguration(userId, randomString(),
				randomString(), Map.of(
						"foo", randomString(),
						"bar", randomString(),
						"obj", Map.of(
								"n1", n1
							),
						"ary", List.of("a1")
				));
		UserLongCompositePK id = dao.create(userId, conf);

		final Map<String, Object> newProps = Map.of(
				"foo", randomString(),
				"baz", randomString(),
				"obj", Map.of(
						"n2", n2
					),
				"ary", List.of("a2")
			);
		// @formatter:on

		// WHEN
		final Map<String, Object> result = dao.mergeServiceProperties(id, MergeMode.RecursiveObjects,
				newProps);

		// THEN
		// @formatter:off
		then(result)
			.as("Record updated")
			.isNotNull()
			.as("Service properties are merged, with recursive objects")
			.containsExactlyInAnyOrderEntriesOf(Map.of(
				"foo", newProps.get("foo"),
				"bar", conf.getServiceProperties().get("bar"),
				"baz", newProps.get("baz"),
				"obj", Map.of(
						"n1", n1,
						"n2", n2
					),
				"ary", List.of("a2")
			))
			;
		// @formatter:on
	}

	@Test
	public void mergeServiceProps_mode_recursiveArrays() {
		// GIVEN
		final String n1 = randomString();
		final String n2 = randomString();

		// @formatter:off
		CloudIntegrationConfiguration conf = newCloudIntegrationConfiguration(userId, randomString(),
				randomString(), Map.of(
						"foo", randomString(),
						"bar", randomString(),
						"obj", Map.of(
								"n1", n1
							),
						"ary", List.of("a1")
				));
		UserLongCompositePK id = dao.create(userId, conf);

		final Map<String, Object> newProps = Map.of(
				"foo", randomString(),
				"baz", randomString(),
				"obj", Map.of(
						"n2", n2
					),
				"ary", List.of("a2")
			);
		// @formatter:on

		// WHEN
		final Map<String, Object> result = dao.mergeServiceProperties(id,
				MergeMode.RecursiveObjectsAndArrays, newProps);

		// THEN
		// @formatter:off
		then(result)
			.as("Record updated")
			.isNotNull()
			.as("Service properties are merged, with recursive objects and arrays")
			.containsExactlyInAnyOrderEntriesOf(Map.of(
				"foo", newProps.get("foo"),
				"bar", conf.getServiceProperties().get("bar"),
				"baz", newProps.get("baz"),
				"obj", Map.of(
						"n1", n1,
						"n2", n2
					),
				"ary", List.of("a1", "a2")
			))
			;
		// @formatter:on
	}

}
