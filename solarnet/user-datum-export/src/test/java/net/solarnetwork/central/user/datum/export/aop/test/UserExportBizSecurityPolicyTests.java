/* ==================================================================
 * UserExportBizSecurityPolicyTests.java - 28/12/2026 9:30:00 am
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

package net.solarnetwork.central.user.datum.export.aop.test;

import static net.solarnetwork.central.domain.UserLongCompositePK.unassignedEntityIdKey;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.central.test.aop.SecuredProxies.securedProxy;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import java.time.Instant;
import java.time.InstantSource;
import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.BDDMockito;
import org.springframework.security.crypto.encrypt.Encryptors;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.export.biz.DatumExportDestinationService;
import net.solarnetwork.central.datum.export.biz.DatumExportOutputFormatService;
import net.solarnetwork.central.datum.export.domain.OutputCompressionType;
import net.solarnetwork.central.datum.export.domain.ScheduleType;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.test.tenant.SecurityContextExtension;
import net.solarnetwork.central.test.tenant.TestActor;
import net.solarnetwork.central.test.tenant.TestTenant;
import net.solarnetwork.central.test.tenant.TestTenants;
import net.solarnetwork.central.test.tenant.TestToken;
import net.solarnetwork.central.user.dao.UserDao;
import net.solarnetwork.central.user.datum.export.aop.UserExportSecurityAspect;
import net.solarnetwork.central.user.datum.export.biz.UserExportBiz;
import net.solarnetwork.central.user.datum.export.biz.UserExportTaskBiz;
import net.solarnetwork.central.user.datum.export.biz.dao.DaoUserExportBiz;
import net.solarnetwork.central.user.datum.export.dao.UserAdhocDatumExportTaskInfoDao;
import net.solarnetwork.central.user.datum.export.dao.UserDatumExportTaskInfoDao;
import net.solarnetwork.central.user.datum.export.dao.mybatis.MyBatisUserDataConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.mybatis.MyBatisUserDatumExportConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.mybatis.MyBatisUserDestinationConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.mybatis.MyBatisUserOutputConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.mybatis.test.AbstractMyBatisUserDaoTestSupport;
import net.solarnetwork.central.user.datum.export.domain.UserDataConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDestinationConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserOutputConfiguration;
import net.solarnetwork.domain.BasicSecurityPolicy;

/**
 * Verify that datum export configurations follow the security token they are
 * saved with, with the {@code UserExportSecurityAspect} aspect applied, using
 * the database.
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(SecurityContextExtension.class)
public class UserExportBizSecurityPolicyTests extends AbstractMyBatisUserDaoTestSupport {

	/** The kinds of configurations. */
	private enum Kind {
		Data,
		Output,
		Destination,
		Export;
	}

	private TestTenant a;
	private MyBatisUserDatumExportConfigurationDao exportDao;
	private MyBatisUserDataConfigurationDao dataDao;
	private MyBatisUserDestinationConfigurationDao destinationDao;
	private MyBatisUserOutputConfigurationDao outputDao;
	private UserExportTaskBiz taskBiz;
	private UserExportBiz biz;

	@BeforeEach
	public void setupTenants() {
		final TestTenants tenants = new TestTenants();
		a = tenants.a();
		tenants.insert(jdbcTemplate);

		exportDao = new MyBatisUserDatumExportConfigurationDao();
		exportDao.setSqlSessionFactory(getSqlSessionFactory());
		dataDao = new MyBatisUserDataConfigurationDao();
		dataDao.setSqlSessionFactory(getSqlSessionFactory());
		destinationDao = new MyBatisUserDestinationConfigurationDao();
		destinationDao.setSqlSessionFactory(getSqlSessionFactory());
		outputDao = new MyBatisUserOutputConfigurationDao();
		outputDao.setSqlSessionFactory(getSqlSessionFactory());

		final var outputService = mock(DatumExportOutputFormatService.class);
		given(outputService.getId()).willReturn("test");
		given(outputService.getSettingUid()).willReturn("test.output");
		final var destinationService = mock(DatumExportDestinationService.class);
		given(destinationService.getId()).willReturn("test");
		given(destinationService.getSettingUid()).willReturn("test.destination");

		taskBiz = mock(UserExportTaskBiz.class);
		biz = securedProxy((UserExportBiz) new DaoUserExportBiz(InstantSource.system(),
				mock(UserDao.class), exportDao, dataDao, destinationDao, outputDao,
				mock(UserDatumExportTaskInfoDao.class), mock(UserAdhocDatumExportTaskInfoDao.class),
				taskBiz, Encryptors.noOpText(), List.of(outputService), List.of(destinationService)),
				new UserExportSecurityAspect(tenants.ownershipDao(), exportDao, dataDao, destinationDao,
						outputDao)).proxy();
	}

	private UserLongCompositePK pk(@Nullable Long id) {
		return (id != null ? new UserLongCompositePK(a.userId(), id)
				: unassignedEntityIdKey(a.userId()));
	}

	/** Get a filter that matches only what the restricted token allows. */
	private DatumFilterCommand allowedFilter() {
		return filter(new Long[] { a.otherPrivateNodeId() }, new String[] { a.sourceIds().getFirst() });
	}

	private static DatumFilterCommand filter(Long @Nullable [] nodeIds, String @Nullable [] sourceIds) {
		final var filter = new DatumFilterCommand();
		filter.setNodeIds(nodeIds);
		filter.setSourceIds(sourceIds);
		return filter;
	}

	private UserDataConfiguration data(@Nullable Long id, @Nullable DatumFilterCommand filter) {
		final var config = new UserDataConfiguration(pk(id), Instant.now(), randomString(), "test");
		config.setFilter(filter);
		return config;
	}

	private UserOutputConfiguration output(@Nullable Long id) {
		return new UserOutputConfiguration(pk(id), Instant.now(), randomString(), "test",
				OutputCompressionType.None);
	}

	private UserDestinationConfiguration destination(@Nullable Long id) {
		return new UserDestinationConfiguration(pk(id), Instant.now(), randomString(), "test");
	}

	private UserDatumExportConfiguration export(@Nullable Long id) {
		return new UserDatumExportConfiguration(pk(id), Instant.now(), randomString(),
				ScheduleType.Daily, 0, Instant.now());
	}

	/** Save a configuration that the restricted token allows. */
	private Long save(Kind kind, @Nullable Long id) {
		return switch (kind) {
			case Data -> biz.saveConfiguration(data(id, allowedFilter()));
			case Output -> biz.saveConfiguration(output(id));
			case Destination -> biz.saveConfiguration(destination(id));
			case Export -> biz.saveDatumExportConfiguration(export(id));
		};
	}

	private Long saveAs(TestActor actor, Kind kind) {
		actor.become();
		return save(kind, null);
	}

	private void delete(Kind kind, Long id) {
		switch (kind) {
			case Data -> biz.deleteConfiguration(data(id, allowedFilter()));
			case Output -> biz.deleteConfiguration(output(id));
			case Destination -> biz.deleteConfiguration(destination(id));
			case Export -> biz.deleteDatumExportConfiguration(export(id));
		}
	}

	private @Nullable Object stored(Kind kind, Long id) {
		return switch (kind) {
			case Data -> dataDao.get(pk(id), a.userId());
			case Output -> outputDao.get(pk(id), a.userId());
			case Destination -> destinationDao.get(pk(id), a.userId());
			case Export -> exportDao.get(pk(id), a.userId());
		};
	}

	private @Nullable String storedTokenId(Kind kind, Long id) {
		return switch (stored(kind, id)) {
			case UserDataConfiguration c -> c.getTokenId();
			case UserOutputConfiguration c -> c.getTokenId();
			case UserDestinationConfiguration c -> c.getTokenId();
			case UserDatumExportConfiguration c -> c.getTokenId();
			case null, default -> throw new IllegalStateException("Not stored");
		};
	}

	private TestActor newRestrictedTokenActor() {
		final TestToken token = a.newToken(SecurityTokenType.User,
				BasicSecurityPolicy.builder().withNodeIds(Set.of(a.otherPrivateNodeId()))
						.withSourceIds(Set.of(a.sourceIds().getFirst())).build());
		token.insert(jdbcTemplate);
		return TestActor.token("other restricted token", token);
	}

	private static void thenDenied(String description, Runnable action) {
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as(description)
			.isThrownBy(action::run)
			.returns(Reason.ACCESS_DENIED, from(AuthorizationException::getReason))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@EnumSource(Kind.class)
	public void save_storesToken(Kind kind) {
		// WHEN
		final Long tokenId = saveAs(a.tokenActor(), kind);
		final Long restrictedId = saveAs(a.restrictedTokenActor(), kind);
		final Long userId = saveAs(a.userActor(), kind);

		// THEN
		// @formatter:off
		then(storedTokenId(kind, tokenId))
			.as("Token stored")
			.isEqualTo(a.userToken().tokenId())
			;
		then(storedTokenId(kind, restrictedId))
			.as("Restricted token stored")
			.isEqualTo(a.restrictedUserToken().tokenId())
			;
		then(storedTokenId(kind, userId))
			.as("No token for a user")
			.isNull()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@EnumSource(Kind.class)
	public void update_byUser_removesToken(Kind kind) {
		// GIVEN
		final Long id = saveAs(a.restrictedTokenActor(), kind);

		// WHEN
		a.userActor().become();
		save(kind, id);

		// THEN
		then(storedTokenId(kind, id)).as("Token removed").isNull();
	}

	@ParameterizedTest
	@EnumSource(Kind.class)
	public void change_byUnrestrictedToken(Kind kind) {
		// GIVEN
		final Long byUser = saveAs(a.userActor(), kind);
		final Long byToken = saveAs(a.restrictedTokenActor(), kind);

		// WHEN
		a.tokenActor().become();
		save(kind, byUser);
		save(kind, byToken);

		// THEN
		// @formatter:off
		then(List.of(byUser, byToken))
			.as("Every configuration can be changed, and has the token that did")
			.allSatisfy(id -> then(storedTokenId(kind, id)).isEqualTo(a.userToken().tokenId()))
			;
		// @formatter:on
		delete(kind, byUser);
		then(stored(kind, byUser)).as("Deleted").isNull();
	}

	@ParameterizedTest
	@EnumSource(Kind.class)
	public void change_byTokenRestrictedOnlyInTime(Kind kind) {
		// GIVEN
		final Long id = saveAs(a.restrictedTokenActor(), kind);
		final TestToken token = a.newToken(SecurityTokenType.User, BasicSecurityPolicy.builder()
				.withNotAfter(Instant.now().plusSeconds(3600)).withRefreshAllowed(false).build());
		token.insert(jdbcTemplate);

		// WHEN
		TestActor.token("time token", token).become();
		save(kind, id);

		// THEN
		then(storedTokenId(kind, id)).as("Changed by the token").isEqualTo(token.tokenId());
	}

	@ParameterizedTest
	@EnumSource(Kind.class)
	public void change_byRestrictedToken_own(Kind kind) {
		// GIVEN
		final Long id = saveAs(a.restrictedTokenActor(), kind);
		final Object before = stored(kind, id);

		// WHEN
		save(kind, id);

		// THEN
		then(stored(kind, id)).as("Updated").isNotNull().usingRecursiveComparison().isNotEqualTo(before);
		then(storedTokenId(kind, id)).as("Token kept").isEqualTo(a.restrictedUserToken().tokenId());

		// WHEN
		delete(kind, id);

		// THEN
		then(stored(kind, id)).as("Deleted").isNull();
	}

	@ParameterizedTest
	@EnumSource(Kind.class)
	public void change_byRestrictedToken_notOwn_denied(Kind kind) {
		// GIVEN
		final List<Long> ids = List.of(saveAs(a.userActor(), kind), saveAs(a.tokenActor(), kind),
				saveAs(newRestrictedTokenActor(), kind));
		final List<Object> before = ids.stream().map(id -> stored(kind, id)).toList();

		// THEN
		a.restrictedTokenActor().become();
		for ( Long id : ids ) {
			thenDenied("Cannot be updated", () -> save(kind, id));
			thenDenied("Cannot be deleted", () -> delete(kind, id));
		}
		// @formatter:off
		then(ids.stream().map(id -> stored(kind, id)))
			.as("Nothing changed")
			.usingRecursiveFieldByFieldElementComparator()
			.containsExactlyElementsOf(before)
			;
		// @formatter:on
	}

	private Long saveExportWith(TestActor actor, Kind kind, Long id) {
		final var export = export(null);
		switch (kind) {
			case Data -> export.setUserDataConfigurationId(id);
			case Output -> export.setUserOutputConfigurationId(id);
			case Destination -> export.setUserDestinationConfigurationId(id);
			default -> throw new IllegalArgumentException(kind.toString());
		}
		actor.become();
		return biz.saveDatumExportConfiguration(export);
	}

	@ParameterizedTest
	@EnumSource(value = Kind.class, mode = EnumSource.Mode.EXCLUDE, names = "Export")
	public void change_byRestrictedToken_own_usedByOtherExport_denied(Kind kind) {
		// GIVEN
		final Long usedByUser = saveAs(a.restrictedTokenActor(), kind);
		saveExportWith(a.userActor(), kind, usedByUser);
		final Long usedByToken = saveAs(a.restrictedTokenActor(), kind);
		saveExportWith(a.restrictedTokenActor(), kind, usedByToken);
		saveExportWith(a.tokenActor(), kind, usedByToken);

		// THEN
		a.restrictedTokenActor().become();
		for ( Long id : List.of(usedByUser, usedByToken) ) {
			thenDenied("Cannot be updated, as that changes the other export", () -> save(kind, id));
			thenDenied("Cannot be deleted", () -> delete(kind, id));
		}
	}

	@ParameterizedTest
	@EnumSource(value = Kind.class, mode = EnumSource.Mode.EXCLUDE, names = "Export")
	public void change_byRestrictedToken_own_usedByOwnExport(Kind kind) {
		// GIVEN
		final Long id = saveAs(a.restrictedTokenActor(), kind);
		saveExportWith(a.restrictedTokenActor(), kind, id);
		saveExportWith(a.userActor(), kind, saveAs(a.restrictedTokenActor(), kind));
		final Object before = stored(kind, id);

		// WHEN
		a.restrictedTokenActor().become();
		save(kind, id);

		// THEN
		then(stored(kind, id)).as("Updated").usingRecursiveComparison().isNotEqualTo(before);
	}

	@Test
	public void saveData_restrictedToken_outsidePolicy_denied() {
		// GIVEN
		final Long[] nodeIds = new Long[] { a.otherPrivateNodeId() };
		final String[] sourceIds = new String[] { a.sourceIds().getFirst() };
		a.restrictedTokenActor().become();

		// THEN
		thenDenied("No filter", () -> biz.saveConfiguration(data(null, null)));
		thenDenied("No nodes", () -> biz.saveConfiguration(data(null, filter(null, sourceIds))));
		thenDenied("Empty nodes, which exports treat like none",
				() -> biz.saveConfiguration(data(null, filter(new Long[0], sourceIds))));
		thenDenied("No node value, which exports treat like none",
				() -> biz.saveConfiguration(data(null, filter(new Long[] { null }, sourceIds))));
		thenDenied("No sources", () -> biz.saveConfiguration(data(null, filter(nodeIds, null))));
		thenDenied("Another node as well", () -> biz.saveConfiguration(data(null,
				filter(new Long[] { a.otherPrivateNodeId(), a.privateNodeId() }, sourceIds))));
		thenDenied("Another source as well", () -> biz.saveConfiguration(data(null,
				filter(nodeIds, new String[] { a.sourceIds().getFirst(), a.sourceIds().get(1) }))));
		thenDenied("A pattern that also matches another source", () -> biz.saveConfiguration(
				data(null, filter(nodeIds, new String[] { "/%s/pwr/*".formatted(a.name()) }))));
		then(dataDao.findConfigurationsForUser(a.userId())).as("Nothing saved").isEmpty();
	}

	@Test
	public void saveData_restrictedToken_filterNotReadable_denied() {
		// GIVEN
		final var config = data(null, null);
		config.setFilterJson("{not json");
		a.restrictedTokenActor().become();

		// THEN
		thenDenied("What cannot be verified", () -> biz.saveConfiguration(config));
	}

	@Test
	public void saveData_restrictedNodeOnly_emptySources() {
		// GIVEN
		TestActor.token("node token", a.newToken(SecurityTokenType.User,
				BasicSecurityPolicy.builder().withNodeIds(Set.of(a.otherPrivateNodeId())).build()))
				.become();

		// WHEN
		final Long id = biz
				.saveConfiguration(data(null, filter(new Long[] { a.otherPrivateNodeId() }, null)));

		// THEN
		then(id).as("All sources of an allowed node saved").isNotNull();
	}

	@Test
	public void saveExport_restrictedToken_dataOutsidePolicy_denied() {
		// GIVEN
		a.userActor().become();
		final Long dataId = biz.saveConfiguration(data(null, null));

		// THEN
		thenDenied("Data configuration matches more than the token allows",
				() -> saveExportWith(a.restrictedTokenActor(), Kind.Data, dataId));
		then(exportDao.findConfigurationsForUser(a.userId())).as("Nothing saved").isEmpty();
	}

	@ParameterizedTest
	@EnumSource(value = Kind.class, mode = EnumSource.Mode.EXCLUDE, names = "Export")
	public void saveExport_restrictedToken_usesOtherConfiguration(Kind kind) {
		// GIVEN
		final Long id = saveAs(a.userActor(), kind);

		// WHEN
		final Long exportId = saveExportWith(a.restrictedTokenActor(), kind, id);

		// THEN
		// @formatter:off
		then(storedTokenId(Kind.Export, exportId))
			.as("Configurations of others can be used, as the export is limited by its own token")
			.isEqualTo(a.restrictedUserToken().tokenId())
			;
		// @formatter:on
	}

	@Test
	public void deleteExport_restrictedToken_dataOutsidePolicy() {
		// GIVEN
		a.userActor().become();
		final Long dataId = biz.saveConfiguration(data(null, null));
		final var export = export(null);
		export.setUserDataConfigurationId(dataId);
		export.setTokenId(a.restrictedUserToken().tokenId());
		final Long id = exportDao.save(export).getEntityId();

		// WHEN
		a.restrictedTokenActor().become();
		biz.deleteDatumExportConfiguration(exportDao.get(pk(id), a.userId()));

		// THEN
		then(stored(Kind.Export, id)).as("Own export deleted, whatever it exports").isNull();
	}

	@Test
	public void adhocTask_restrictedToken_notAffected() {
		// GIVEN
		final Long id = saveAs(a.userActor(), Kind.Export);
		final var filter = new DatumFilterCommand();
		filter.setStartDate(Instant.parse("2026-12-01T00:00:00Z"));
		filter.setEndDate(Instant.parse("2026-12-02T00:00:00Z"));
		final var config = export(id);
		config.setUserDataConfiguration(data(null, filter));
		config.setUserOutputConfiguration(output(saveAs(a.userActor(), Kind.Output)));
		config.setUserDestinationConfiguration(destination(saveAs(a.userActor(), Kind.Destination)));
		a.restrictedTokenActor().become();

		// WHEN
		biz.saveAdhocDatumExportTaskForConfiguration(config);

		// THEN
		BDDMockito.then(taskBiz).should().submitAdhocDatumExportConfiguration(config);
	}

}
