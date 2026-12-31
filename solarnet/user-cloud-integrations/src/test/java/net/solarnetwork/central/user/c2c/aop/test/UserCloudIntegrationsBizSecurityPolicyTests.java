/* ==================================================================
 * UserCloudIntegrationsBizSecurityPolicyTests.java - 22/09/2026 7:12:33 pm
 *
 * Copyright 2026 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.c2c.aop.test;

import static java.util.stream.Collectors.toSet;
import static net.solarnetwork.central.domain.UserLongCompositePK.unassignedEntityIdKey;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.aop.SecuredProxies.securedProxy;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import java.time.Clock;
import java.time.Instant;
import java.time.Period;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.StreamSupport;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import net.solarnetwork.central.c2c.biz.CloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.CloudIntegrationService;
import net.solarnetwork.central.c2c.dao.BasicFilter;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamSettingsEntityDao;
import net.solarnetwork.central.c2c.dao.UserSettingsEntityDao;
import net.solarnetwork.central.c2c.dao.jdbc.JdbcCloudControlConfigurationDao;
import net.solarnetwork.central.c2c.dao.jdbc.JdbcCloudDatumStreamConfigurationDao;
import net.solarnetwork.central.c2c.dao.jdbc.JdbcCloudDatumStreamMappingConfigurationDao;
import net.solarnetwork.central.c2c.dao.jdbc.JdbcCloudDatumStreamPollTaskDao;
import net.solarnetwork.central.c2c.dao.jdbc.JdbcCloudDatumStreamPropertyConfigurationDao;
import net.solarnetwork.central.c2c.dao.jdbc.JdbcCloudDatumStreamRakeTaskDao;
import net.solarnetwork.central.c2c.dao.jdbc.JdbcCloudIntegrationConfigurationDao;
import net.solarnetwork.central.c2c.domain.BasicQueryFilter;
import net.solarnetwork.central.c2c.domain.CloudControlConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamMappingConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPollTaskEntity;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPropertyConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamRakeTaskEntity;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamValueType;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.common.dao.ClientAccessTokenDao;
import net.solarnetwork.central.common.dao.jdbc.JdbcSolarNodeOwnershipDao;
import net.solarnetwork.central.domain.BasicClaimableJobState;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserLongIntegerCompositePK;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.test.AbstractJUnit5JdbcDaoTestSupport;
import net.solarnetwork.central.test.tenant.SecurityContextExtension;
import net.solarnetwork.central.test.tenant.TestTenant;
import net.solarnetwork.central.test.tenant.TestTenants;
import net.solarnetwork.central.user.c2c.aop.UserCloudIntegrationsSecurityAspect;
import net.solarnetwork.central.user.c2c.biz.UserCloudIntegrationsBiz;
import net.solarnetwork.central.user.c2c.biz.impl.DaoUserCloudIntegrationsBiz;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamConfigurationInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamPollTaskEntityInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamPropertyConfigurationInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamRakeTaskEntityBaseInput;
import net.solarnetwork.central.user.c2c.domain.CloudDatumStreamRakeTaskEntityInput;
import net.solarnetwork.dao.Entity;
import net.solarnetwork.domain.datum.DatumSamplesType;
import net.solarnetwork.domain.datum.ObjectDatumKind;

/**
 * Verify security policies are enforced on {@link UserCloudIntegrationsBiz}
 * with the {@code UserCloudIntegrationsSecurityAspect} aspect applied, using
 * the database.
 *
 * <p>
 * Each tenant has one integration and datum stream mapping, plus a datum stream
 * and a control for its private node. Tenant A also has a datum stream and a
 * control for its other private node, which is the only node the restricted
 * token's policy allows. Each datum stream has a poll task and a rake task.
 * </p>
 *
 * @author matt
 * @version 1.4
 */
@ExtendWith(SecurityContextExtension.class)
public class UserCloudIntegrationsBizSecurityPolicyTests extends AbstractJUnit5JdbcDaoTestSupport {

	private static final String INTEGRATION_SERVICE_ID = "test.i";
	private static final String DATUM_STREAM_SERVICE_ID = "test.ds";
	private static final String CONTROL_SERVICE_ID = "test.c";

	private static final Instant TASK_DATE = Instant.parse("2099-01-02T03:04:05Z");
	private static final Instant NEW_TASK_DATE = Instant.parse("2098-01-02T03:04:05Z");

	private TestTenants tenants;
	private TestTenant a;
	private TestTenant b;
	private JdbcCloudIntegrationConfigurationDao integrationDao;
	private JdbcCloudDatumStreamMappingConfigurationDao mappingDao;
	private JdbcCloudDatumStreamPropertyConfigurationDao propertyDao;
	private JdbcCloudDatumStreamConfigurationDao datumStreamDao;
	private JdbcCloudControlConfigurationDao controlDao;
	private JdbcCloudDatumStreamPollTaskDao pollTaskDao;
	private JdbcCloudDatumStreamRakeTaskDao rakeTaskDao;
	private UserCloudIntegrationsBiz biz;

	private UserLongCompositePK aMapping;
	private UserLongCompositePK aPolicyMapping;
	private UserLongCompositePK bMapping;
	private UserLongCompositePK aStream;
	private UserLongCompositePK aPolicyStream;
	private UserLongCompositePK bStream;
	private UserLongCompositePK aControl;
	private UserLongCompositePK aPolicyControl;
	private UserLongCompositePK aRakeTask;
	private UserLongCompositePK aPolicyRakeTask;

	@BeforeEach
	public void setup() {
		tenants = new TestTenants();
		a = tenants.a();
		b = tenants.b();
		tenants.insert(jdbcTemplate);

		integrationDao = new JdbcCloudIntegrationConfigurationDao(jdbcTemplate);
		mappingDao = new JdbcCloudDatumStreamMappingConfigurationDao(jdbcTemplate);
		propertyDao = new JdbcCloudDatumStreamPropertyConfigurationDao(jdbcTemplate);
		datumStreamDao = new JdbcCloudDatumStreamConfigurationDao(jdbcTemplate);
		controlDao = new JdbcCloudControlConfigurationDao(jdbcTemplate);
		pollTaskDao = new JdbcCloudDatumStreamPollTaskDao(jdbcTemplate);
		rakeTaskDao = new JdbcCloudDatumStreamRakeTaskDao(jdbcTemplate);

		final Long aIntegrationId = integration(a);
		aMapping = mapping(a, aIntegrationId);
		aPolicyMapping = mapping(a, aIntegrationId);
		aStream = datumStream(a, aMapping.getEntityId(), a.privateNodeId());
		aPolicyStream = datumStream(a, aPolicyMapping.getEntityId(), a.otherPrivateNodeId());
		aControl = control(a, aIntegrationId, a.privateNodeId());
		aPolicyControl = control(a, aIntegrationId, a.otherPrivateNodeId());

		final Long bIntegrationId = integration(b);
		bMapping = mapping(b, bIntegrationId);
		bStream = datumStream(b, bMapping.getEntityId(), b.privateNodeId());
		control(b, bIntegrationId, b.privateNodeId());

		for ( UserLongCompositePK mapping : List.of(aMapping, aPolicyMapping, bMapping) ) {
			propertyDao.save(propertyInput("watts").toEntity(property(mapping)));
		}
		for ( UserLongCompositePK stream : List.of(aStream, aPolicyStream, bStream) ) {
			pollTask(stream);
		}
		aRakeTask = rakeTask(aStream);
		aPolicyRakeTask = rakeTask(aPolicyStream);
		rakeTask(bStream);

		final CloudDatumStreamService datumStreamService = mock(CloudDatumStreamService.class);
		given(datumStreamService.getId()).willReturn(DATUM_STREAM_SERVICE_ID);
		given(datumStreamService.getSettingUid()).willReturn(DATUM_STREAM_SERVICE_ID);
		given(datumStreamService.latestDatum(any())).willReturn(List.of());
		given(datumStreamService.datumStreamSources(any())).willCallRealMethod();
		final CloudIntegrationService integrationService = mock(CloudIntegrationService.class);
		given(integrationService.getId()).willReturn(INTEGRATION_SERVICE_ID);
		given(integrationService.getSettingUid()).willReturn(INTEGRATION_SERVICE_ID);
		given(integrationService.datumStreamServices()).willReturn(List.of(datumStreamService));
		given(integrationService.controlServices()).willReturn(List.of());

		biz = securedProxy(
				(UserCloudIntegrationsBiz) new DaoUserCloudIntegrationsBiz(Clock.systemUTC(),
						mock(UserSettingsEntityDao.class), integrationDao, datumStreamDao,
						mock(CloudDatumStreamSettingsEntityDao.class), mappingDao, propertyDao,
						controlDao, pollTaskDao, rakeTaskDao, mock(ClientAccessTokenDao.class),
						mock(TextEncryptor.class), List.of(integrationService)),
				new UserCloudIntegrationsSecurityAspect(new JdbcSolarNodeOwnershipDao(jdbcTemplate),
						datumStreamDao, mappingDao, rakeTaskDao, List.of(integrationService))).proxy();
	}

	private Long integration(TestTenant tenant) {
		final CloudIntegrationConfiguration conf = new CloudIntegrationConfiguration(
				unassignedEntityIdKey(tenant.userId()), Instant.now(), "Test", INTEGRATION_SERVICE_ID);
		conf.setModified(conf.getCreated());
		conf.setEnabled(true);
		return integrationDao.save(conf).getEntityId();
	}

	private UserLongCompositePK mapping(TestTenant tenant, Long integrationId) {
		final CloudDatumStreamMappingConfiguration conf = new CloudDatumStreamMappingConfiguration(
				unassignedEntityIdKey(tenant.userId()), Instant.now(), "Test", integrationId);
		conf.setModified(conf.getCreated());
		return mappingDao.save(conf);
	}

	private static UserLongIntegerCompositePK property(UserLongCompositePK mappingId) {
		return new UserLongIntegerCompositePK(mappingId.getUserId(), mappingId.getEntityId(), 0);
	}

	private static CloudDatumStreamPropertyConfigurationInput propertyInput(String name) {
		final var input = new CloudDatumStreamPropertyConfigurationInput();
		input.setEnabled(true);
		input.setPropertyType(DatumSamplesType.Instantaneous);
		input.setPropertyName(name);
		input.setValueType(CloudDatumStreamValueType.Reference);
		input.setValueReference("/a/b/c");
		return input;
	}

	private static CloudDatumStreamConfigurationInput datumStreamInput(TestTenant tenant, Long mappingId,
			Long nodeId) {
		final var input = new CloudDatumStreamConfigurationInput();
		input.setName("Changed");
		input.setServiceIdentifier(DATUM_STREAM_SERVICE_ID);
		input.setDatumStreamMappingId(mappingId);
		input.setKind(ObjectDatumKind.Node);
		input.setObjectId(nodeId);
		input.setSourceId(tenant.sourceIds().getFirst());
		return input;
	}

	private UserLongCompositePK datumStream(TestTenant tenant, Long mappingId, Long nodeId) {
		final CloudDatumStreamConfiguration conf = new CloudDatumStreamConfiguration(
				unassignedEntityIdKey(tenant.userId()), Instant.now(), "Test", DATUM_STREAM_SERVICE_ID,
				ObjectDatumKind.Node);
		conf.setModified(conf.getCreated());
		conf.setDatumStreamMappingId(mappingId);
		conf.setObjectId(nodeId);
		conf.setSourceId(tenant.sourceIds().getFirst());
		conf.setEnabled(true);
		return datumStreamDao.save(conf);
	}

	private UserLongCompositePK control(TestTenant tenant, Long integrationId, Long nodeId) {
		final CloudControlConfiguration conf = new CloudControlConfiguration(
				unassignedEntityIdKey(tenant.userId()), Instant.now(), "Test", CONTROL_SERVICE_ID,
				integrationId, nodeId, "/control/1");
		conf.setModified(conf.getCreated());
		conf.setControlReference("ref");
		conf.setEnabled(true);
		return controlDao.save(conf);
	}

	private void pollTask(UserLongCompositePK datumStreamId) {
		pollTaskDao.save(new CloudDatumStreamPollTaskEntity(datumStreamId, BasicClaimableJobState.Queued,
				TASK_DATE, TASK_DATE));
	}

	private UserLongCompositePK rakeTask(UserLongCompositePK datumStreamId) {
		return rakeTaskDao.save(new CloudDatumStreamRakeTaskEntity(
				unassignedEntityIdKey(datumStreamId.getUserId()), TASK_DATE, datumStreamId.getEntityId(),
				BasicClaimableJobState.Queued, TASK_DATE, Period.ofDays(1)));
	}

	private static CloudDatumStreamPollTaskEntityInput pollTaskInput() {
		final var input = new CloudDatumStreamPollTaskEntityInput();
		input.setState(BasicClaimableJobState.Completed);
		input.setExecuteAt(NEW_TASK_DATE);
		input.setStartAt(NEW_TASK_DATE);
		return input;
	}

	private static <T extends CloudDatumStreamRakeTaskEntityBaseInput> T rakeTaskInput(T input) {
		input.setState(BasicClaimableJobState.Completed);
		input.setExecuteAt(NEW_TASK_DATE);
		input.setOffset(Period.ofDays(7));
		return input;
	}

	private static CloudDatumStreamRakeTaskEntityInput rakeTaskInput(UserLongCompositePK datumStreamId) {
		final var input = rakeTaskInput(new CloudDatumStreamRakeTaskEntityInput());
		input.setDatumStreamId(datumStreamId.getEntityId());
		return input;
	}

	private static BasicFilter nodes(Long... nodeIds) {
		final BasicFilter filter = new BasicFilter();
		filter.setNodeIds(nodeIds);
		return filter;
	}

	private static Set<UserLongCompositePK> ids(
			Iterable<? extends Entity<UserLongCompositePK>> results) {
		return StreamSupport.stream(results.spliterator(), false).map(Entity::getId).collect(toSet());
	}

	@Test
	public void listDatumStreams_user_ownStreamsOnly() {
		// GIVEN
		a.userActor().become();

		// WHEN
		var results = biz.listConfigurationsForUser(a.userId(), null,
				CloudDatumStreamConfiguration.class);

		// THEN
		// @formatter:off
		then(ids(results))
			.as("Only the user's datum streams returned")
			.containsExactlyInAnyOrder(aStream, aPolicyStream)
			;
		// @formatter:on
	}

	@Test
	public void listDatumStreams_user_otherUserNode_notFound() {
		// GIVEN
		a.userActor().become();

		// WHEN
		var results = biz.listConfigurationsForUser(a.userId(), nodes(b.privateNodeId()),
				CloudDatumStreamConfiguration.class);

		// THEN
		// @formatter:off
		then(ids(results))
			.as("Other user's datum streams not found")
			.isEmpty()
			;
		// @formatter:on
	}

	@Test
	public void listDatumStreams_restrictedToken_policyNodeOnly() {
		// GIVEN
		a.restrictedTokenActor().become();

		// WHEN
		var results = biz.listConfigurationsForUser(a.userId(), new BasicFilter(),
				CloudDatumStreamConfiguration.class);

		// THEN
		// @formatter:off
		then(ids(results))
			.as("Only the policy node datum stream returned")
			.containsExactly(aPolicyStream)
			;
		// @formatter:on
	}

	@Test
	public void listDatumStreams_restrictedToken_someNonPolicyNodes_narrowed() {
		// GIVEN
		a.restrictedTokenActor().become();

		// WHEN
		var results = biz.listConfigurationsForUser(a.userId(),
				nodes(a.otherPrivateNodeId(), a.privateNodeId()), CloudDatumStreamConfiguration.class);

		// THEN
		// @formatter:off
		then(ids(results))
			.as("Non-policy node removed from the query")
			.containsExactly(aPolicyStream)
			;
		// @formatter:on
	}

	@Test
	public void listDatumStreams_restrictedToken_repeatedPolicyNode_allowed() {
		// GIVEN
		a.restrictedTokenActor().become();

		// WHEN
		var results = biz.listConfigurationsForUser(a.userId(),
				nodes(a.otherPrivateNodeId(), a.otherPrivateNodeId()),
				CloudDatumStreamConfiguration.class);

		// THEN
		// @formatter:off
		then(ids(results))
			.as("Repeated node ID does not prevent the policy node datum stream from being returned")
			.containsExactly(aPolicyStream)
			;
		// @formatter:on
	}

	@Test
	public void listDatumStreams_restrictedToken_repeatedNonPolicyNode_denied() {
		// GIVEN
		a.restrictedTokenActor().become();

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Repeated node ID outside the policy is still denied")
			.isThrownBy(() -> biz.listConfigurationsForUser(a.userId(),
					nodes(a.privateNodeId(), a.privateNodeId()),
					CloudDatumStreamConfiguration.class))
			;
		// @formatter:on
	}

	@Test
	public void listDatumStreams_restrictedToken_nonPolicyNode_denied() {
		// GIVEN
		a.restrictedTokenActor().become();

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Listing the datum streams of a non-policy node denied")
			.isThrownBy(() -> biz.listConfigurationsForUser(a.userId(), nodes(a.privateNodeId()),
					CloudDatumStreamConfiguration.class))
			;
		// @formatter:on
	}

	@Test
	public void listControls_restrictedToken_policyNodeOnly() {
		// GIVEN
		a.restrictedTokenActor().become();

		// WHEN
		var results = biz.listConfigurationsForUser(a.userId(), new BasicFilter(),
				CloudControlConfiguration.class);

		// THEN
		// @formatter:off
		then(ids(results))
			.as("Only the policy node control returned")
			.containsExactly(aPolicyControl)
			;
		// @formatter:on
	}

	@Test
	public void listControls_restrictedToken_nonPolicyNode_denied() {
		// GIVEN
		a.restrictedTokenActor().become();

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Listing the controls of a non-policy node denied")
			.isThrownBy(() -> biz.listConfigurationsForUser(a.userId(), nodes(a.privateNodeId()),
					CloudControlConfiguration.class))
			;
		// @formatter:on
	}

	@Test
	public void datumStreamForId_otherUserEntity_notFound() {
		// GIVEN
		a.userActor().become();

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Another user's datum stream is not found under the user's ID")
			.isThrownBy(() -> biz.configurationForId(
					new UserLongCompositePK(a.userId(), bStream.getEntityId()),
					CloudDatumStreamConfiguration.class))
			.returns(AuthorizationException.Reason.UNKNOWN_OBJECT, AuthorizationException::getReason)
			;
		// @formatter:on
	}

	@Test
	public void datumStreamForId_restrictedToken_nonPolicyNode_denied() {
		// GIVEN
		a.restrictedTokenActor().become();

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Viewing a non-policy node datum stream denied")
			.isThrownBy(() -> biz.configurationForId(aStream, CloudDatumStreamConfiguration.class))
			;
		// @formatter:on
	}

	@Test
	public void controlForId_restrictedToken_nonPolicyNode_denied() {
		// GIVEN
		a.restrictedTokenActor().become();

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Viewing a non-policy node control denied")
			.isThrownBy(() -> biz.configurationForId(aControl, CloudControlConfiguration.class))
			;
		// @formatter:on
	}

	@Test
	public void deleteDatumStream_restrictedToken_nonPolicyNode_denied() {
		// GIVEN
		a.restrictedTokenActor().become();
		saveActiveToken(List.of(aStream, aPolicyStream));

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Deleting a non-policy node datum stream denied")
			.isThrownBy(() -> biz.deleteConfiguration(aStream, CloudDatumStreamConfiguration.class))
			;
		then(datumStreamDao.get(aStream))
			.as("Datum stream not deleted")
			.isNotNull()
			;
		// @formatter:on
	}

	@Test
	public void deleteControl_restrictedToken_denied() {
		// GIVEN
		a.restrictedTokenActor().become();

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Deleting a control, which is related to an integration, requires no node policy")
			.isThrownBy(() -> biz.deleteConfiguration(aPolicyControl, CloudControlConfiguration.class))
			;
		then(controlDao.get(aPolicyControl))
			.as("Control not deleted")
			.isNotNull()
			;
		// @formatter:on
	}

	@Test
	public void updateDatumStreamEnabled_restrictedToken_nonPolicyNode_denied() {
		// GIVEN
		a.restrictedTokenActor().become();
		saveActiveToken(List.of(aStream, aPolicyStream));

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Disabling a non-policy node datum stream denied")
			.isThrownBy(() -> biz.updateConfigurationEnabled(aStream, false,
					CloudDatumStreamConfiguration.class))
			;
		then(datumStreamDao.get(aStream))
			.as("Datum stream still enabled")
			.isNotNull()
			.returns(true, CloudDatumStreamConfiguration::isEnabled)
			;
		// @formatter:on
	}

	@Test
	public void latestDatumStreamDatum_restrictedToken_nonPolicyNode_denied() {
		// GIVEN
		a.restrictedTokenActor().become();

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Reading the latest datum of a non-policy node datum stream denied")
			.isThrownBy(() -> biz.latestDatumStreamDatumForId(aStream))
			;
		// @formatter:on
	}

	@Test
	public void listDatumStreamDatum_restrictedToken_nonPolicyNode_denied() {
		// GIVEN
		a.restrictedTokenActor().become();

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Reading the datum of a non-policy node datum stream denied")
			.isThrownBy(() -> biz.listDatumStreamDatum(aStream, new BasicQueryFilter()))
			;
		// @formatter:on
	}

	/**
	 * Save the active token with datum streams, as if it had saved them last.
	 */
	private void saveActiveToken(Iterable<UserLongCompositePK> datumStreamIds) {
		for ( UserLongCompositePK id : datumStreamIds ) {
			final CloudDatumStreamConfiguration conf = datumStreamDao.get(id);
			conf.setTokenId(SecurityUtils.currentTokenId());
			datumStreamDao.save(conf);
		}
	}

	private void thenDenied(String description, ThrowingCallable call) {
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as(description)
			.isThrownBy(call)
			.returns(AuthorizationException.Reason.ACCESS_DENIED, AuthorizationException::getReason)
			;
		// @formatter:on
	}

	private void thenPollTaskUnchanged(UserLongCompositePK datumStreamId) {
		// @formatter:off
		then(pollTaskDao.get(datumStreamId))
			.as("Poll task still exists")
			.isNotNull()
			.as("Poll task unchanged")
			.returns(BasicClaimableJobState.Queued, CloudDatumStreamPollTaskEntity::getState)
			.returns(TASK_DATE, CloudDatumStreamPollTaskEntity::getExecuteAt)
			;
		// @formatter:on
	}

	private void thenRakeTaskUnchanged(UserLongCompositePK taskId, UserLongCompositePK datumStreamId) {
		// @formatter:off
		then(rakeTaskDao.get(taskId))
			.as("Rake task still exists")
			.isNotNull()
			.as("Rake task unchanged")
			.returns(datumStreamId.getEntityId(), CloudDatumStreamRakeTaskEntity::getDatumStreamId)
			.returns(BasicClaimableJobState.Queued, CloudDatumStreamRakeTaskEntity::getState)
			.returns(TASK_DATE, CloudDatumStreamRakeTaskEntity::getExecuteAt)
			;
		// @formatter:on
	}

	@Test
	public void listTasks_unrestrictedToken_ownTasksOnly() {
		// GIVEN
		a.tokenActor().become();

		// THEN
		// @formatter:off
		then(ids(biz.listDatumStreamPollTasksForUser(a.userId(), null)))
			.as("All the user's poll tasks returned")
			.containsExactlyInAnyOrder(aStream, aPolicyStream)
			;
		then(ids(biz.listDatumStreamRakeTasksForUser(a.userId(), null)))
			.as("All the user's rake tasks returned")
			.containsExactlyInAnyOrder(aRakeTask, aPolicyRakeTask)
			;
		// @formatter:on
	}

	private List<BasicFilter> filtersWithPolicyNodeResults() {
		final BasicFilter streams = new BasicFilter();
		streams.setDatumStreamIds(new Long[] { aStream.getEntityId(), aPolicyStream.getEntityId() });
		return Arrays.asList(null, new BasicFilter(), streams,
				nodes(a.otherPrivateNodeId(), a.privateNodeId()));
	}

	@Test
	public void listTasks_restrictedToken_policyNodeOnly() {
		// GIVEN
		a.restrictedTokenActor().become();

		// THEN
		// @formatter:off
		for ( BasicFilter filter : filtersWithPolicyNodeResults() ) {
			then(ids(biz.listDatumStreamPollTasksForUser(a.userId(), filter)))
				.as("Only the policy node's poll task returned for filter %s", filter)
				.containsExactly(aPolicyStream)
				;
			then(ids(biz.listDatumStreamRakeTasksForUser(a.userId(), filter)))
				.as("Only the policy node's rake task returned for filter %s", filter)
				.containsExactly(aPolicyRakeTask)
				;
		}
		// @formatter:on
	}

	@Test
	public void listTasks_restrictedToken_nonPolicyTask_notFound() {
		// GIVEN
		a.restrictedTokenActor().become();
		final BasicFilter streamFilter = new BasicFilter();
		streamFilter.setDatumStreamId(aStream.getEntityId());
		final BasicFilter taskFilter = new BasicFilter();
		taskFilter.setTaskId(aRakeTask.getEntityId());

		// THEN
		// @formatter:off
		then(ids(biz.listDatumStreamPollTasksForUser(a.userId(), streamFilter)))
			.as("Poll task of non-policy node not found by its datum stream")
			.isEmpty()
			;
		then(ids(biz.listDatumStreamRakeTasksForUser(a.userId(), taskFilter)))
			.as("Rake task of non-policy node not found by its ID")
			.isEmpty()
			;
		// @formatter:on
	}

	@Test
	public void listTasks_restrictedToken_nonPolicyNode_denied() {
		// GIVEN
		a.restrictedTokenActor().become();

		// THEN
		thenDenied("Listing the poll tasks of a non-policy node denied",
				() -> biz.listDatumStreamPollTasksForUser(a.userId(), nodes(a.privateNodeId())));
		thenDenied("Listing the rake tasks of a non-policy node denied",
				() -> biz.listDatumStreamRakeTasksForUser(a.userId(), nodes(a.privateNodeId())));
	}

	@Test
	public void changePollTask_restrictedToken_nonPolicyNode_denied() {
		// GIVEN
		a.restrictedTokenActor().become();

		// THEN
		thenDenied("Stopping the poll task of a non-policy node denied",
				() -> biz.updateDatumStreamPollTaskState(aStream, BasicClaimableJobState.Completed));
		thenDenied("Stopping the queued poll task of a non-policy node denied",
				() -> biz.updateDatumStreamPollTaskState(aStream, BasicClaimableJobState.Completed,
						BasicClaimableJobState.Queued));
		thenDenied("Saving the poll task of a non-policy node denied",
				() -> biz.saveDatumStreamPollTask(aStream, pollTaskInput()));
		thenDenied("Saving the queued poll task of a non-policy node denied", () -> biz
				.saveDatumStreamPollTask(aStream, pollTaskInput(), BasicClaimableJobState.Queued));
		thenDenied("Deleting the poll task of a non-policy node denied",
				() -> biz.deleteDatumStreamPollTask(aStream));
		thenPollTaskUnchanged(aStream);
	}

	@Test
	public void changePollTask_restrictedToken_policyNode_allowed() {
		// GIVEN
		a.restrictedTokenActor().become();

		// THEN
		// @formatter:off
		then(biz.updateDatumStreamPollTaskState(aPolicyStream, BasicClaimableJobState.Completed))
			.as("Poll task of policy node stopped")
			.returns(BasicClaimableJobState.Completed, CloudDatumStreamPollTaskEntity::getState)
			;
		then(biz.saveDatumStreamPollTask(aPolicyStream, pollTaskInput()))
			.as("Poll task of policy node saved")
			.returns(NEW_TASK_DATE, CloudDatumStreamPollTaskEntity::getExecuteAt)
			;
		biz.deleteDatumStreamPollTask(aPolicyStream);
		then(pollTaskDao.get(aPolicyStream))
			.as("Poll task of policy node deleted")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void changeRakeTask_restrictedToken_nonPolicyNode_denied() {
		// GIVEN
		a.restrictedTokenActor().become();

		// THEN
		thenDenied("Stopping the rake task of a non-policy node denied",
				() -> biz.updateDatumStreamRakeTaskState(aRakeTask, BasicClaimableJobState.Completed));
		thenDenied("Saving the rake task of a non-policy node denied",
				() -> biz.saveDatumStreamRakeTask(aRakeTask, rakeTaskInput(aStream)));
		thenDenied("Moving the rake task of a non-policy node to a policy node denied",
				() -> biz.saveDatumStreamRakeTask(aRakeTask, rakeTaskInput(aPolicyStream)));
		thenDenied("Moving the queued rake task of a non-policy node to a policy node denied",
				() -> biz.saveDatumStreamRakeTask(aRakeTask, rakeTaskInput(aPolicyStream),
						BasicClaimableJobState.Queued));
		thenDenied("Deleting the rake task of a non-policy node denied",
				() -> biz.deleteDatumStreamRakeTask(aRakeTask));
		thenRakeTaskUnchanged(aRakeTask, aStream);
	}

	@Test
	public void changeRakeTask_restrictedToken_policyNode_toNonPolicyNode_denied() {
		// GIVEN
		a.restrictedTokenActor().become();

		// THEN
		thenDenied("Moving the rake task of a policy node to a non-policy node denied",
				() -> biz.saveDatumStreamRakeTask(aPolicyRakeTask, rakeTaskInput(aStream)));
		thenDenied("Creating a rake task for a non-policy node denied", () -> biz
				.saveDatumStreamRakeTask(unassignedEntityIdKey(a.userId()), rakeTaskInput(aStream)));
		thenRakeTaskUnchanged(aPolicyRakeTask, aPolicyStream);
	}

	@Test
	public void changeRakeTask_restrictedToken_policyNode_allowed() {
		// GIVEN
		a.restrictedTokenActor().become();

		// THEN
		// @formatter:off
		then(biz.updateDatumStreamRakeTaskState(aPolicyRakeTask, BasicClaimableJobState.Completed))
			.as("Rake task of policy node stopped")
			.returns(BasicClaimableJobState.Completed, CloudDatumStreamRakeTaskEntity::getState)
			;
		then(biz.saveDatumStreamRakeTask(aPolicyRakeTask, rakeTaskInput(aPolicyStream)))
			.as("Rake task of policy node saved")
			.returns(NEW_TASK_DATE, CloudDatumStreamRakeTaskEntity::getExecuteAt)
			;
		then(biz.saveDatumStreamRakeTask(unassignedEntityIdKey(a.userId()), rakeTaskInput(aPolicyStream)))
			.as("Rake task of policy node created")
			.returns(aPolicyStream.getEntityId(), CloudDatumStreamRakeTaskEntity::getDatumStreamId)
			;
		biz.deleteDatumStreamRakeTask(aPolicyRakeTask);
		then(rakeTaskDao.get(aPolicyRakeTask))
			.as("Rake task of policy node deleted")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void changeRakeTask_restrictedToken_unknownTask() {
		// GIVEN
		a.restrictedTokenActor().become();
		final UserLongCompositePK unknown = new UserLongCompositePK(a.userId(), randomLong());

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Saving a rake task that does not exist is an unknown object")
			.isThrownBy(() -> biz.saveDatumStreamRakeTask(unknown, rakeTaskInput(aPolicyStream)))
			.returns(AuthorizationException.Reason.UNKNOWN_OBJECT, AuthorizationException::getReason)
			;
		thenExceptionOfType(AuthorizationException.class)
			.as("Stopping a rake task that does not exist is an unknown object")
			.isThrownBy(() -> biz.updateDatumStreamRakeTaskState(unknown, BasicClaimableJobState.Completed))
			.returns(AuthorizationException.Reason.UNKNOWN_OBJECT, AuthorizationException::getReason)
			;
		// @formatter:on
	}

	@Test
	public void replaceRakeTasks_restrictedToken_nonPolicyNode_denied() {
		// GIVEN
		a.restrictedTokenActor().become();

		// THEN
		thenDenied("Replacing the rake tasks of a non-policy node denied",
				() -> biz.replaceDatumStreamRakeTasks(aStream,
						List.of(rakeTaskInput(new CloudDatumStreamRakeTaskEntityBaseInput()))));
		thenDenied("Replacing the rake tasks of a non-policy node with nothing denied",
				() -> biz.replaceDatumStreamRakeTasks(aStream, List.of()));
		thenRakeTaskUnchanged(aRakeTask, aStream);
	}

	@Test
	public void replaceRakeTasks_restrictedToken_policyNode_allowed() {
		// GIVEN
		a.restrictedTokenActor().become();

		// THEN
		// @formatter:off
		then(biz.replaceDatumStreamRakeTasks(aPolicyStream,
				List.of(rakeTaskInput(new CloudDatumStreamRakeTaskEntityBaseInput()))))
			.as("Rake tasks of policy node replaced")
			.hasSize(1)
			;
		then(biz.replaceDatumStreamRakeTasks(aPolicyStream, List.of()))
			.as("Rake tasks of policy node replaced with nothing")
			.isEmpty()
			;
		then(rakeTaskDao.findAll(a.userId(), null))
			.as("Only the rake task of the other node is left")
			.extracting(Entity::getId)
			.containsExactly(aRakeTask)
			;
		// @formatter:on
	}

	@Test
	public void stopTasks_unrestrictedToken_nodeOfOtherAccount_allowed() {
		// GIVEN
		// the node of the datum stream now belongs to another account
		jdbcTemplate.update("UPDATE solaruser.user_node SET user_id = ? WHERE node_id = ?", b.userId(),
				a.privateNodeId());
		a.tokenActor().become();

		// THEN
		// @formatter:off
		then(biz.updateDatumStreamPollTaskState(aStream, BasicClaimableJobState.Completed))
			.as("Own poll task stopped")
			.returns(BasicClaimableJobState.Completed, CloudDatumStreamPollTaskEntity::getState)
			;
		then(biz.updateDatumStreamRakeTaskState(aRakeTask, BasicClaimableJobState.Completed))
			.as("Own rake task stopped")
			.returns(BasicClaimableJobState.Completed, CloudDatumStreamRakeTaskEntity::getState)
			;
		biz.deleteDatumStreamPollTask(aStream);
		then(pollTaskDao.get(aStream))
			.as("Own poll task deleted")
			.isNull()
			;
		biz.deleteDatumStreamRakeTask(aRakeTask);
		then(rakeTaskDao.get(aRakeTask))
			.as("Own rake task deleted")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void listMappings_otherUserNode_notFound() {
		// GIVEN
		a.tokenActor().become();
		final BasicFilter mappingFilter = nodes(a.privateNodeId(), b.privateNodeId());
		mappingFilter.setDatumStreamMappingId(aMapping.getEntityId());

		// THEN
		// @formatter:off
		then(ids(biz.listConfigurationsForUser(a.userId(), nodes(b.privateNodeId()),
				CloudDatumStreamMappingConfiguration.class)))
			.as("Other user's mapping not found with their node ID")
			.isEmpty()
			;
		then(ids(biz.listConfigurationsForUser(a.userId(), mappingFilter,
				CloudDatumStreamMappingConfiguration.class)))
			.as("Only the requested mapping returned")
			.containsExactly(aMapping)
			;
		// @formatter:on
	}

	private void thenPropertyUnchanged(UserLongCompositePK mappingId) {
		// @formatter:off
		then(propertyDao.get(property(mappingId)))
			.as("Property still exists")
			.isNotNull()
			.as("Property unchanged")
			.returns("watts", CloudDatumStreamPropertyConfiguration::getPropertyName)
			.returns(true, CloudDatumStreamPropertyConfiguration::isEnabled)
			;
		// @formatter:on
	}

	@Test
	public void changeProperties_restrictedToken_nonPolicyNode_denied() {
		// GIVEN
		a.restrictedTokenActor().become();
		saveActiveToken(List.of(aStream, aPolicyStream));

		// THEN
		thenDenied("Replacing the properties of a non-policy node mapping denied", () -> biz
				.replaceDatumStreamPropertyConfiguration(aMapping, List.of(propertyInput("changed"))));
		thenDenied("Removing all properties of a non-policy node mapping denied",
				() -> biz.replaceDatumStreamPropertyConfiguration(aMapping, List.of()));
		thenDenied("Saving a property of a non-policy node mapping denied",
				() -> biz.saveConfiguration(property(aMapping), propertyInput("changed")));
		thenDenied("Disabling a property of a non-policy node mapping denied",
				() -> biz.updateConfigurationEnabled(property(aMapping), false,
						CloudDatumStreamPropertyConfiguration.class));
		thenDenied("Deleting a property of a non-policy node mapping denied", () -> biz
				.deleteConfiguration(property(aMapping), CloudDatumStreamPropertyConfiguration.class));
		thenPropertyUnchanged(aMapping);
	}

	@Test
	public void changeProperties_restrictedToken_sharedMapping_denied() {
		// GIVEN
		// the mapping of the policy node is also used by another node
		final UserLongCompositePK other = datumStream(a, aPolicyMapping.getEntityId(), a.publicNodeId());
		a.restrictedTokenActor().become();
		saveActiveToken(List.of(aPolicyStream, other));

		// THEN
		thenDenied("Removing all properties of a mapping shared with a non-policy node denied",
				() -> biz.replaceDatumStreamPropertyConfiguration(aPolicyMapping, List.of()));
		thenDenied("Deleting a property of a mapping shared with a non-policy node denied",
				() -> biz.deleteConfiguration(property(aPolicyMapping),
						CloudDatumStreamPropertyConfiguration.class));
		thenPropertyUnchanged(aPolicyMapping);
	}

	@Test
	public void changeProperties_restrictedToken_policyNode_allowed() {
		// GIVEN
		a.restrictedTokenActor().become();
		saveActiveToken(List.of(aStream, aPolicyStream));

		// THEN
		// @formatter:off
		then(biz.saveConfiguration(property(aPolicyMapping), propertyInput("changed")))
			.as("Property of policy node mapping saved")
			.returns("changed", CloudDatumStreamPropertyConfiguration::getPropertyName)
			;
		biz.deleteConfiguration(property(aPolicyMapping), CloudDatumStreamPropertyConfiguration.class);
		then(propertyDao.get(property(aPolicyMapping)))
			.as("Property of policy node mapping deleted")
			.isNull()
			;
		then(biz.replaceDatumStreamPropertyConfiguration(aPolicyMapping, List.of(propertyInput("new"))))
			.as("Properties of policy node mapping replaced")
			.hasSize(1)
			;
		then(biz.replaceDatumStreamPropertyConfiguration(aPolicyMapping, List.of()))
			.as("All properties of policy node mapping removed")
			.isEmpty()
			;
		// @formatter:on
		thenPropertyUnchanged(aMapping);
	}

	private Set<Long> propertyMappingIds(BasicFilter filter) {
		return StreamSupport
				.stream(biz.listConfigurationsForUser(a.userId(), filter,
						CloudDatumStreamPropertyConfiguration.class).spliterator(), false)
				.map(CloudDatumStreamPropertyConfiguration::getDatumStreamMappingId).collect(toSet());
	}

	private static BasicFilter mappings(UserLongCompositePK... mappingIds) {
		final BasicFilter filter = new BasicFilter();
		filter.setDatumStreamMappingIds(
				Arrays.stream(mappingIds).map(UserLongCompositePK::getEntityId).toArray(Long[]::new));
		return filter;
	}

	@Test
	public void readProperties_restrictedToken_policyNodeOnly() {
		// GIVEN
		final UserLongCompositePK unusedMapping = mapping(a, integration(a));
		propertyDao.save(propertyInput("watts").toEntity(property(unusedMapping)));
		a.restrictedTokenActor().become();

		// THEN
		// @formatter:off
		then(propertyMappingIds(new BasicFilter()))
			.as("Properties of the policy node mapping and of a mapping without any node returned")
			.containsExactlyInAnyOrder(aPolicyMapping.getEntityId(), unusedMapping.getEntityId())
			;
		then(propertyMappingIds(mappings(aMapping, aPolicyMapping)))
			.as("Properties of the non-policy node mapping removed")
			.containsExactly(aPolicyMapping.getEntityId())
			;
		then(propertyMappingIds(mappings(aMapping)))
			.as("No properties of the non-policy node mapping returned")
			.isEmpty()
			;
		then(biz.configurationForId(property(aPolicyMapping),
				CloudDatumStreamPropertyConfiguration.class))
			.as("Property of the policy node mapping returned")
			.isNotNull()
			;
		// @formatter:on
		thenDenied("Viewing a property of a non-policy node mapping denied", () -> biz
				.configurationForId(property(aMapping), CloudDatumStreamPropertyConfiguration.class));
	}

	@Test
	public void properties_unrestrictedToken_nodeOfOtherAccount_allowed() {
		// GIVEN
		// the node of the datum stream now belongs to another account
		jdbcTemplate.update("UPDATE solaruser.user_node SET user_id = ? WHERE node_id = ?", b.userId(),
				a.privateNodeId());
		a.tokenActor().become();

		// THEN
		// @formatter:off
		then(propertyMappingIds(new BasicFilter()))
			.as("All the user's properties returned")
			.containsExactlyInAnyOrder(aMapping.getEntityId(), aPolicyMapping.getEntityId())
			;
		then(biz.configurationForId(property(aMapping), CloudDatumStreamPropertyConfiguration.class))
			.as("Own property returned")
			.isNotNull()
			;
		then(biz.saveConfiguration(property(aMapping), propertyInput("changed")))
			.as("Own property saved")
			.returns("changed", CloudDatumStreamPropertyConfiguration::getPropertyName)
			;
		then(biz.replaceDatumStreamPropertyConfiguration(aMapping, List.of()))
			.as("Own properties removed")
			.isEmpty()
			;
		// @formatter:on
	}

	@Test
	public void saveDatumStream_restrictedToken_nonPolicyNode_denied() {
		// GIVEN
		a.restrictedTokenActor().become();
		saveActiveToken(List.of(aStream, aPolicyStream));

		// THEN
		thenDenied("Saving a non-policy node datum stream denied", () -> biz.saveConfiguration(aStream,
				datumStreamInput(a, aMapping.getEntityId(), a.privateNodeId())));
		thenDenied("Moving a non-policy node datum stream to a policy node denied",
				() -> biz.saveConfiguration(aStream,
						datumStreamInput(a, aMapping.getEntityId(), a.otherPrivateNodeId())));
		thenDenied("Removing the node of a non-policy node datum stream denied",
				() -> biz.saveConfiguration(aStream, datumStreamInput(a, aMapping.getEntityId(), null)));
		thenDenied("Moving a policy node datum stream to a non-policy node denied",
				() -> biz.saveConfiguration(aPolicyStream,
						datumStreamInput(a, aMapping.getEntityId(), a.privateNodeId())));

		// @formatter:off
		then(datumStreamDao.get(aStream))
			.as("Datum stream unchanged")
			.returns(a.privateNodeId(), CloudDatumStreamConfiguration::getObjectId)
			.returns("Test", CloudDatumStreamConfiguration::getName)
			;
		// @formatter:on
	}

	@Test
	public void saveDatumStream_restrictedToken_policyNode_allowed() {
		// GIVEN
		a.restrictedTokenActor().become();
		saveActiveToken(List.of(aStream, aPolicyStream));
		final var input = datumStreamInput(a, aPolicyMapping.getEntityId(), a.otherPrivateNodeId());

		// THEN
		// @formatter:off
		then(biz.saveConfiguration(aPolicyStream, input))
			.as("Policy node datum stream saved")
			.returns("Changed", CloudDatumStreamConfiguration::getName)
			;
		then(biz.saveConfiguration(unassignedEntityIdKey(a.userId()), input))
			.as("Policy node datum stream created")
			.returns(a.otherPrivateNodeId(), CloudDatumStreamConfiguration::getObjectId)
			;
		// @formatter:on
	}

	@Test
	public void saveDatumStream_unrestrictedToken_nodeOfOtherAccount_allowed() {
		// GIVEN
		// the node of the datum stream now belongs to another account
		jdbcTemplate.update("UPDATE solaruser.user_node SET user_id = ? WHERE node_id = ?", b.userId(),
				a.privateNodeId());
		a.tokenActor().become();

		// THEN
		// @formatter:off
		then(biz.saveConfiguration(aStream,
				datumStreamInput(a, aMapping.getEntityId(), a.publicNodeId())))
			.as("Own datum stream moved to an owned node")
			.returns(a.publicNodeId(), CloudDatumStreamConfiguration::getObjectId)
			;
		// @formatter:on
	}

}
