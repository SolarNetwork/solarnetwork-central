/* ==================================================================
 * DaoUserExportBizTests.java - 24/04/2018 10:41:30 AM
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

package net.solarnetwork.central.user.datum.export.biz.dao.test;

import static java.time.Instant.now;
import static net.solarnetwork.central.domain.UserLongCompositePK.unassignedEntityIdKey;
import static net.solarnetwork.central.security.SecurityTokenType.User;
import static net.solarnetwork.central.security.SecurityUtils.becomeToken;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.InstanceOfAssertFactories.array;
import static org.easymock.EasyMock.capture;
import static org.easymock.EasyMock.expect;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.easymock.Capture;
import org.easymock.EasyMock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import net.solarnetwork.central.datum.domain.AggregateGeneralNodeDatumFilter;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.export.domain.Configuration;
import net.solarnetwork.central.datum.export.domain.DataConfiguration;
import net.solarnetwork.central.datum.export.domain.ScheduleType;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.security.SecurityToken;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.user.dao.UserNodeDao;
import net.solarnetwork.central.user.datum.export.biz.UserExportBiz;
import net.solarnetwork.central.user.datum.export.biz.dao.DaoUserExportTaskBiz;
import net.solarnetwork.central.user.datum.export.dao.UserAdhocDatumExportTaskInfoDao;
import net.solarnetwork.central.user.datum.export.dao.UserDatumExportTaskInfoDao;
import net.solarnetwork.central.user.datum.export.domain.UserAdhocDatumExportTaskInfo;
import net.solarnetwork.central.user.datum.export.domain.UserDataConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportTaskInfo;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportTaskPK;

/**
 * Test cases for the {@link UserExportBiz} class.
 *
 * @author matt
 * @version 2.3
 */
public class DaoUserExportTaskBizTests {

	private static final Long TEST_USER_ID = -1L;
	private static final Long TEST_NODE_ID = -2L;
	private static final Long TEST_NODE_ID_2 = -3L;
	private static final AtomicLong ID_GENERATOR = new AtomicLong(-999L);

	private UserDatumExportTaskInfoDao taskDao;
	private UserAdhocDatumExportTaskInfoDao adhocTaskDao;
	private UserNodeDao userNodeDao;

	private DaoUserExportTaskBiz biz;

	@BeforeEach
	public void setup() {
		taskDao = EasyMock.createMock(UserDatumExportTaskInfoDao.class);
		adhocTaskDao = EasyMock.createMock(UserAdhocDatumExportTaskInfoDao.class);
		userNodeDao = EasyMock.createMock(UserNodeDao.class);

		biz = new DaoUserExportTaskBiz(taskDao, adhocTaskDao, userNodeDao);
	}

	private void replayAll() {
		EasyMock.replay(taskDao, adhocTaskDao, userNodeDao);
	}

	@AfterEach
	public void teardown() {
		EasyMock.verify(taskDao, adhocTaskDao, userNodeDao);
		SecurityUtils.removeAuthentication();
	}

	private UserDatumExportConfiguration createConfiguration() {
		final Long id = ID_GENERATOR.decrementAndGet();
		return new UserDatumExportConfiguration(new UserLongCompositePK(TEST_USER_ID, id), now(),
				"Config" + id, ScheduleType.Hourly, 0, now());
	}

	@Test
	public void submitTask() {
		// given
		UserDatumExportConfiguration config = createConfiguration();
		ZonedDateTime now = ZonedDateTime.now(config.zone());
		expect(userNodeDao.findNodeIdsForUser(TEST_USER_ID)).andReturn(Set.of(TEST_NODE_ID));

		Capture<UserDatumExportTaskInfo> taskCaptor = new Capture<>();

		ZonedDateTime exportDate = ScheduleType.Hourly.exportDate(now);
		expect(taskDao.save(capture(taskCaptor))).andReturn(new UserDatumExportTaskPK(TEST_USER_ID,
				ScheduleType.Hourly, exportDate.toInstant(), config.getConfigId()));

		// when
		replayAll();
		UserDatumExportTaskInfo task = biz.submitDatumExportConfiguration(config,
				exportDate.toInstant());

		// then
		// @formatter:off
		then(task)
			.as("Task created")
			.isNotNull()
			.as("Task user ID as provided")
			.returns(TEST_USER_ID, from(UserDatumExportTaskInfo::getUserId))
			.as("Task schedule as provided")
			.returns(ScheduleType.Hourly, from(UserDatumExportTaskInfo::getScheduleType))
			.as("Task export date as provided")
			.returns(exportDate.toInstant(), from(UserDatumExportTaskInfo::getExportDate))
			.as("No token copied, as configuration has none")
			.returns(null, from(UserDatumExportTaskInfo::getTokenId))
			.extracting(UserDatumExportTaskInfo::getConfig)
			.as("Configuration available")
			.isNotNull()
			.as("Configuration name as provided")
			.returns(config.getName(), from(Configuration::getName))
			.extracting(Configuration::getDataConfiguration)
			.as("Data configuration available")
			.isNotNull()
			.extracting(DataConfiguration::getDatumFilter)
			.as("DatumFilter available")
			.isNotNull()
			.as("Node ID populated in datum criteria")
			.returns(new Long[] { TEST_NODE_ID }, from(AggregateGeneralNodeDatumFilter::getNodeIds))
			.as("User ID populated in datum criteria")
			.returns(new Long[] { TEST_USER_ID }, from(AggregateGeneralNodeDatumFilter::getUserIds))
			;
		// @formatter:on
	}

	@Test
	public void submitTask_withConfigToken() {
		// given
		UserDatumExportConfiguration config = createConfiguration();
		final String tokenId = randomString();
		config.setTokenId(tokenId);
		ZonedDateTime now = ZonedDateTime.now(config.zone());
		expect(userNodeDao.findNodeIdsForUser(TEST_USER_ID)).andReturn(Set.of(TEST_NODE_ID));

		Capture<UserDatumExportTaskInfo> taskCaptor = new Capture<>();

		ZonedDateTime exportDate = ScheduleType.Hourly.exportDate(now);
		expect(taskDao.save(capture(taskCaptor))).andReturn(new UserDatumExportTaskPK(TEST_USER_ID,
				ScheduleType.Hourly, exportDate.toInstant(), config.getConfigId()));

		// when
		replayAll();
		UserDatumExportTaskInfo task = biz.submitDatumExportConfiguration(config,
				exportDate.toInstant());

		// then
		// @formatter:off
		then(taskCaptor.getValue())
			.as("Task saved with token copied from configuration")
			.returns(tokenId, from(UserDatumExportTaskInfo::getTokenId))
			;

		then(task)
			.as("Task created")
			.isNotNull()
			.as("Task token copied from configuration")
			.returns(tokenId, from(UserDatumExportTaskInfo::getTokenId))
			;
		// @formatter:on
	}

	@Test
	public void submitTask_sourceIdPattern() {
		// given
		UserDatumExportConfiguration config = createConfiguration();
		ZonedDateTime now = ZonedDateTime.now(config.zone());
		UserDataConfiguration dataConfig = new UserDataConfiguration(
				new UserLongCompositePK(TEST_USER_ID, ID_GENERATOR.decrementAndGet()), now(),
				randomString(), randomString());
		DatumFilterCommand filter = new DatumFilterCommand();
		filter.setSourceId("/test/**");
		dataConfig.setFilter(filter);
		config.setUserDataConfiguration(dataConfig);

		expect(userNodeDao.findNodeIdsForUser(TEST_USER_ID)).andReturn(Set.of(TEST_NODE_ID));

		ZonedDateTime exportDate = ScheduleType.Hourly.exportDate(now);

		Capture<UserDatumExportTaskInfo> taskCaptor = new Capture<>();

		expect(taskDao.save(capture(taskCaptor))).andReturn(new UserDatumExportTaskPK(TEST_USER_ID,
				ScheduleType.Hourly, exportDate.toInstant(), config.getConfigId()));

		// when
		replayAll();
		UserDatumExportTaskInfo task = biz.submitDatumExportConfiguration(config,
				exportDate.toInstant());

		// then
		// @formatter:off
		then(task)
			.as("Task created")
			.isNotNull()
			.as("Task user ID as provided")
			.returns(TEST_USER_ID, from(UserDatumExportTaskInfo::getUserId))
			.as("Task schedule as provided")
			.returns(ScheduleType.Hourly, from(UserDatumExportTaskInfo::getScheduleType))
			.as("Task export date as provided")
			.returns(exportDate.toInstant(), from(UserDatumExportTaskInfo::getExportDate))
			.extracting(UserDatumExportTaskInfo::getConfig)
			.as("Configuration available")
			.isNotNull()
			.as("Configuration name as provided")
			.returns(config.getName(), from(Configuration::getName))
			.extracting(Configuration::getDataConfiguration)
			.as("Data configuration available")
			.isNotNull()
			.extracting(DataConfiguration::getDatumFilter)
			.as("DatumFilter available")
			.isNotNull()
			.as("Node ID populated in datum criteria")
			.returns(new Long[] { TEST_NODE_ID }, from(AggregateGeneralNodeDatumFilter::getNodeIds))
			.as("User ID populated in datum criteria")
			.returns(new Long[] { TEST_USER_ID }, from(AggregateGeneralNodeDatumFilter::getUserIds))
			.extracting(AggregateGeneralNodeDatumFilter::getSourceIds, array(String[].class))
			.as("Source IDs given in filter are resolved")
			.containsOnly(filter.getSourceIds())
			;
		// @formatter:on
	}

	@Test
	public void submitTask_sourceIdPatternMultipleNodes() {
		// given
		UserDatumExportConfiguration config = createConfiguration();
		ZonedDateTime now = ZonedDateTime.now(config.zone());
		UserDataConfiguration dataConfig = new UserDataConfiguration(
				new UserLongCompositePK(TEST_USER_ID, ID_GENERATOR.decrementAndGet()), now(),
				randomString(), randomString());
		DatumFilterCommand filter = new DatumFilterCommand();
		filter.setSourceId("/test/**");
		dataConfig.setFilter(filter);
		config.setUserDataConfiguration(dataConfig);

		expect(userNodeDao.findNodeIdsForUser(TEST_USER_ID))
				.andReturn(new LinkedHashSet<>(Arrays.asList(TEST_NODE_ID, TEST_NODE_ID_2)));

		ZonedDateTime exportDate = ScheduleType.Hourly.exportDate(now);

		Capture<UserDatumExportTaskInfo> taskCaptor = new Capture<>();

		expect(taskDao.save(capture(taskCaptor))).andReturn(new UserDatumExportTaskPK(TEST_USER_ID,
				ScheduleType.Hourly, exportDate.toInstant(), config.getConfigId()));

		// when
		replayAll();
		UserDatumExportTaskInfo task = biz.submitDatumExportConfiguration(config,
				exportDate.toInstant());

		// then
		// @formatter:off
		then(task)
			.as("Task created")
			.isNotNull()
			.as("Task user ID as provided")
			.returns(TEST_USER_ID, from(UserDatumExportTaskInfo::getUserId))
			.as("Task schedule as provided")
			.returns(ScheduleType.Hourly, from(UserDatumExportTaskInfo::getScheduleType))
			.as("Task export date as provided")
			.returns(exportDate.toInstant(), from(UserDatumExportTaskInfo::getExportDate))
			.extracting(UserDatumExportTaskInfo::getConfig)
			.as("Configuration available")
			.isNotNull()
			.as("Configuration name as provided")
			.returns(config.getName(), from(Configuration::getName))
			.extracting(Configuration::getDataConfiguration)
			.as("Data configuration available")
			.isNotNull()
			.extracting(DataConfiguration::getDatumFilter)
			.as("DatumFilter available")
			.isNotNull()
			.as("Node ID populated in datum criteria")
			.returns(new Long[] { TEST_NODE_ID, TEST_NODE_ID_2 }, from(AggregateGeneralNodeDatumFilter::getNodeIds))
			.as("User ID populated in datum criteria")
			.returns(new Long[] { TEST_USER_ID }, from(AggregateGeneralNodeDatumFilter::getUserIds))
			.extracting(AggregateGeneralNodeDatumFilter::getSourceIds, array(String[].class))
			.as("Source IDs given in filter are resolved")
			.containsOnly(filter.getSourceIds())
			;
		// @formatter:on
	}

	@Test
	public void submitAdhocTask() {
		// GIVEN
		// make ad hoc with no ID
		UserDatumExportConfiguration config = createConfiguration()
				.copyWithId(unassignedEntityIdKey(TEST_USER_ID));

		expect(userNodeDao.findNodeIdsForUser(TEST_USER_ID)).andReturn(Set.of(TEST_NODE_ID));

		Capture<UserAdhocDatumExportTaskInfo> taskCaptor = new Capture<>();

		UUID pk = UUID.randomUUID();
		expect(adhocTaskDao.save(capture(taskCaptor))).andReturn(pk);

		// WHEN
		replayAll();
		UserAdhocDatumExportTaskInfo task = biz.submitAdhocDatumExportConfiguration(config);

		// THEN
		// @formatter:off
		then(task)
			.as("Task created")
			.isNotNull()
			.as("Task user ID as provided")
			.returns(TEST_USER_ID, from(UserAdhocDatumExportTaskInfo::getUserId))
			.as("Task has no token")
			.returns(null, from(UserAdhocDatumExportTaskInfo::getTokenId))
			.as("Task schedule as provided")
			.returns(ScheduleType.Adhoc, from(UserAdhocDatumExportTaskInfo::getScheduleType))
			.extracting(UserAdhocDatumExportTaskInfo::getConfig)
			.as("Configuration available")
			.isNotNull()
			.as("Configuration name as provided")
			.returns(config.getName(), from(Configuration::getName))
			.extracting(Configuration::getDataConfiguration)
			.as("Data configuration available")
			.isNotNull()
			.extracting(DataConfiguration::getDatumFilter)
			.as("DatumFilter available")
			.isNotNull()
			.as("Node ID populated in datum criteria")
			.returns(new Long[] { TEST_NODE_ID }, from(AggregateGeneralNodeDatumFilter::getNodeIds))
			.as("User ID populated in datum criteria")
			.returns(new Long[] { TEST_USER_ID }, from(AggregateGeneralNodeDatumFilter::getUserIds))
			;
		// @formatter:on
	}

	@Test
	public void submitAdhocTask_withToken() {
		// GIVEN
		// make ad hoc with no ID
		UserDatumExportConfiguration config = createConfiguration()
				.copyWithId(unassignedEntityIdKey(TEST_USER_ID));

		expect(userNodeDao.findNodeIdsForUser(TEST_USER_ID)).andReturn(Set.of(TEST_NODE_ID));

		Capture<UserAdhocDatumExportTaskInfo> taskCaptor = new Capture<>();

		UUID pk = UUID.randomUUID();
		expect(adhocTaskDao.save(capture(taskCaptor))).andReturn(pk);

		// WHEN
		replayAll();
		SecurityToken auth = becomeToken(randomString(), User, TEST_USER_ID, null);
		UserAdhocDatumExportTaskInfo task = biz.submitAdhocDatumExportConfiguration(config);

		// THEN
		// @formatter:off
		then(task)
			.as("Task created")
			.isNotNull()
			.as("Task user ID as provided")
			.returns(TEST_USER_ID, from(UserAdhocDatumExportTaskInfo::getUserId))
			.as("Task has token")
			.returns(auth.getToken(), from(UserAdhocDatumExportTaskInfo::getTokenId))
			.as("Task schedule as provided")
			.returns(ScheduleType.Adhoc, from(UserAdhocDatumExportTaskInfo::getScheduleType))
			.extracting(UserAdhocDatumExportTaskInfo::getConfig)
			.as("Configuration available")
			.isNotNull()
			.as("Configuration name as provided")
			.returns(config.getName(), from(Configuration::getName))
			.extracting(Configuration::getDataConfiguration)
			.as("Data configuration available")
			.isNotNull()
			.extracting(DataConfiguration::getDatumFilter)
			.as("DatumFilter available")
			.isNotNull()
			.as("Node ID populated in datum criteria")
			.returns(new Long[] { TEST_NODE_ID }, from(AggregateGeneralNodeDatumFilter::getNodeIds))
			.as("User ID populated in datum criteria")
			.returns(new Long[] { TEST_USER_ID }, from(AggregateGeneralNodeDatumFilter::getUserIds))
			;
		// @formatter:on
	}

	@Test
	public void submitAdhocTask_withMultipleNodes_withSourceIdPatterns() {
		// GIVEN
		// make ad hoc with no ID
		UserDatumExportConfiguration config = createConfiguration()
				.copyWithId(unassignedEntityIdKey(TEST_USER_ID));

		UserDataConfiguration dataConfig = new UserDataConfiguration(unassignedEntityIdKey(TEST_USER_ID),
				now(), randomString(), randomString());
		DatumFilterCommand filter = new DatumFilterCommand();
		filter.setStartDate(Instant.parse("2025-03-01T00:00:00Z"));
		filter.setEndDate(Instant.parse("2025-03-02T00:00:00Z"));
		filter.setNodeIds(new Long[] { TEST_NODE_ID, TEST_NODE_ID_2 });
		filter.setSourceIds(new String[] { "/test/**", "/foo/**" });
		dataConfig.setFilter(filter);
		config.setUserDataConfiguration(dataConfig);

		Capture<UserAdhocDatumExportTaskInfo> taskCaptor = new Capture<>();

		UUID pk = UUID.randomUUID();
		expect(adhocTaskDao.save(capture(taskCaptor))).andReturn(pk);

		// WHEN
		replayAll();
		SecurityToken auth = becomeToken(randomString(), User, TEST_USER_ID, null);
		UserAdhocDatumExportTaskInfo task = biz.submitAdhocDatumExportConfiguration(config);

		// THEN
		// @formatter:off
		then(task)
			.as("Task created")
			.isNotNull()
			.as("Task user ID as provided")
			.returns(TEST_USER_ID, from(UserAdhocDatumExportTaskInfo::getUserId))
			.as("Task has token")
			.returns(auth.getToken(), from(UserAdhocDatumExportTaskInfo::getTokenId))
			.as("Task schedule as provided")
			.returns(ScheduleType.Adhoc, from(UserAdhocDatumExportTaskInfo::getScheduleType))
			.extracting(UserAdhocDatumExportTaskInfo::getConfig)
			.as("Configuration available")
			.isNotNull()
			.as("Configuration name as provided")
			.returns(config.getName(), from(Configuration::getName))
			.extracting(Configuration::getDataConfiguration)
			.as("Data configuration available")
			.isNotNull()
			.extracting(DataConfiguration::getDatumFilter)
			.as("DatumFilter available")
			.isNotNull()
			.as("Node ID populated in datum criteria")
			.returns(new Long[] { TEST_NODE_ID, TEST_NODE_ID_2 }, from(AggregateGeneralNodeDatumFilter::getNodeIds))
			.as("User ID populated in datum criteria")
			.returns(new Long[] { TEST_USER_ID }, from(AggregateGeneralNodeDatumFilter::getUserIds))
			.extracting(AggregateGeneralNodeDatumFilter::getSourceIds, array(String[].class))
			.as("Source IDs given in filter are resolved")
			.containsOnly(filter.getSourceIds())
			;
		// @formatter:on
	}

}
