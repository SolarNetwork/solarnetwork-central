/* ==================================================================
 * JdbcEndpointConfigurationDaoTests.java - 21/02/2024 3:38:11 pm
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

import static java.util.UUID.randomUUID;
import static net.solarnetwork.central.inin.dao.jdbc.test.InstructionInputJdbcTestUtils.allEndpointConfigurationData;
import static net.solarnetwork.central.inin.dao.jdbc.test.InstructionInputJdbcTestUtils.newEndpointConfiguration;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.assertj.core.api.InstanceOfAssertFactories.list;
import static org.assertj.core.api.InstanceOfAssertFactories.map;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.central.inin.dao.BasicFilter;
import net.solarnetwork.central.inin.dao.jdbc.JdbcEndpointConfigurationDao;
import net.solarnetwork.central.inin.dao.jdbc.JdbcTransformConfigurationDao.JdbcRequestTransformConfigurationDao;
import net.solarnetwork.central.inin.dao.jdbc.JdbcTransformConfigurationDao.JdbcResponseTransformConfigurationDao;
import net.solarnetwork.central.inin.domain.EndpointConfiguration;
import net.solarnetwork.central.inin.domain.TransformConfiguration.RequestTransformConfiguration;
import net.solarnetwork.central.inin.domain.TransformConfiguration.ResponseTransformConfiguration;
import net.solarnetwork.central.security.SecurityTokenStatus;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.test.AbstractJUnit5JdbcDaoTestSupport;
import net.solarnetwork.central.test.CommonDbTestUtils;
import net.solarnetwork.dao.Entity;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.dao.jdbc.CommonJdbcUtils;

/**
 * Test cases for the {@link JdbcEndpointConfigurationDao} class.
 *
 * @author matt
 * @version 1.3
 */
public class JdbcEndpointConfigurationDaoTests extends AbstractJUnit5JdbcDaoTestSupport {

	private JdbcEndpointConfigurationDao dao;
	private Long userId;
	private JdbcRequestTransformConfigurationDao reqTransformDao;
	private JdbcResponseTransformConfigurationDao resTransformDao;

	private EndpointConfiguration last;

	@BeforeEach
	public void setup() {
		dao = new JdbcEndpointConfigurationDao(jdbcTemplate);
		userId = CommonDbTestUtils.insertUser(jdbcTemplate);
		reqTransformDao = new JdbcRequestTransformConfigurationDao(jdbcTemplate);
		resTransformDao = new JdbcResponseTransformConfigurationDao(jdbcTemplate);
	}

	@Test
	public void entityKey() {
		UserUuidPK id = new UserUuidPK(randomLong(), randomUUID());
		EndpointConfiguration result = dao.entityKey(id);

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
		EndpointConfiguration conf = newEndpointConfiguration(userId, randomUUID(), randomString(),
				new Long[] { randomLong() }, null, null);

		// WHEN
		UserUuidPK result = dao.create(userId, conf);

		// THEN

		// @formatter:off
		then(result).as("Primary key")
			.isNotNull()
			.as("User ID as provided")
			.returns(userId, UserUuidPK::getUserId)
			.as("ID generated")
			.doesNotReturn(null, UserUuidPK::getUuid)
			;

		List<Map<String, Object>> data = allEndpointConfigurationData(jdbcTemplate);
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
			.as("Row enabled")
			.containsEntry("enabled", conf.isEnabled())
			.as("Row name")
			.containsEntry("cname", conf.getName())
			.as("Row node ID")
			.hasEntrySatisfying("node_ids", o -> {
				Long[] ids = CommonJdbcUtils.arrayValue(o);
				then(ids)
					.as("Row node_ids")
					.contains(conf.getNodeIds().toArray(Long[]::new))
					;
			})
			.as("No request transform ID")
			.containsEntry("req_xform_id", null)
			.as("No response transform ID")
			.containsEntry("res_xform_id", null)
			.as("Row max execute secs")
			.containsEntry("max_exec_secs", conf.getMaxExecutionSeconds())
			.as("No request type")
			.containsEntry("req_type", null)
			.as("No response type")
			.containsEntry("res_type", null)
			;
		// @formatter:on
		last = conf.copyWithId(result);
	}

	@Test
	public void insert_generateUuid() {
		// GIVEN
		EndpointConfiguration conf = newEndpointConfiguration(userId, UserUuidPK.UNASSIGNED_UUID_ID,
				randomString(), new Long[] { randomLong() }, null, null);

		// WHEN
		UserUuidPK result = dao.create(userId, conf);

		// THEN

		// @formatter:off
		then(result).as("Primary key")
			.isNotNull()
			.as("User ID as provided")
			.returns(userId, UserUuidPK::getUserId)
			.as("ID generated")
			.doesNotReturn(null, UserUuidPK::getUuid)
			.as("UUID not unassigned value")
			.doesNotReturn(UserUuidPK.UNASSIGNED_UUID_ID, UserUuidPK::getUuid)
			;

		List<Map<String, Object>> data = allEndpointConfigurationData(jdbcTemplate);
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
			.as("Row enabled")
			.containsEntry("enabled", conf.isEnabled())
			.as("Row name")
			.containsEntry("cname", conf.getName())
			.as("Row node ID")
			.hasEntrySatisfying("node_ids", o -> {
				Long[] ids = CommonJdbcUtils.arrayValue(o);
				then(ids)
					.as("Row node_ids")
					.contains(conf.getNodeIds().toArray(Long[]::new))
					;
			})
			.as("No request transform ID")
			.containsEntry("req_xform_id", null)
			.as("No response transform ID")
			.containsEntry("res_xform_id", null)
			.as("Row max execute secs")
			.containsEntry("max_exec_secs", conf.getMaxExecutionSeconds())
			.as("No request type")
			.containsEntry("req_type", null)
			.as("No response type")
			.containsEntry("res_type", null)
			;
		// @formatter:on
		last = conf.copyWithId(result);
	}

	@Test
	public void insert_withTransforms() {
		// GIVEN
		RequestTransformConfiguration reqXform = InstructionInputJdbcTestUtils
				.newRequestTransformConfiguration(userId, randomString(), randomString(), null);
		reqXform = reqTransformDao.get(reqTransformDao.create(userId, reqXform));

		ResponseTransformConfiguration resXform = InstructionInputJdbcTestUtils
				.newResponseTransformConfiguration(userId, randomString(), randomString(), null);
		resXform = resTransformDao.get(resTransformDao.create(userId, resXform));

		EndpointConfiguration conf = newEndpointConfiguration(userId, randomUUID(), randomString(),
				new Long[] { randomLong() }, reqXform.getTransformId(), resXform.getTransformId());

		// WHEN
		UserUuidPK result = dao.create(userId, conf);

		// THEN

		// @formatter:off
		then(result).as("Primary key")
			.isNotNull()
			.as("User ID as provided")
			.returns(userId, UserUuidPK::getUserId)
			.as("ID generated")
			.doesNotReturn(null, UserUuidPK::getUuid)
			;

		List<Map<String, Object>> data = allEndpointConfigurationData(jdbcTemplate);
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
			.as("Row enabled")
			.containsEntry("enabled", conf.isEnabled())
			.as("Row name")
			.containsEntry("cname", conf.getName())
			.as("Row node ID")
			.hasEntrySatisfying("node_ids", o -> {
				Long[] ids = CommonJdbcUtils.arrayValue(o);
				then(ids)
					.as("Row node_ids")
					.contains(conf.getNodeIds().toArray(Long[]::new))
					;
			})
			.as("Row request transform ID")
			.containsEntry("req_xform_id", conf.getRequestTransformId())
			.as("Row response transform ID")
			.containsEntry("res_xform_id", conf.getResponseTransformId())
			.as("Row max execute secs")
			.containsEntry("max_exec_secs", conf.getMaxExecutionSeconds())
			.as("No request type")
			.containsEntry("req_type", null)
			.as("No response type")
			.containsEntry("res_type", null)
			;
		// @formatter:on
		last = conf.copyWithId(result);
	}

	@Test
	public void insert_withUserMetadataPath() {
		// GIVEN
		EndpointConfiguration conf = newEndpointConfiguration(userId, randomUUID(), randomString(),
				new Long[] { randomLong() }, null, null);
		conf.setUserMetadataPath("/pm/foo/bar");

		// WHEN
		UserUuidPK result = dao.create(userId, conf);

		// THEN

		// @formatter:off
		then(result).as("Primary key")
			.isNotNull()
			.as("User ID as provided")
			.returns(userId, UserUuidPK::getUserId)
			.as("ID generated")
			.doesNotReturn(null, UserUuidPK::getUuid)
			;

		List<Map<String, Object>> data = allEndpointConfigurationData(jdbcTemplate);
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
			.as("Row enabled")
			.containsEntry("enabled", conf.isEnabled())
			.as("Row name")
			.containsEntry("cname", conf.getName())
			.as("Row node ID")
			.hasEntrySatisfying("node_ids", o -> {
				Long[] ids = CommonJdbcUtils.arrayValue(o);
				then(ids)
					.as("Row node_ids")
					.contains(conf.getNodeIds().toArray(Long[]::new))
					;
			})
			.as("No request transform ID")
			.containsEntry("req_xform_id", null)
			.as("No response transform ID")
			.containsEntry("res_xform_id", null)
			.as("Row max execute secs")
			.containsEntry("max_exec_secs", conf.getMaxExecutionSeconds())
			.as("Row user metadata path")
			.containsEntry("user_meta_path", conf.getUserMetadataPath())
			.as("No request type")
			.containsEntry("req_type", null)
			.as("No response type")
			.containsEntry("res_type", null)
			;
		// @formatter:on
		last = conf.copyWithId(result);
	}

	@Test
	public void insert_withContentTypes() {
		// GIVEN
		EndpointConfiguration conf = newEndpointConfiguration(userId, randomUUID(), randomString(),
				new Long[] { randomLong() }, null, null);
		conf.setRequestContentType("foo/bar");
		conf.setResponseContentType("bim/bam");

		// WHEN
		UserUuidPK result = dao.create(userId, conf);

		// THEN

		// @formatter:off
		then(result).as("Primary key")
			.isNotNull()
			.as("User ID as provided")
			.returns(userId, UserUuidPK::getUserId)
			.as("ID generated")
			.doesNotReturn(null, UserUuidPK::getUuid)
			;

		List<Map<String, Object>> data = allEndpointConfigurationData(jdbcTemplate);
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
			.as("Row enabled")
			.containsEntry("enabled", conf.isEnabled())
			.as("Row name")
			.containsEntry("cname", conf.getName())
			.as("Row node ID")
			.hasEntrySatisfying("node_ids", o -> {
				Long[] ids = CommonJdbcUtils.arrayValue(o);
				then(ids)
					.as("Row node_ids")
					.contains(conf.getNodeIds().toArray(Long[]::new))
					;
			})
			.as("No request transform ID")
			.containsEntry("req_xform_id", null)
			.as("No response transform ID")
			.containsEntry("res_xform_id", null)
			.as("Row max execute secs")
			.containsEntry("max_exec_secs", conf.getMaxExecutionSeconds())
			.as("Row user metadata path")
			.containsEntry("user_meta_path", conf.getUserMetadataPath())
			.as("Request type")
			.containsEntry("req_type", conf.getRequestContentType())
			.as("Response type")
			.containsEntry("res_type", conf.getResponseContentType())
			;
		// @formatter:on
		last = conf.copyWithId(result);
	}

	@Test
	public void save_insert() {
		// GIVEN
		EndpointConfiguration conf = newEndpointConfiguration(userId, randomUUID(), randomString(),
				new Long[] { randomLong() }, null, null);

		// WHEN
		UserUuidPK result = dao.save(conf);

		// THEN

		// @formatter:off
		then(result).as("Primary key")
			.isNotNull()
			.as("User ID as provided")
			.returns(userId, UserUuidPK::getUserId)
			.as("ID generated")
			.doesNotReturn(null, UserUuidPK::getUuid)
			;

		List<Map<String, Object>> data = allEndpointConfigurationData(jdbcTemplate);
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
			.as("Row enabled")
			.containsEntry("enabled", conf.isEnabled())
			.as("Row name")
			.containsEntry("cname", conf.getName())
			.as("Row node ID")
			.hasEntrySatisfying("node_ids", o -> {
				Long[] ids = CommonJdbcUtils.arrayValue(o);
				then(ids)
					.as("Row node_ids")
					.contains(conf.getNodeIds().toArray(Long[]::new))
					;
			})
			.as("No request transform ID")
			.containsEntry("req_xform_id", null)
			.as("No response transform ID")
			.containsEntry("res_xform_id", null)
			.as("Row max execute secs")
			.containsEntry("max_exec_secs", conf.getMaxExecutionSeconds())
			.as("No request type")
			.containsEntry("req_type", null)
			.as("No response type")
			.containsEntry("res_type", null)
			;
		// @formatter:on
		last = conf.copyWithId(result);
	}

	@Test
	public void save_generateUuid() {
		// GIVEN
		EndpointConfiguration conf = newEndpointConfiguration(userId, UserUuidPK.UNASSIGNED_UUID_ID,
				randomString(), new Long[] { randomLong() }, null, null);

		// WHEN
		UserUuidPK result = dao.save(conf);

		// THEN

		// @formatter:off
		then(result).as("Primary key")
			.isNotNull()
			.as("User ID as provided")
			.returns(userId, UserUuidPK::getUserId)
			.as("ID generated")
			.doesNotReturn(null, UserUuidPK::getUuid)
			.as("UUID not unassigned value")
			.doesNotReturn(UserUuidPK.UNASSIGNED_UUID_ID, UserUuidPK::getUuid)
			;

		List<Map<String, Object>> data = allEndpointConfigurationData(jdbcTemplate);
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
			.as("Row enabled")
			.containsEntry("enabled", conf.isEnabled())
			.as("Row name")
			.containsEntry("cname", conf.getName())
			.as("Row node ID")
			.hasEntrySatisfying("node_ids", o -> {
				Long[] ids = CommonJdbcUtils.arrayValue(o);
				then(ids)
					.as("Row node_ids")
					.contains(conf.getNodeIds().toArray(Long[]::new))
					;
			})
			.as("No request transform ID")
			.containsEntry("req_xform_id", null)
			.as("No response transform ID")
			.containsEntry("res_xform_id", null)
			.as("Row max execute secs")
			.containsEntry("max_exec_secs", conf.getMaxExecutionSeconds())
			.as("No request type")
			.containsEntry("req_type", null)
			.as("No response type")
			.containsEntry("res_type", null)
			;
		// @formatter:on
		last = conf.copyWithId(result);
	}

	@Test
	public void get() {
		// GIVEN
		insert();

		// WHEN
		EndpointConfiguration result = dao.get(last.getId());

		// THEN
		// @formatter:off
		then(result)
			.as("Retrieved entity matches source")
			.isEqualTo(last)
			.as("Entity values retrieved")
			.matches(c -> c.isSameAs(last))
			;
		// @formatter:on
	}

	@Test
	public void get_withTransforms() {
		// GIVEN
		insert_withTransforms();

		// WHEN
		EndpointConfiguration result = dao.get(last.getId());

		// THEN
		// @formatter:off
		then(result)
			.as("Retrieved entity matches source")
			.isEqualTo(last)
			.as("Entity values retrieved")
			.matches(c -> c.isSameAs(last))
			;
		// @formatter:on
	}

	@Test
	public void get_withUserMetadataPath() {
		// GIVEN
		insert_withUserMetadataPath();

		// WHEN
		EndpointConfiguration result = dao.get(last.getId());

		// THEN
		// @formatter:off
		then(result)
			.as("Retrieved entity matches source")
			.isEqualTo(last)
			.as("Entity values retrieved")
			.matches(c -> c.isSameAs(last))
			;
		// @formatter:on
	}

	@Test
	public void get_withContentType() {
		// GIVEN
		insert_withContentTypes();

		// WHEN
		EndpointConfiguration result = dao.get(last.getId());

		// THEN
		// @formatter:off
		then(result)
			.as("Retrieved entity matches source")
			.isEqualTo(last)
			.as("Entity values retrieved")
			.matches(c -> c.isSameAs(last))
			;
		// @formatter:on
	}

	@Test
	public void update() {
		// GIVEN
		insert();

		// WHEN
		EndpointConfiguration conf = last.copyWithId(last.getId());
		conf.setEnabled(false);
		conf.setModified(Instant.now().plusMillis(474));
		conf.setName(randomString());
		conf.setNodeIds(Set.of(randomLong()));
		conf.setMaxExecutionSeconds(123);
		conf.setRequestContentType("foo/bar");
		conf.setResponseContentType("bim/bam");

		UserUuidPK result = dao.save(conf);
		EndpointConfiguration updated = dao.get(result);

		// THEN
		List<Map<String, Object>> data = allEndpointConfigurationData(jdbcTemplate);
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
		List<Map<String, Object>> data = allEndpointConfigurationData(jdbcTemplate);
		then(data).as("Row deleted from db").isEmpty();
	}

	@Test
	public void findForUser() throws Exception {
		// GIVEN
		final int count = 3;
		final int userCount = 3;
		final List<Long> userIds = new ArrayList<>(userCount);
		final List<EndpointConfiguration> confs = new ArrayList<>(count);

		for ( int i = 0; i < count; i++ ) {
			for ( int u = 0; u < userCount; u++ ) {
				Long userId;
				if ( i == 0 ) {
					userId = CommonDbTestUtils.insertUser(jdbcTemplate);
					userIds.add(userId);
				} else {
					userId = userIds.get(u);
				}

				EndpointConfiguration conf = newEndpointConfiguration(userId, randomUUID(),
						randomString(), new Long[] { randomLong() }, null, null);
				UserUuidPK id = dao.create(userId, conf);
				conf = conf.copyWithId(id);
				confs.add(conf);
			}
		}

		// WHEN
		final Long userId = userIds.get(1);
		Collection<EndpointConfiguration> results = dao.findAll(userId, null);

		// THEN
		EndpointConfiguration[] expected = confs.stream().filter(e -> userId.equals(e.getUserId()))
				.toArray(EndpointConfiguration[]::new);
		then(results).as("Results for single user returned").contains(expected);
	}

	@Test
	public void findFiltered_forUser() throws Exception {
		// GIVEN
		final int count = 3;
		final int userCount = 3;
		final List<Long> userIds = new ArrayList<>(userCount);
		final List<EndpointConfiguration> confs = new ArrayList<>(count);

		for ( int i = 0; i < count; i++ ) {
			for ( int u = 0; u < userCount; u++ ) {
				Long userId;
				if ( i == 0 ) {
					userId = CommonDbTestUtils.insertUser(jdbcTemplate);
					userIds.add(userId);
				} else {
					userId = userIds.get(u);
				}

				EndpointConfiguration conf = newEndpointConfiguration(userId, randomUUID(),
						randomString(), new Long[] { randomLong() }, null, null);
				UserUuidPK id = dao.create(userId, conf);
				conf = conf.copyWithId(id);
				confs.add(conf);
			}
		}

		// WHEN
		final Long userId = userIds.get(1);
		final BasicFilter filter = new BasicFilter();
		filter.setUserId(userId);
		FilterResults<EndpointConfiguration, UserUuidPK> results = dao.findFiltered(filter);

		// THEN
		EndpointConfiguration[] expected = confs.stream().filter(e -> userId.equals(e.getUserId()))
				.toArray(EndpointConfiguration[]::new);
		then(results).as("Results for single user returned").contains(expected);
	}

	@Test
	public void updateEnabledStatus() throws Exception {
		// GIVEN
		final int count = 2;
		final int userCount = 2;
		final List<Long> userIds = new ArrayList<>(userCount);
		final List<EndpointConfiguration> confs = new ArrayList<>(count);

		for ( int i = 0; i < count; i++ ) {
			for ( int u = 0; u < userCount; u++ ) {
				Long userId;
				if ( i == 0 ) {
					userId = CommonDbTestUtils.insertUser(jdbcTemplate);
					userIds.add(userId);
				} else {
					userId = userIds.get(u);
				}

				EndpointConfiguration conf = newEndpointConfiguration(userId, randomUUID(),
						randomString(), new Long[] { randomLong() }, null, null);
				UserUuidPK id = dao.create(userId, conf);
				conf = conf.copyWithId(id);
				confs.add(conf);
			}
		}

		// WHEN
		final EndpointConfiguration conf = confs.get(1);
		final BasicFilter filter = new BasicFilter();
		filter.setEndpointId(conf.getEndpointId());
		int result = dao.updateEnabledStatus(conf.getUserId(), filter, false);

		// THEN
		then(result).as("One row updated").isEqualTo(1);

		EndpointConfiguration updated = dao.get(conf.getId());
		then(updated).as("Enabled status updated").returns(false, EndpointConfiguration::isEnabled);
	}

	@Test
	public void updateEnabledStatus_forUser() throws Exception {
		// GIVEN
		final int count = 2;
		final int userCount = 2;
		final List<Long> userIds = new ArrayList<>(userCount);
		final List<EndpointConfiguration> confs = new ArrayList<>(count);

		for ( int i = 0; i < count; i++ ) {
			for ( int u = 0; u < userCount; u++ ) {
				Long userId;
				if ( i == 0 ) {
					userId = CommonDbTestUtils.insertUser(jdbcTemplate);
					userIds.add(userId);
				} else {
					userId = userIds.get(u);
				}

				EndpointConfiguration conf = newEndpointConfiguration(userId, randomUUID(),
						randomString(), new Long[] { randomLong() }, null, null);
				UserUuidPK id = dao.create(userId, conf);
				conf = conf.copyWithId(id);
				confs.add(conf);
			}
		}

		// WHEN
		final Long userId = userIds.get(1);
		int result = dao.updateEnabledStatus(userId, null, false);

		// THEN
		then(result).as("All rows for user updated").isEqualTo(count);

		List<Map<String, Object>> data = allEndpointConfigurationData(jdbcTemplate);
		for ( var row : data ) {
			Long rowUserId = (Long) row.get("user_id");
			if ( rowUserId.equals(userId) ) {
				then(row).as("Updated enabled for user").containsEntry("enabled", false);
			} else {
				then(row).as("Did not update enabled for other user").containsEntry("enabled", true);

			}
		}
	}

	@Test
	public void tokenId() {
		// GIVEN
		EndpointConfiguration conf = newEndpointConfiguration(userId, UUID.randomUUID(), randomString(),
				new Long[] { randomLong() }, null, null);
		conf.setTokenId(insertToken());

		// WHEN
		EndpointConfiguration created = dao.get(dao.create(userId, conf));

		EndpointConfiguration update = created.copyWithId(created.id());
		update.setTokenId(insertToken());
		EndpointConfiguration updated = dao.get(dao.save(update));

		update.setTokenId(null);
		EndpointConfiguration removed = dao.get(dao.save(update));

		// THEN
		// @formatter:off
		then(created)
			.as("Token ID created")
			.returns(conf.getTokenId(), from(EndpointConfiguration::getTokenId))
			;
		then(updated)
			.as("Token ID updated")
			.doesNotReturn(null, from(EndpointConfiguration::getTokenId))
			.doesNotReturn(conf.getTokenId(), from(EndpointConfiguration::getTokenId))
			;
		then(removed)
			.as("Token ID removed")
			.returns(null, from(EndpointConfiguration::getTokenId))
			;
		// @formatter:on
	}

	private String insertToken() {
		final String tokenId = randomString(20);
		CommonDbTestUtils.insertSecurityToken(jdbcTemplate, tokenId, randomString(), userId,
				SecurityTokenStatus.Active, SecurityTokenType.User, null);
		return tokenId;
	}

	private int deleteToken(String tokenId) {
		return jdbcTemplate.update("DELETE FROM solaruser.user_auth_token WHERE auth_token = ?",
				tokenId);
	}

	private EndpointConfiguration createWithToken(String tokenId) {
		EndpointConfiguration conf = newEndpointConfiguration(userId, UUID.randomUUID(), randomString(),
				new Long[] { randomLong() }, null, null);
		conf.setTokenId(tokenId);
		return dao.get(dao.create(userId, conf));
	}

	@Test
	public void token_unknown() {
		// @formatter:off
		thenExceptionOfType(DataIntegrityViolationException.class)
			.as("Endpoint can not be saved with a token that does not exist")
			.isThrownBy(() -> createWithToken(randomString(20)))
			;
		// @formatter:on
	}

	@Test
	public void deleteToken_inUse() {
		// GIVEN
		final String tokenId = insertToken();
		createWithToken(tokenId);

		// THEN
		// @formatter:off
		thenExceptionOfType(DataIntegrityViolationException.class)
			.as("Token of an endpoint can not be deleted")
			.isThrownBy(() -> deleteToken(tokenId))
			;
		// @formatter:on
	}

	@Test
	public void deleteToken_notInUse() {
		// GIVEN
		final String tokenId = insertToken();
		final EndpointConfiguration endpoint = createWithToken(tokenId);

		// WHEN
		endpoint.setTokenId(null);
		dao.save(endpoint);

		// THEN
		then(deleteToken(tokenId)).as("Token can be deleted when no endpoint uses it").isOne();
	}

	@Test
	public void deleteUser_tokenInUse() {
		// GIVEN
		final EndpointConfiguration endpoint = createWithToken(insertToken());

		// WHEN
		jdbcTemplate.update("DELETE FROM solaruser.user_user WHERE id = ?", userId);

		// THEN
		then(dao.get(endpoint.id())).as("Account deleted with its tokens and endpoints").isNull();
	}

	@Test
	public void contentTypes_storedBlank() {
		// GIVEN
		EndpointConfiguration conf = newEndpointConfiguration(userId, UUID.randomUUID(), randomString(),
				new Long[] { randomLong() }, null, null);
		dao.save(conf);
		jdbcTemplate.update("UPDATE solardin.inin_endpoint SET req_type = '', res_type = ''");

		// WHEN
		EndpointConfiguration result = dao.get(conf.id());

		// THEN
		// @formatter:off
		then(result)
			.as("Blank request content type is none")
			.returns(null, from(EndpointConfiguration::getRequestContentType))
			.as("Blank response content type is none")
			.returns(null, from(EndpointConfiguration::getResponseContentType))
			;
		// @formatter:on
	}

}
