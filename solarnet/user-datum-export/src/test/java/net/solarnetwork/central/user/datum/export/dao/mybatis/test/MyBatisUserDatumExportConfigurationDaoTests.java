/* ==================================================================
 * MyBatisUserDatumExportConfigurationDaoTests.java - 22/03/2018 12:32:26 PM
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

package net.solarnetwork.central.user.datum.export.dao.mybatis.test;

import static net.solarnetwork.central.domain.UserLongCompositePK.unassignedEntityIdKey;
import static net.solarnetwork.central.test.CommonDbTestUtils.MS_CLOCK;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.sameInstance;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataIntegrityViolationException;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.export.domain.OutputCompressionType;
import net.solarnetwork.central.datum.export.domain.ScheduleType;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.security.SecurityTokenStatus;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.test.CommonDbTestUtils;
import net.solarnetwork.central.user.datum.export.dao.mybatis.MyBatisUserDataConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.mybatis.MyBatisUserDatumExportConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.mybatis.MyBatisUserDestinationConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.mybatis.MyBatisUserOutputConfigurationDao;
import net.solarnetwork.central.user.datum.export.domain.UserDataConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDestinationConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserOutputConfiguration;
import net.solarnetwork.central.user.domain.User;
import net.solarnetwork.domain.datum.Aggregation;

/**
 * Test cases for the {@link MyBatisUserDatumExportConfigurationDao} class.
 * 
 * @author matt
 * @version 2.3
 */
public class MyBatisUserDatumExportConfigurationDaoTests extends AbstractMyBatisUserDaoTestSupport {

	private static final String TEST_NAME = "test.name";
	private static final Instant TEST_DATE = LocalDateTime.of(2018, 4, 29, 7, 0)
			.toInstant(ZoneOffset.UTC);

	private MyBatisUserDataConfigurationDao dataConfDao;
	private MyBatisUserDestinationConfigurationDao destConfDao;
	private MyBatisUserOutputConfigurationDao outpConfDao;

	private MyBatisUserDatumExportConfigurationDao dao;

	private User user;
	private UserDatumExportConfiguration conf;

	@BeforeEach
	public void setUp() throws Exception {
		dataConfDao = new MyBatisUserDataConfigurationDao();
		dataConfDao.setSqlSessionFactory(getSqlSessionFactory());
		destConfDao = new MyBatisUserDestinationConfigurationDao();
		destConfDao.setSqlSessionFactory(getSqlSessionFactory());
		outpConfDao = new MyBatisUserOutputConfigurationDao();
		outpConfDao.setSqlSessionFactory(getSqlSessionFactory());

		dao = new MyBatisUserDatumExportConfigurationDao();
		dao.setSqlSessionFactory(getSqlSessionFactory());

		setupTestLocation();
		this.user = createNewUser(TEST_EMAIL);
		assertThat("Test user created", this.user, notNullValue());
		this.user.setLocationId(TEST_LOC_ID);
		userDao.save(this.user);

		conf = null;
	}

	private UserDataConfiguration addDataConf() {
		UserDataConfiguration conf = new UserDataConfiguration(unassignedEntityIdKey(this.user.getId()),
				MS_CLOCK.instant(), randomString(), randomString());

		Map<String, Object> sprops = new HashMap<String, Object>(4);
		sprops.put("string", "foo");
		sprops.put("number", 42);

		List<String> optionList = new ArrayList<String>(4);
		optionList.add("first");
		optionList.add("second");
		sprops.put("list", optionList);

		conf.setServiceProps(sprops);

		DatumFilterCommand filter = new DatumFilterCommand();
		filter.setAggregate(Aggregation.Day);
		filter.setNodeId(TEST_NODE_ID);
		conf.setFilter(filter);

		UserLongCompositePK id = dataConfDao.save(conf);
		return conf.copyWithId(id);
	}

	private UserDestinationConfiguration addDestConf() {
		UserDestinationConfiguration conf = new UserDestinationConfiguration(
				unassignedEntityIdKey(this.user.getId()), MS_CLOCK.instant(), randomString(),
				randomString());

		Map<String, Object> sprops = new HashMap<String, Object>(4);
		sprops.put("string", "foo");
		sprops.put("number", 42);

		List<String> optionList = new ArrayList<String>(4);
		optionList.add("first");
		optionList.add("second");
		sprops.put("list", optionList);

		conf.setServiceProps(sprops);

		UserLongCompositePK id = destConfDao.save(conf);
		return conf.copyWithId(id);
	}

	private UserOutputConfiguration addOutpConf() {
		UserOutputConfiguration conf = new UserOutputConfiguration(
				unassignedEntityIdKey(this.user.getId()), MS_CLOCK.instant(), randomString(),
				randomString(), OutputCompressionType.None);

		Map<String, Object> sprops = new HashMap<String, Object>(4);
		sprops.put("string", "foo");
		sprops.put("number", 42);

		List<String> optionList = new ArrayList<String>(4);
		optionList.add("first");
		optionList.add("second");
		sprops.put("list", optionList);

		conf.setServiceProps(sprops);

		UserLongCompositePK id = outpConfDao.save(conf);
		return conf.copyWithId(id);
	}

	@Test
	public void storeNew() {
		UserDatumExportConfiguration conf = new UserDatumExportConfiguration(
				unassignedEntityIdKey(this.user.getId()), MS_CLOCK.instant(), TEST_NAME,
				ScheduleType.Weekly, 2, MS_CLOCK.instant());

		UserLongCompositePK id = dao.save(conf);
		assertThat("Primary key returned", id, notNullValue());
		assertThat("Entity key assigned", id.getEntityId(), notNullValue());
		assertThat("Entity key assigned", id.entityIdIsAssigned(), is(true));

		// stash results for other tests to use
		this.conf = conf.copyWithId(id);
	}

	@Test
	public void storeNew_withToken() {
		UserDatumExportConfiguration conf = new UserDatumExportConfiguration(
				unassignedEntityIdKey(this.user.getId()), MS_CLOCK.instant(), TEST_NAME,
				ScheduleType.Weekly, 2, MS_CLOCK.instant());
		conf.setTokenId(insertToken());

		UserLongCompositePK id = dao.save(conf);
		assertThat("Primary key assigned", id, notNullValue());

		// stash results for other tests to use
		this.conf = conf.copyWithId(id);
	}

	@Test
	public void storeNewWithConfigurations() {
		UserDataConfiguration dataConf = addDataConf();
		UserDestinationConfiguration destConf = addDestConf();
		UserOutputConfiguration outpConf = addOutpConf();

		UserDatumExportConfiguration conf = new UserDatumExportConfiguration(
				unassignedEntityIdKey(this.user.getId()), MS_CLOCK.instant(), TEST_NAME,
				ScheduleType.Weekly, 2, MS_CLOCK.instant());

		conf.setUserDataConfiguration(dataConf);
		conf.setUserDestinationConfiguration(destConf);
		conf.setUserOutputConfiguration(outpConf);

		UserLongCompositePK id = dao.save(conf);
		assertThat("Primary key assigned", id, notNullValue());

		// stash results for other tests to use
		this.conf = conf.copyWithId(id);
	}

	@Test
	public void getByPrimaryKey() {
		storeNewWithConfigurations();
		UserDatumExportConfiguration conf = dao.get(this.conf.getId(), this.user.getId());
		assertThat("Found by PK", conf, notNullValue());
		assertThat("Different instance", conf, not(sameInstance(this.conf)));
		assertThat("PK", conf.getId(), equalTo(this.conf.getId()));
		assertThat("Created", conf.getCreated().truncatedTo(ChronoUnit.MINUTES),
				equalTo(this.conf.getCreated().truncatedTo(ChronoUnit.MINUTES)));
		assertThat("User ID", conf.getUserId(), equalTo(this.user.getId()));
		assertThat("Name", conf.getName(), equalTo(TEST_NAME));
		assertThat("Hour delay", conf.getHourDelayOffset(), equalTo(2));
		assertThat("Schedule", conf.getSchedule(), equalTo(ScheduleType.Weekly));
		assertThat("Time zone", conf.getTimeZoneId(), equalTo(TEST_TZ));

		UserDataConfiguration dataConf = conf.getUserDataConfiguration();
		assertThat("Data conf retrieved", dataConf, notNullValue());
		assertThat("Data conf different instance", dataConf,
				not(sameInstance(this.conf.getUserDataConfiguration())));
		assertThat("Data conf created", dataConf.getCreated().truncatedTo(ChronoUnit.MINUTES), equalTo(
				this.conf.getUserDataConfiguration().getCreated().truncatedTo(ChronoUnit.MINUTES)));
		assertThat("Data conf name", dataConf.getName(),
				equalTo(this.conf.getUserDataConfiguration().getName()));
		assertThat("Data conf service ident", dataConf.getServiceIdentifier(),
				equalTo(this.conf.getUserDataConfiguration().getServiceIdentifier()));
		assertThat("Data conf filter", dataConf.getFilter(),
				equalTo(this.conf.getUserDataConfiguration().getFilter()));
		// TODO rest of properties

		UserDestinationConfiguration destConf = conf.getUserDestinationConfiguration();
		assertThat("Dest conf retrieved", destConf, notNullValue());
		assertThat("Dest conf different instance", destConf,
				not(sameInstance(this.conf.getUserDestinationConfiguration())));
		assertThat("Dest conf created", destConf.getCreated().truncatedTo(ChronoUnit.MINUTES),
				equalTo(this.conf.getUserDestinationConfiguration().getCreated()
						.truncatedTo(ChronoUnit.MINUTES)));
		assertThat("Dest conf name", destConf.getName(),
				equalTo(this.conf.getUserDestinationConfiguration().getName()));
		assertThat("Dest conf service ident", destConf.getServiceIdentifier(),
				equalTo(this.conf.getUserDestinationConfiguration().getServiceIdentifier()));

		UserOutputConfiguration outpConf = conf.getUserOutputConfiguration();
		assertThat("Outp conf retrieved", outpConf, notNullValue());
		assertThat("Outp conf different instance", outpConf,
				not(sameInstance(this.conf.getUserOutputConfiguration())));
		assertThat("Outp conf created", outpConf.getCreated().truncatedTo(ChronoUnit.MINUTES), equalTo(
				this.conf.getUserOutputConfiguration().getCreated().truncatedTo(ChronoUnit.MINUTES)));
		assertThat("Outp conf name", outpConf.getName(),
				equalTo(this.conf.getUserOutputConfiguration().getName()));
		assertThat("Outp conf service ident", outpConf.getServiceIdentifier(),
				equalTo(this.conf.getUserOutputConfiguration().getServiceIdentifier()));
		assertThat("Outp conf compression", outpConf.getCompressionType(),
				equalTo(this.conf.getUserOutputConfiguration().getCompressionType()));
	}

	@Test
	public void getByPrimaryKey_withToken() {
		// GIVEN
		storeNew_withToken();

		// WHEN
		UserDatumExportConfiguration conf = dao.get(this.conf.getId(), this.user.getId());

		// THEN
		// @formatter:off
		then(conf)
			.as("Configuration returned")
			.isNotNull()
			.as("New instance returned")
			.isNotSameAs(this.conf)
			.as("Created saved")
			.returns(this.conf.getCreated(), UserDatumExportConfiguration::getCreated)
			.as("User ID")
			.returns(this.conf.getUserId(), UserDatumExportConfiguration::getUserId)
			.as("Name")
			.returns(this.conf.getName(), UserDatumExportConfiguration::getName)
			.as("Hour delay")
			.returns(this.conf.getHourDelayOffset(), UserDatumExportConfiguration::getHourDelayOffset)
			.as("Schedule")
			.returns(this.conf.getSchedule(), UserDatumExportConfiguration::getSchedule)
			.as("TimeZone from user")
			.returns(TEST_TZ, UserDatumExportConfiguration::getTimeZoneId)
			;
		// @formatter:on
	}

	@Test
	public void update() {
		storeNewWithConfigurations();
		UserDatumExportConfiguration conf = dao.get(this.conf.getId(), this.user.getId());

		conf.setName("new.name");
		conf.setHourDelayOffset(5);
		conf.setSchedule(ScheduleType.Monthly);
		conf.setMinimumExportDate(TEST_DATE);

		UserLongCompositePK id = dao.save(conf);
		assertThat("PK unchanged", id, equalTo(this.conf.getId()));

		UserDatumExportConfiguration updatedConf = dao.get(id, this.user.getId());
		assertThat("Found by PK", updatedConf, notNullValue());
		assertThat("New entity returned", updatedConf, not(sameInstance(conf)));
		assertThat("PK", updatedConf.getId(), equalTo(conf.getId()));
		assertThat("Created unchanged", updatedConf.getCreated(), equalTo(conf.getCreated()));
		assertThat("Uesr ID", updatedConf.getUserId(), equalTo(conf.getUserId()));
		assertThat("Updated name", updatedConf.getName(), equalTo(conf.getName()));
		assertThat("Updated hour offset", updatedConf.getHourDelayOffset(),
				equalTo(conf.getHourDelayOffset()));
		assertThat("Updated schedule", updatedConf.getSchedule(), equalTo(conf.getSchedule()));
		assertThat("Time zone", updatedConf.getTimeZoneId(), equalTo(TEST_TZ));
		assertThat("Minimum export date", updatedConf.getMinimumExportDate().equals(TEST_DATE),
				equalTo(true));
	}

	@Test
	public void updateNoChangeToMinimumExportDate() {
		update();

		UserDatumExportConfiguration conf = new UserDatumExportConfiguration(this.conf.getId(),
				MS_CLOCK.instant(), "new.new.name", ScheduleType.Daily, 6, TEST_DATE);

		UserLongCompositePK id = dao.save(conf);
		assertThat("PK unchanged", id, equalTo(this.conf.getId()));

		UserDatumExportConfiguration updatedConf = dao.get(id, this.user.getId());
		assertThat("Found by PK", updatedConf, notNullValue());
		assertThat("New entity returned", updatedConf, not(sameInstance(conf)));
		assertThat("PK", updatedConf.getId(), equalTo(conf.getId()));
		assertThat("Created unchanged", updatedConf.getCreated(), equalTo(this.conf.getCreated()));
		assertThat("Uesr ID", updatedConf.getUserId(), equalTo(conf.getUserId()));
		assertThat("Updated name", updatedConf.getName(), equalTo(conf.getName()));
		assertThat("Updated hour offset", updatedConf.getHourDelayOffset(),
				equalTo(conf.getHourDelayOffset()));
		assertThat("Updated schedule", updatedConf.getSchedule(), equalTo(conf.getSchedule()));
		assertThat("Time zone", updatedConf.getTimeZoneId(), equalTo(TEST_TZ));
		assertThat("Minimum export date unchanged", updatedConf.getMinimumExportDate().equals(TEST_DATE),
				equalTo(true));
	}

	@Test
	public void updateMinimumDate() {
		storeNew();

		ZonedDateTime minDate = ScheduleType.Hourly.nextExportDate(ZonedDateTime.now(this.conf.zone()));

		int updated = dao.updateMinimumExportDate(this.conf.getConfigId(), this.user.getId(),
				minDate.toInstant());
		assertThat("Update count", updated, equalTo(1));

		UserDatumExportConfiguration conf = dao.get(this.conf.getId(), this.user.getId());
		assertThat("Min date", conf.getMinimumExportDate(), equalTo(minDate.toInstant()));
	}

	@Test
	public void findAllForUser() {
		List<UserDatumExportConfiguration> confs = new ArrayList<>(3);
		for ( int i = 0; i < 3; i++ ) {
			storeNewWithConfigurations();
			confs.add(this.conf);
		}

		List<UserDatumExportConfiguration> found = dao.findConfigurationsForUser(this.user.getId());
		assertThat(found, not(sameInstance(confs)));
		assertThat(found, equalTo(confs));
	}

	@Test
	public void findForExecutionNotFullyConfigured() {
		Instant exportDate = LocalDateTime.of(2017, 4, 18, 8, 0, 0).toInstant(ZoneOffset.UTC);

		UserDatumExportConfiguration conf = new UserDatumExportConfiguration(
				unassignedEntityIdKey(this.user.getId()), MS_CLOCK.instant(), TEST_NAME,
				ScheduleType.Hourly, 2, exportDate);

		UserLongCompositePK id = dao.save(conf);
		conf = conf.copyWithId(id);

		List<UserDatumExportConfiguration> found = dao
				.findForExecution(exportDate.plus(1, ChronoUnit.HOURS), ScheduleType.Hourly);
		assertThat("0900 query export date finds nothing because not configured", found, hasSize(0));
	}

	@Test
	public void findForExecution() {
		UserDataConfiguration dataConf = addDataConf();
		UserDestinationConfiguration destConf = addDestConf();
		UserOutputConfiguration outpConf = addOutpConf();

		List<UserDatumExportConfiguration> confs = new ArrayList<>(3);
		Instant exportDate = LocalDateTime.of(2017, 4, 18, 8, 0, 0).toInstant(ZoneOffset.UTC);
		for ( int i = 0; i < 3; i++ ) {
			UserDatumExportConfiguration conf = new UserDatumExportConfiguration(
					unassignedEntityIdKey(this.user.getId()), MS_CLOCK.instant(), TEST_NAME,
					ScheduleType.Hourly, 2, exportDate.plus(i, ChronoUnit.HOURS));

			conf.setUserDataConfiguration(dataConf);
			conf.setUserDestinationConfiguration(destConf);
			conf.setUserOutputConfiguration(outpConf);

			UserLongCompositePK id = dao.save(conf);
			confs.add(conf.copyWithId(id));
		}

		List<UserDatumExportConfiguration> found = dao.findForExecution(exportDate, ScheduleType.Hourly);
		assertThat("0800 query export date finds nothing", found, hasSize(0));

		found = dao.findForExecution(exportDate.plus(1, ChronoUnit.HOURS), ScheduleType.Hourly);
		assertThat("0900 query export date finds 0800 conf", found, hasSize(1));
		assertThat(found.get(0), equalTo(confs.get(0)));

		found = dao.findForExecution(exportDate.plus(2, ChronoUnit.HOURS), ScheduleType.Hourly);
		assertThat("1000 query export date finds 0800, 0900 confs", found, hasSize(2));
		assertThat(found.get(0), equalTo(confs.get(0)));
		assertThat(found.get(1), equalTo(confs.get(1)));

		found = dao.findForExecution(exportDate.plus(3, ChronoUnit.HOURS), ScheduleType.Hourly);
		assertThat("1100 query export date finds 0800, 0900, 1000 confs", found, hasSize(3));
		assertThat(found, not(sameInstance(confs)));
		assertThat(found, equalTo(confs));
	}

	/**
	 * Add an hourly export where one of its configurations belongs to another
	 * account.
	 *
	 * @param kind
	 *        the kind of configuration that belongs to the other account
	 * @param exportDate
	 *        the export date
	 * @return the export
	 */
	private UserDatumExportConfiguration addExportWithOtherAccountConfiguration(String kind,
			Instant exportDate) {
		final User owner = this.user;
		final User other = createNewUser("other-" + TEST_EMAIL);

		this.user = ("data".equals(kind) ? other : owner);
		final UserDataConfiguration dataConf = addDataConf();
		this.user = ("destination".equals(kind) ? other : owner);
		final UserDestinationConfiguration destConf = addDestConf();
		this.user = ("output".equals(kind) ? other : owner);
		final UserOutputConfiguration outpConf = addOutpConf();
		this.user = owner;

		final var conf = new UserDatumExportConfiguration(unassignedEntityIdKey(owner.getId()),
				MS_CLOCK.instant(), TEST_NAME, ScheduleType.Hourly, 0, exportDate);
		conf.setUserDataConfiguration(dataConf);
		conf.setUserDestinationConfiguration(destConf);
		conf.setUserOutputConfiguration(outpConf);
		return conf.copyWithId(dao.save(conf));
	}

	@ParameterizedTest
	@ValueSource(strings = { "data", "destination", "output" })
	public void otherAccountConfiguration_notRead(String kind) {
		// GIVEN
		final var conf = addExportWithOtherAccountConfiguration(kind, MS_CLOCK.instant());

		// WHEN
		final UserDatumExportConfiguration result = dao.get(conf.getId(), this.user.getId());
		final List<UserDatumExportConfiguration> listed = dao
				.findConfigurationsForUser(this.user.getId());

		// THEN
		// @formatter:off
		then(List.of(result, listed.getFirst()))
			.as("Export has only the configurations of its own account")
			.allSatisfy(export -> then(export)
				.returns("data".equals(kind), from(e -> e.getUserDataConfiguration() == null))
				.returns("destination".equals(kind),
						from(e -> e.getUserDestinationConfiguration() == null))
				.returns("output".equals(kind), from(e -> e.getUserOutputConfiguration() == null))
			)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "data", "destination", "output" })
	public void otherAccountConfiguration_notExecuted(String kind) {
		// GIVEN
		final Instant exportDate = LocalDateTime.of(2017, 4, 18, 8, 0, 0).toInstant(ZoneOffset.UTC);
		addExportWithOtherAccountConfiguration(kind, exportDate);

		// WHEN
		final List<UserDatumExportConfiguration> result = dao
				.findForExecution(exportDate.plus(1, ChronoUnit.HOURS), ScheduleType.Hourly);

		// THEN
		then(result).as("An export without all its own configurations is not executed").isEmpty();
	}

	private String insertToken() {
		final String tokenId = randomString(20);
		CommonDbTestUtils.insertSecurityToken(jdbcTemplate, tokenId, randomString(), user.getId(),
				SecurityTokenStatus.Active, SecurityTokenType.User, null);
		return tokenId;
	}

	private int deleteToken(String tokenId) {
		return jdbcTemplate.update("DELETE FROM solaruser.user_auth_token WHERE auth_token = ?",
				tokenId);
	}

	private UserDatumExportConfiguration createWithToken(String tokenId) {
		final var conf = new UserDatumExportConfiguration(unassignedEntityIdKey(user.getId()),
				MS_CLOCK.instant(), TEST_NAME, ScheduleType.Weekly, 2, MS_CLOCK.instant());
		conf.setUserDataConfiguration(addDataConf());
		conf.setTokenId(tokenId);
		return dao.get(dao.save(conf), user.getId());
	}

	@Test
	public void deleteToken_inUse() {
		// GIVEN
		final String tokenId = insertToken();
		createWithToken(tokenId);

		// THEN
		// @formatter:off
		thenExceptionOfType(DataIntegrityViolationException.class)
			.as("Token that is used can not be deleted")
			.isThrownBy(() -> deleteToken(tokenId))
			;
		// @formatter:on
	}

	@Test
	public void deleteToken_notInUse() {
		// GIVEN
		final String tokenId = insertToken();
		final UserDatumExportConfiguration conf = createWithToken(tokenId);

		// WHEN
		conf.setTokenId(null);
		dao.save(conf);

		// THEN
		then(deleteToken(tokenId)).as("Token can be deleted when it is not used").isOne();
	}

	@Test
	public void deleteUser_tokenInUse() {
		// GIVEN
		createWithToken(insertToken());

		// WHEN
		final int count = jdbcTemplate.update("DELETE FROM solaruser.user_user WHERE id = ?",
				user.getId());

		// THEN
		then(count).as("Account deleted with its tokens and configurations").isOne();
	}

}
