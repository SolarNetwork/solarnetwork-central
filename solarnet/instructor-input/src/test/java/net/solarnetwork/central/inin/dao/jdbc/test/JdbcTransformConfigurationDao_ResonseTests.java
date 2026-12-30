/* ==================================================================
 * JdbcTransformConfigurationDao_ResponseTests.java - 21/02/2024 1:47:35 pm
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

package net.solarnetwork.central.inin.dao.jdbc.test;

import static net.solarnetwork.central.inin.dao.jdbc.test.InstructionInputJdbcTestUtils.allResponseTransformConfigurationData;
import static net.solarnetwork.central.inin.dao.jdbc.test.InstructionInputJdbcTestUtils.newResponseTransformConfiguration;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.InstanceOfAssertFactories.list;
import static org.assertj.core.api.InstanceOfAssertFactories.map;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.inin.dao.BasicFilter;
import net.solarnetwork.central.inin.dao.jdbc.JdbcTransformConfigurationDao;
import net.solarnetwork.central.inin.dao.jdbc.JdbcTransformConfigurationDao.JdbcResponseTransformConfigurationDao;
import net.solarnetwork.central.inin.domain.TransformConfiguration.ResponseTransformConfiguration;
import net.solarnetwork.central.inin.domain.TransformPhase;
import net.solarnetwork.central.test.AbstractJUnit5JdbcDaoTestSupport;
import net.solarnetwork.central.test.CommonDbTestUtils;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.dao.Entity;
import net.solarnetwork.dao.FilterResults;

/**
 * Test cases for the {@link JdbcTransformConfigurationDao} class using
 * {@link TransformPhase#Response}.
 *
 * @author matt
 * @version 1.1
 */
public class JdbcTransformConfigurationDao_ResonseTests extends AbstractJUnit5JdbcDaoTestSupport {

	private JdbcResponseTransformConfigurationDao dao;
	private Long userId;

	private ResponseTransformConfiguration last;

	@BeforeEach
	public void setup() {
		dao = new JdbcResponseTransformConfigurationDao(jdbcTemplate);
		userId = CommonDbTestUtils.insertUser(jdbcTemplate);
	}

	@Test
	public void entityKey() {
		UserLongCompositePK id = new UserLongCompositePK(randomLong(), randomLong());
		ResponseTransformConfiguration result = dao.entityKey(id);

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
		ResponseTransformConfiguration conf = newResponseTransformConfiguration(userId, randomString(),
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

		List<Map<String, Object>> data = allResponseTransformConfigurationData(jdbcTemplate);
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
			.containsEntry("cname", conf.getName())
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
		ResponseTransformConfiguration result = dao.get(last.getId());

		// THEN
		then(result).as("Retrieved entity matches source").isEqualTo(last);
	}

	@Test
	public void update() {
		// GIVEN
		insert();

		// WHEN
		ResponseTransformConfiguration conf = last.copyWithId(last.getId());
		conf.setEnabled(false);
		conf.setModified(Instant.now().plusMillis(474));
		conf.setName(randomString());
		conf.setServiceIdentifier(randomString());

		Map<String, Object> props = Map.of("bar", "foo");
		conf.setServiceProps(props);

		UserLongCompositePK result = dao.save(conf);
		ResponseTransformConfiguration updated = dao.get(result);

		// THEN
		List<Map<String, Object>> data = allResponseTransformConfigurationData(jdbcTemplate);
		then(data).as("Table has 1 row").hasSize(1);
		// @formatter:off
		then(updated).as("Retrieved entity matches updated source")
			.isEqualTo(conf)
			.as("Entity saved updated values")
			.matches(c -> c.isSameAs(updated));
		// @formatter:on
	}

	@Test
	public void delete() {
		// GIVEN
		insert();

		// WHEN
		dao.delete(last);

		// THEN
		List<Map<String, Object>> data = allResponseTransformConfigurationData(jdbcTemplate);
		then(data).as("Row deleted from db").isEmpty();
	}

	@Test
	public void findForUser() throws Exception {
		// GIVEN
		final int count = 3;
		final int userCount = 3;
		final List<Long> userIds = new ArrayList<>(userCount);
		final List<ResponseTransformConfiguration> confs = new ArrayList<>(count);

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

				ResponseTransformConfiguration conf = newResponseTransformConfiguration(userId,
						randomString(), randomString(), props);
				UserLongCompositePK id = dao.create(userId, conf);
				conf = conf.copyWithId(id);
				confs.add(conf);
			}
		}

		// WHEN
		final Long userId = userIds.get(1);
		Collection<ResponseTransformConfiguration> results = dao.findAll(userId, null);

		// THEN
		ResponseTransformConfiguration[] expected = confs.stream()
				.filter(e -> userId.equals(e.getUserId()))
				.toArray(ResponseTransformConfiguration[]::new);
		then(results).as("Results for single user returned").contains(expected);
	}

	@Test
	public void findFiltered_forUser() throws Exception {
		// GIVEN
		final int count = 3;
		final int userCount = 3;
		final List<Long> userIds = new ArrayList<>(userCount);
		final List<ResponseTransformConfiguration> confs = new ArrayList<>(count);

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

				ResponseTransformConfiguration conf = newResponseTransformConfiguration(userId,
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
		FilterResults<ResponseTransformConfiguration, UserLongCompositePK> results = dao
				.findFiltered(filter);

		// THEN
		ResponseTransformConfiguration[] expected = confs.stream()
				.filter(e -> userId.equals(e.getUserId()))
				.toArray(ResponseTransformConfiguration[]::new);
		then(results).as("Results for single user returned").contains(expected);
	}

	@Test
	public void tokenId() {
		// GIVEN
		ResponseTransformConfiguration conf = newResponseTransformConfiguration(userId, randomString(),
				randomString(), null);
		conf.setTokenId(randomString());

		// WHEN
		ResponseTransformConfiguration created = dao.get(dao.create(userId, conf));

		ResponseTransformConfiguration update = created.copyWithId(created.id());
		update.setTokenId(randomString());
		ResponseTransformConfiguration updated = dao.get(dao.save(update));

		update.setTokenId(null);
		ResponseTransformConfiguration removed = dao.get(dao.save(update));

		// THEN
		// @formatter:off
		then(created)
			.as("Token ID created")
			.returns(conf.getTokenId(), from(ResponseTransformConfiguration::getTokenId))
			;
		then(updated)
			.as("Token ID updated")
			.doesNotReturn(null, from(ResponseTransformConfiguration::getTokenId))
			.doesNotReturn(conf.getTokenId(), from(ResponseTransformConfiguration::getTokenId))
			;
		then(removed)
			.as("Token ID removed")
			.returns(null, from(ResponseTransformConfiguration::getTokenId))
			;
		// @formatter:on
	}

}
