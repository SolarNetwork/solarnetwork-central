/* ==================================================================
 * UserDatumInputBizSecurityPolicyTests.java - 30/12/2026 6:30:00 pm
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

package net.solarnetwork.central.user.din.aop.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.central.test.aop.SecuredProxies.securedProxy;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import net.solarnetwork.central.din.dao.jdbc.JdbcCredentialConfigurationDao;
import net.solarnetwork.central.din.dao.jdbc.JdbcEndpointAuthConfigurationDao;
import net.solarnetwork.central.din.dao.jdbc.JdbcEndpointConfigurationDao;
import net.solarnetwork.central.din.dao.jdbc.JdbcTransformConfigurationDao;
import net.solarnetwork.central.din.domain.CredentialConfiguration;
import net.solarnetwork.central.din.domain.EndpointAuthConfiguration;
import net.solarnetwork.central.din.domain.EndpointConfiguration;
import net.solarnetwork.central.din.domain.TransformConfiguration;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserUuidLongCompositePK;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.test.AbstractJUnit5JdbcDaoTestSupport;
import net.solarnetwork.central.test.tenant.SecurityContextExtension;
import net.solarnetwork.central.test.tenant.TestActor;
import net.solarnetwork.central.test.tenant.TestTenant;
import net.solarnetwork.central.test.tenant.TestTenants;
import net.solarnetwork.central.test.tenant.TestToken;
import net.solarnetwork.central.user.din.aop.UserDatumInputSecurityAspect;
import net.solarnetwork.central.user.din.biz.UserDatumInputBiz;
import net.solarnetwork.central.user.din.biz.impl.DaoUserDatumInputBiz;
import net.solarnetwork.central.user.din.domain.CredentialConfigurationInput;
import net.solarnetwork.central.user.din.domain.EndpointAuthConfigurationInput;
import net.solarnetwork.central.user.din.domain.EndpointConfigurationInput;
import net.solarnetwork.central.user.din.domain.TransformConfigurationInput;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.SecurityPolicy;

/**
 * Test cases for the security token policy restrictions of the
 * {@link UserDatumInputSecurityAspect} class, with stored configurations.
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(SecurityContextExtension.class)
public class UserDatumInputBizSecurityPolicyTests extends AbstractJUnit5JdbcDaoTestSupport {

	/** The kinds of configurations that are saved with a token. */
	private enum Kind {
		Credential,
		Transform,
		Endpoint;
	}

	private TestTenant a;
	private JdbcCredentialConfigurationDao credentialDao;
	private JdbcTransformConfigurationDao transformDao;
	private JdbcEndpointConfigurationDao endpointDao;
	private JdbcEndpointAuthConfigurationDao authDao;
	private UserDatumInputBiz biz;

	@BeforeEach
	public void setup() {
		final TestTenants tenants = new TestTenants();
		a = tenants.a();
		tenants.insert(jdbcTemplate);

		credentialDao = new JdbcCredentialConfigurationDao(jdbcTemplate);
		transformDao = new JdbcTransformConfigurationDao(jdbcTemplate);
		endpointDao = new JdbcEndpointConfigurationDao(jdbcTemplate);
		authDao = new JdbcEndpointAuthConfigurationDao(jdbcTemplate);

		biz = securedProxy(
				(UserDatumInputBiz) new DaoUserDatumInputBiz(credentialDao, transformDao, endpointDao,
						authDao, List.of()),
				new UserDatumInputSecurityAspect(tenants.ownershipDao(), credentialDao, transformDao,
						endpointDao, authDao)).proxy();
	}

	private UserLongCompositePK pk(@Nullable Long id) {
		return (id != null ? new UserLongCompositePK(a.userId(), id)
				: UserLongCompositePK.unassignedEntityIdKey(a.userId()));
	}

	private UserUuidPK pk(@Nullable UUID id) {
		return (id != null ? new UserUuidPK(a.userId(), id) : UserUuidPK.unassignedUuidKey(a.userId()));
	}

	private Long allowedNodeId() {
		return a.otherPrivateNodeId();
	}

	private String allowedSourceId() {
		return a.sourceIds().getFirst();
	}

	private Long saveCredential(@Nullable Long id) {
		final var input = new CredentialConfigurationInput();
		input.setUsername(randomString());
		input.setPassword(randomString());
		input.setEnabled(true);
		return biz.saveConfiguration(pk(id), input).getCredentialId();
	}

	private Long saveTransform(@Nullable Long id) {
		final var input = new TransformConfigurationInput();
		input.setName(randomString());
		input.setServiceIdentifier("test");
		return biz.saveConfiguration(pk(id), input).getTransformId();
	}

	private UUID saveEndpoint(@Nullable UUID id, Long transformId, @Nullable Long nodeId,
			@Nullable String sourceId) {
		final var input = new EndpointConfigurationInput();
		input.setName(randomString());
		input.setTransformId(transformId);
		input.setNodeId(nodeId);
		input.setSourceId(sourceId);
		input.setEnabled(true);
		return biz.saveConfiguration(pk(id), input).getEndpointId();
	}

	private void saveAuth(UUID endpointId, Long credentialId) {
		final var input = new EndpointAuthConfigurationInput();
		input.setEnabled(true);
		biz.saveConfiguration(new UserUuidLongCompositePK(a.userId(), endpointId, credentialId), input);
	}

	/** Save a configuration that the restricted token allows. */
	private Object save(Kind kind, @Nullable Object id) {
		return switch (kind) {
			case Credential -> saveCredential((Long) id);
			case Transform -> saveTransform((Long) id);
			case Endpoint -> saveEndpoint((UUID) id, saveTransform(null), allowedNodeId(),
					allowedSourceId());
		};
	}

	private Object saveAs(TestActor actor, Kind kind) {
		actor.become();
		return save(kind, null);
	}

	private void delete(Kind kind, Object id) {
		switch (kind) {
			case Credential -> biz.deleteConfiguration(pk((Long) id), CredentialConfiguration.class);
			case Transform -> biz.deleteConfiguration(pk((Long) id), TransformConfiguration.class);
			case Endpoint -> biz.deleteConfiguration(pk((UUID) id), EndpointConfiguration.class);
		}
	}

	private void enable(Kind kind, Object id) {
		switch (kind) {
			case Credential -> biz.enableConfiguration(pk((Long) id), false,
					CredentialConfiguration.class);
			case Endpoint -> biz.enableConfiguration(pk((UUID) id), false, EndpointConfiguration.class);
			default -> throw new UnsupportedOperationException();
		}
	}

	private @Nullable Object stored(Kind kind, Object id) {
		return switch (kind) {
			case Credential -> credentialDao.get(pk((Long) id));
			case Transform -> transformDao.get(pk((Long) id));
			case Endpoint -> endpointDao.get(pk((UUID) id));
		};
	}

	private @Nullable String storedTokenId(Kind kind, Object id) {
		return switch (stored(kind, id)) {
			case CredentialConfiguration c -> c.getTokenId();
			case TransformConfiguration c -> c.getTokenId();
			case EndpointConfiguration c -> c.getTokenId();
			case null, default -> throw new IllegalStateException("Not stored");
		};
	}

	private TestActor tokenActor(SecurityPolicy policy) {
		final TestToken token = a.newToken(SecurityTokenType.User, policy);
		token.insert(jdbcTemplate);
		return TestActor.token("other token", token);
	}

	private TestActor newRestrictedTokenActor() {
		return tokenActor(BasicSecurityPolicy.builder().withNodeIds(Set.of(allowedNodeId()))
				.withSourceIds(Set.of(allowedSourceId())).build());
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
		final Object byToken = saveAs(a.tokenActor(), kind);
		final Object byRestricted = saveAs(a.restrictedTokenActor(), kind);
		final Object byUser = saveAs(a.userActor(), kind);

		// THEN
		// @formatter:off
		then(storedTokenId(kind, byToken))
			.as("Token stored")
			.isEqualTo(a.userToken().tokenId())
			;
		then(storedTokenId(kind, byRestricted))
			.as("Restricted token stored")
			.isEqualTo(a.restrictedUserToken().tokenId())
			;
		then(storedTokenId(kind, byUser))
			.as("No token stored for a user")
			.isNull()
			;
		// @formatter:on
	}

	@ParameterizedTest
	@EnumSource(Kind.class)
	public void update_byUser_removesToken(Kind kind) {
		// GIVEN
		final Object id = saveAs(a.restrictedTokenActor(), kind);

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
		final Object byUser = saveAs(a.userActor(), kind);
		final Object byRestricted = saveAs(a.restrictedTokenActor(), kind);

		// WHEN
		a.tokenActor().become();
		save(kind, byUser);
		save(kind, byRestricted);

		// THEN
		// @formatter:off
		then(storedTokenId(kind, byUser))
			.as("Unrestricted token can change what a user saved")
			.isEqualTo(a.userToken().tokenId())
			;
		then(storedTokenId(kind, byRestricted))
			.as("Unrestricted token can change what another token saved")
			.isEqualTo(a.userToken().tokenId())
			;
		// @formatter:on
		delete(kind, byUser);
		then(stored(kind, byUser)).as("Unrestricted token can delete").isNull();
	}

	@ParameterizedTest
	@EnumSource(Kind.class)
	public void change_ownByRestrictedToken(Kind kind) {
		// GIVEN
		final Object id = saveAs(a.restrictedTokenActor(), kind);

		// WHEN
		save(kind, id);
		if ( kind != Kind.Transform ) {
			enable(kind, id);
		}
		delete(kind, id);

		// THEN
		then(stored(kind, id)).as("Token can change and delete what it saved itself").isNull();
	}

	@ParameterizedTest
	@EnumSource(Kind.class)
	public void change_otherByRestrictedToken(Kind kind) {
		for ( TestActor owner : List.of(a.userActor(), a.tokenActor(), newRestrictedTokenActor()) ) {
			// GIVEN
			final Object id = saveAs(owner, kind);
			final Object before = stored(kind, id);

			// WHEN
			a.restrictedTokenActor().become();
			thenDenied("Can not save what was saved by " + owner, () -> save(kind, id));
			thenDenied("Can not delete what was saved by " + owner, () -> delete(kind, id));
			if ( kind != Kind.Transform ) {
				thenDenied("Can not disable what was saved by " + owner, () -> enable(kind, id));
			}

			// THEN
			then(stored(kind, id)).as("Not changed").isEqualTo(before).isNotNull();
		}
	}

	@ParameterizedTest
	@EnumSource(Kind.class)
	public void changeAll_byRestrictedToken(Kind kind) {
		// GIVEN
		final Object id = saveAs(a.userActor(), kind);
		final Object unassigned = switch (kind) {
			case Endpoint -> pk((UUID) null).getUuid();
			default -> pk((Long) null).getEntityId();
		};

		// WHEN
		a.restrictedTokenActor().become();
		thenDenied("Can not delete everything", () -> delete(kind, unassigned));
		if ( kind != Kind.Transform ) {
			thenDenied("Can not disable everything", () -> enable(kind, unassigned));
		}

		// THEN
		then(stored(kind, id)).as("Not deleted").isNotNull();
	}

	@Test
	public void saveEndpoint_outsidePolicy() {
		// GIVEN
		a.restrictedTokenActor().become();
		final Long transformId = saveTransform(null);
		final UUID id = saveEndpoint(null, transformId, allowedNodeId(), allowedSourceId());

		// THEN
		for ( UUID endpointId : new UUID[] { null, id } ) {
			thenDenied("Node outside policy denied",
					() -> saveEndpoint(endpointId, transformId, a.privateNodeId(), allowedSourceId()));
			thenDenied("Source outside policy denied", () -> saveEndpoint(endpointId, transformId,
					allowedNodeId(), a.sourceIds().getLast()));
			thenDenied("Source outside policy denied, without a node",
					() -> saveEndpoint(endpointId, transformId, null, a.sourceIds().getLast()));
			thenDenied("Node outside policy denied, without a source",
					() -> saveEndpoint(endpointId, transformId, a.privateNodeId(), null));
		}

		// @formatter:off
		then(endpointDao.findAll(a.userId(), null))
			.as("Nothing else saved")
			.hasSize(1)
			.first()
			.returns(allowedNodeId(), from(EndpointConfiguration::getNodeId))
			.returns(allowedSourceId(), from(EndpointConfiguration::getSourceId))
			;
		// @formatter:on
	}

	@Test
	public void saveEndpoint_withoutNodeOrSource() {
		// GIVEN
		a.restrictedTokenActor().become();

		// WHEN
		final UUID id = saveEndpoint(null, saveTransform(null), null, null);

		// THEN
		// @formatter:off
		then(storedTokenId(Kind.Endpoint, id))
			.as("Saved with the token, for the node and source of posted datum to be checked with")
			.isEqualTo(a.restrictedUserToken().tokenId())
			;
		// @formatter:on
	}

	@Test
	public void saveEndpoint_sourcePattern() {
		// GIVEN
		tokenActor(BasicSecurityPolicy.builder().withSourceIds(Set.of("/a/**")).build()).become();
		final Long transformId = saveTransform(null);

		// THEN
		then(saveEndpoint(null, transformId, a.privateNodeId(), "/a/b")).as("Source allowed")
				.isNotNull();
		thenDenied("Source ID pattern never allowed",
				() -> saveEndpoint(null, transformId, null, "/a/*"));
	}

	@Test
	public void auth_otherEndpoint() {
		// GIVEN
		a.userActor().become();
		final UUID endpointId = saveEndpoint(null, saveTransform(null), null, null);
		final Long userCredentialId = saveCredential(null);
		saveAuth(endpointId, userCredentialId);

		// WHEN
		a.restrictedTokenActor().become();
		final Long credentialId = saveCredential(null);
		final var userAuthId = new UserUuidLongCompositePK(a.userId(), endpointId, userCredentialId);

		// THEN
		thenDenied("Can not add a credential to an endpoint saved otherwise",
				() -> saveAuth(endpointId, credentialId));
		thenDenied("Can not change an authorization of an endpoint saved otherwise",
				() -> saveAuth(endpointId, userCredentialId));
		thenDenied("Can not disable an authorization of an endpoint saved otherwise",
				() -> biz.enableConfiguration(userAuthId, false, EndpointAuthConfiguration.class));
		thenDenied("Can not delete an authorization of an endpoint saved otherwise",
				() -> biz.deleteConfiguration(userAuthId, EndpointAuthConfiguration.class));
		thenDenied("Can not disable all authorizations",
				() -> biz.enableConfiguration(
						UserUuidLongCompositePK.unassignedEntityIdKey(a.userId(), endpointId), false,
						EndpointAuthConfiguration.class));

		// @formatter:off
		then(authDao.findAll(a.userId(), endpointId, null))
			.as("Authorizations not changed")
			.hasSize(1)
			.first()
			.returns(userCredentialId, from(EndpointAuthConfiguration::getCredentialId))
			.returns(true, from(EndpointAuthConfiguration::isEnabled))
			;
		// @formatter:on
	}

	@Test
	public void auth_ownEndpoint() {
		// GIVEN
		a.restrictedTokenActor().become();
		final UUID endpointId = saveEndpoint(null, saveTransform(null), allowedNodeId(), null);
		final Long credentialId = saveCredential(null);
		final var id = new UserUuidLongCompositePK(a.userId(), endpointId, credentialId);

		// WHEN
		saveAuth(endpointId, credentialId);
		biz.enableConfiguration(id, false, EndpointAuthConfiguration.class);
		biz.deleteConfiguration(id, EndpointAuthConfiguration.class);

		// THEN
		then(authDao.get(id)).as("Token can change authorizations of its own endpoint").isNull();
	}

	@Test
	public void credential_usedByOtherEndpoint() {
		// GIVEN
		final Long credentialId = (Long) saveAs(a.restrictedTokenActor(), Kind.Credential);
		a.userActor().become();
		saveAuth(saveEndpoint(null, saveTransform(null), null, null), credentialId);

		// WHEN
		a.restrictedTokenActor().become();

		// THEN
		thenDenied("Can not change its own credential while an endpoint saved otherwise uses it",
				() -> saveCredential(credentialId));
		thenDenied("Can not delete its own credential while an endpoint saved otherwise uses it",
				() -> delete(Kind.Credential, credentialId));
	}

	@Test
	public void transform_usedByOtherEndpoint() {
		// GIVEN
		final Long transformId = (Long) saveAs(a.restrictedTokenActor(), Kind.Transform);
		a.userActor().become();
		saveEndpoint(null, transformId, a.privateNodeId(), null);

		// WHEN
		a.restrictedTokenActor().become();

		// THEN
		thenDenied("Can not change its own transform while an endpoint saved otherwise uses it",
				() -> saveTransform(transformId));
		thenDenied("Can not delete its own transform while an endpoint saved otherwise uses it",
				() -> delete(Kind.Transform, transformId));
	}

	@Test
	public void change_unknown() {
		// WHEN
		a.restrictedTokenActor().become();

		// THEN
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as("Unknown endpoint can not be saved")
			.isThrownBy(() -> save(Kind.Endpoint, UUID.randomUUID()))
			.returns(Reason.UNKNOWN_OBJECT, from(AuthorizationException::getReason))
			;
		// @formatter:on
		biz.deleteConfiguration(pk(UUID.randomUUID()), EndpointConfiguration.class);
		biz.deleteConfiguration(pk(-1L), CredentialConfiguration.class);
	}

}
