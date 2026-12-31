/* ==================================================================
 * BaseCloudDatumStreamService_SecurityPolicyTests.java - 31/12/2026 5:00:00 pm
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

package net.solarnetwork.central.c2c.biz.impl.test;

import static java.time.Instant.now;
import static java.time.ZoneOffset.UTC;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.domain.datum.DatumSamplesType.Instantaneous;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.c2c.biz.CloudIntegrationsExpressionService;
import net.solarnetwork.central.c2c.biz.impl.BaseCloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.BasicCloudIntegrationsExpressionService;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamMappingConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamPropertyConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudIntegrationConfigurationDao;
import net.solarnetwork.central.c2c.domain.BasicCloudDatumStreamQueryResult;
import net.solarnetwork.central.c2c.domain.BasicQueryFilter;
import net.solarnetwork.central.c2c.domain.CloudDataValue;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamMappingConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPropertyConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamQueryFilter;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamQueryResult;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamValueType;
import net.solarnetwork.central.c2c.domain.CloudIntegrationConfiguration;
import net.solarnetwork.central.common.dao.SolarNodeMetadataReadOnlyDao;
import net.solarnetwork.central.dao.SecurityTokenDao;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.v2.dao.BasicObjectDatumStreamFilterResults;
import net.solarnetwork.central.datum.v2.dao.DatumCriteria;
import net.solarnetwork.central.datum.v2.dao.DatumEntity;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.datum.v2.dao.DatumStreamMetadataDao;
import net.solarnetwork.central.datum.v2.domain.BasicObjectDatumStreamMetadata;
import net.solarnetwork.central.datum.v2.domain.DatumPK;
import net.solarnetwork.central.domain.LogEventInfo;
import net.solarnetwork.central.domain.SolarNodeMetadata;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.security.AuthenticatedToken;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.user.dao.UserSecretAccessDao;
import net.solarnetwork.central.user.domain.UserSecretEntity;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.LocalizedServiceInfo;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.domain.datum.Datum;
import net.solarnetwork.domain.datum.DatumProperties;
import net.solarnetwork.domain.datum.DatumSamples;
import net.solarnetwork.domain.datum.GeneralDatum;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;
import net.solarnetwork.domain.datum.ObjectDatumKind;

/**
 * Test cases for the security policy enforcement of the
 * {@link BaseCloudDatumStreamService} class.
 *
 * <p>
 * A datum stream is limited by the current policy of the token it was last
 * saved with, no matter who uses it. The datum DAO here has datum for every
 * source, so what an expression can read depends only on the policy.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class BaseCloudDatumStreamService_SecurityPolicyTests {

	/** The value of a property read from any other source. */
	private static final BigDecimal SAVED_VALUE = new BigDecimal("42");

	private static final Long USER_ID = randomLong();
	private static final Long NODE_ID = randomLong();
	private static final String TOKEN_ID = randomString(20);

	@Mock
	private UserEventAppenderBiz userEventAppenderBiz;

	@Mock
	private TextEncryptor encryptor;

	@Mock
	private CloudIntegrationConfigurationDao integrationDao;

	@Mock
	private CloudDatumStreamConfigurationDao datumStreamDao;

	@Mock
	private CloudDatumStreamMappingConfigurationDao datumStreamMappingDao;

	@Mock
	private CloudDatumStreamPropertyConfigurationDao datumStreamPropertyDao;

	@Mock
	private DatumStreamMetadataDao datumStreamMetadataDao;

	@Mock
	private DatumEntityDao datumDao;

	@Mock
	private SolarNodeOwnershipDao nodeOwnershipDao;

	@Mock
	private SolarNodeMetadataReadOnlyDao nodeMetadataDao;

	@Mock
	private UserSecretAccessDao userSecretDao;

	@Mock
	private SecurityTokenDao securityTokenDao;

	@Captor
	private ArgumentCaptor<LogEventInfo> eventCaptor;

	private final Clock clock = Clock.fixed(now().truncatedTo(ChronoUnit.MINUTES), UTC);
	private CloudDatumStreamMappingConfiguration mapping;
	private TestService service;

	private static class TestService extends BaseCloudDatumStreamService {

		private TestService(Clock clock, UserEventAppenderBiz userEventAppenderBiz,
				TextEncryptor encryptor, CloudIntegrationsExpressionService expressionService,
				CloudIntegrationConfigurationDao integrationDao,
				CloudDatumStreamConfigurationDao datumStreamDao,
				CloudDatumStreamMappingConfigurationDao datumStreamMappingDao,
				CloudDatumStreamPropertyConfigurationDao datumStreamPropertyDao) {
			super("test", "Test", clock, userEventAppenderBiz, encryptor, expressionService,
					integrationDao, datumStreamDao, datumStreamMappingDao, datumStreamPropertyDao,
					List.of());
		}

		@Override
		protected Iterable<String> supportedPlaceholders() {
			return List.of();
		}

		@Override
		public Iterable<LocalizedServiceInfo> dataValueFilters(Locale locale) {
			return List.of();
		}

		@Override
		public Iterable<CloudDataValue> dataValues(UserLongCompositePK integrationId,
				@Nullable Map<String, ?> filters) {
			return List.of();
		}

		@Override
		public Iterable<Datum> latestDatum(CloudDatumStreamConfiguration datumStream) {
			return datum(datumStream, new BasicQueryFilter()).getResults();
		}

		@Override
		public CloudDatumStreamQueryResult datum(CloudDatumStreamConfiguration datumStream,
				CloudDatumStreamQueryFilter filter) {
			return performAction(datumStream, (_, ds, mapping, integration, _, exprProps) -> {
				final var samples = new DatumSamples();
				samples.putInstantaneousSampleValue("own", 1);
				final GeneralDatum datum = GeneralDatum.nodeDatum(ds.getObjectId(), ds.getSourceId(),
						clock.instant(), samples);
				return new BasicCloudDatumStreamQueryResult(
						evaluateExpressions(ds, exprProps, List.of(datum), mapping.getConfigId(),
								integration.getConfigId()).stream().map(Datum.class::cast).toList());
			});
		}

	}

	@BeforeEach
	public void setup() {
		final var expressionService = new BasicCloudIntegrationsExpressionService(nodeOwnershipDao);
		expressionService.setMetadataDao(nodeMetadataDao);
		expressionService.setUserSecretAccessDao(userSecretDao);
		service = new TestService(clock, userEventAppenderBiz, encryptor, expressionService,
				integrationDao, datumStreamDao, datumStreamMappingDao, datumStreamPropertyDao);
		service.setMessageSource(new StaticMessageSource());
		service.setDatumDao(datumDao);
		service.setDatumStreamMetadataDao(datumStreamMetadataDao);
		service.setSecurityTokenDao(securityTokenDao);

		final var integration = new CloudIntegrationConfiguration(USER_ID, randomLong(), now(), "Test",
				"test");
		mapping = new CloudDatumStreamMappingConfiguration(USER_ID, randomLong(), now(), "Test",
				integration.getConfigId());
		lenient().when(integrationDao.get(integration.getId())).thenReturn(integration);
		lenient().when(datumStreamMappingDao.get(mapping.getId())).thenReturn(mapping);

		// provide a datum for any source asked for, just before now
		lenient().when(datumDao.findFiltered(any())).thenAnswer(i -> {
			final DatumCriteria c = i.getArgument(0);
			final var pk = new DatumPK(UUID.randomUUID(), clock.instant().minusSeconds(60));
			final var meta = new BasicObjectDatumStreamMetadata(pk.getStreamId(), "UTC",
					ObjectDatumKind.Node, c.getNodeId(), c.getSourceId(), new String[] { "watts" }, null,
					null);
			return new BasicObjectDatumStreamFilterResults<>(Map.of(pk.getStreamId(), meta),
					List.of(new DatumEntity(pk, null, DatumProperties
							.propertiesOf(new BigDecimal[] { SAVED_VALUE }, null, null, null))));
		});

		final var meta = new SolarNodeMetadata(NODE_ID);
		meta.setMeta(new GeneralDatumMetadata(null,
				Map.of("x", Map.of("y", 1), "z", Map.of("w", SAVED_VALUE))));
		lenient().when(nodeMetadataDao.get(NODE_ID)).thenReturn(meta);

		final var secret = new UserSecretEntity(USER_ID, "c2c/i9n", "key", now(), now(), "42");
		lenient().when(userSecretDao.getUserSecret(eq(USER_ID), any(), eq("key"))).thenReturn(secret);
		lenient().when(userSecretDao.decryptSecretValue(secret)).thenReturn("42".getBytes());
	}

	private CloudDatumStreamConfiguration datumStream(@Nullable String tokenId, String sourceId) {
		final var result = new CloudDatumStreamConfiguration(USER_ID, randomLong(), now(), "Test",
				"test", ObjectDatumKind.Node);
		result.setDatumStreamMappingId(mapping.getConfigId());
		result.setObjectId(NODE_ID);
		result.setSourceId(sourceId);
		result.setTokenId(tokenId);
		return result;
	}

	private void givenExpression(String expression) {
		final var prop = new CloudDatumStreamPropertyConfiguration(USER_ID, mapping.getConfigId(), 0,
				now(), Instantaneous, "out", CloudDatumStreamValueType.SpelExpression, expression);
		prop.setEnabled(true);
		given(datumStreamPropertyDao.findAll(USER_ID, mapping.getConfigId(), null))
				.willReturn(List.of(prop));
	}

	private static BasicSecurityPolicy.Builder policy() {
		return BasicSecurityPolicy.builder();
	}

	private void givenToken(Long userId, SecurityTokenType type, @Nullable SecurityPolicy policy) {
		given(securityTokenDao.securityTokenForId(TOKEN_ID)).willReturn(
				new AuthenticatedToken(new User(TOKEN_ID, "", List.of()), type, userId, policy));
	}

	private void givenToken(@Nullable SecurityPolicy policy) {
		givenToken(USER_ID, SecurityTokenType.User, policy);
	}

	private @Nullable BigDecimal expressionResult(CloudDatumStreamConfiguration datumStream) {
		final Datum datum = service.datum(datumStream, new BasicQueryFilter()).getResults().iterator()
				.next();
		return datum.asSampleOperations().getSampleBigDecimal(Instantaneous, "out");
	}

	/** Verify an expression gave no value, and its owner can see why. */
	private void thenDenied(@Nullable BigDecimal result) {
		// @formatter:off
		and.then(result)
			.as("No value from what the token does not allow")
			.isNull()
			;
		then(userEventAppenderBiz).should().addEvent(eq(USER_ID), eventCaptor.capture());
		and.then(eventCaptor.getValue().getData())
			.as("User event says the token of the datum stream does not allow it")
			.contains("Not allowed by security token " + TOKEN_ID)
			;
		// @formatter:on
	}

	private void thenAllowed(@Nullable BigDecimal result) {
		// @formatter:off
		and.then(result)
			.as("Value available")
			.isEqualByComparingTo(SAVED_VALUE)
			;
		then(userEventAppenderBiz).shouldHaveNoInteractions();
		// @formatter:on
	}

	@ParameterizedTest
	// @formatter:off
	@ValueSource(strings = {
			"latestProp('/B/private', 'watts')",
			"latestProp('/B/private', timestamp, 'watts')",
			"latest('/B/private').watts",
			"offsetProp('/B/private', 1, 'watts')",
			"offsetProp('/B/private', 1, timestamp, 'watts')",
			"datumAt('/B/private', timestamp).watts",
			"hasLatest('/B/private') ? 42 : 0",
			// not a specific source
			"latestProp('/**', 'watts')",
			"latestProp('/A/**', 'watts')",
			})
	// @formatter:on
	public void expression_sourcePolicy_denied(String expression) {
		// GIVEN
		givenToken(policy().withSourceIds(Set.of("/A/**")).build());
		givenExpression(expression);

		// THEN
		thenDenied(expressionResult(datumStream(TOKEN_ID, "/A/1")));
		then(datumDao).should(never()).findFiltered(any());
	}

	@ParameterizedTest
	// @formatter:off
	@ValueSource(strings = {
			"latestProp('/A/other', 'watts')",
			"latestProp('/a/other', timestamp, 'watts')",
			"own + 41",
			"nodeMetadata('/pm/z/w')",
			// a policy does not restrict user secrets
			"secret('key')",
			})
	// @formatter:on
	public void expression_sourcePolicy_allowed(String expression) {
		// GIVEN
		givenToken(policy().withSourceIds(Set.of("/A/**")).build());
		givenExpression(expression);

		// THEN
		thenAllowed(expressionResult(datumStream(TOKEN_ID, "/A/1")));
	}

	@ParameterizedTest
	// @formatter:off
	@ValueSource(strings = {
			"latestProp('/B/private', 'watts')",
			"nodeMetadata('/pm/z/w')",
			"secret('key')",
			})
	// @formatter:on
	public void expression_withoutToken_allowed(String expression) {
		// GIVEN
		givenExpression(expression);

		// THEN
		thenAllowed(expressionResult(datumStream(null, "/A/1")));
		then(securityTokenDao).shouldHaveNoInteractions();
	}

	@ParameterizedTest
	// @formatter:off
	@ValueSource(strings = {
			"latestProp('/B/private', 'watts')",
			"nodeMetadata('/pm/z/w')",
			"secret('key')",
			})
	// @formatter:on
	public void expression_unrestrictedToken_allowed(String expression) {
		// GIVEN
		givenToken(null);
		givenExpression(expression);

		// THEN
		thenAllowed(expressionResult(datumStream(TOKEN_ID, "/A/1")));
	}

	/**
	 * A mapping can be shared by datum streams, so the same expression is
	 * limited differently for each one.
	 */
	@Test
	public void expression_sharedMapping() {
		// GIVEN
		givenToken(policy().withSourceIds(Set.of("/A/**")).build());
		givenExpression("latestProp('/B/private', 'watts')");

		// WHEN
		final BigDecimal limited = expressionResult(datumStream(TOKEN_ID, "/A/1"));
		final BigDecimal unlimited = expressionResult(datumStream(null, "/A/2"));

		// THEN
		thenDenied(limited);
		// @formatter:off
		and.then(unlimited)
			.as("Value available for datum stream without a token")
			.isEqualByComparingTo(SAVED_VALUE)
			;
		// @formatter:on
	}

	@Test
	public void expression_nodeMetadataPolicy() {
		// GIVEN
		givenToken(policy().withNodeMetadataPaths(Set.of("/pm/x/**")).build());
		givenExpression("nodeMetadata('/pm/z/w')");

		// THEN
		// @formatter:off
		and.then(expressionResult(datumStream(TOKEN_ID, "/A/1")))
			.as("Node metadata that is not allowed is not available")
			.isNull()
			;
		// @formatter:on
		givenExpression("nodeMetadata('/pm/x/y') + 41");
		thenAllowed(expressionResult(datumStream(TOKEN_ID, "/A/1")));
	}

	@Test
	public void expression_nodeMetadataPolicy_nothingAllowed() {
		// GIVEN
		givenToken(policy().withNodeMetadataPaths(Set.of("/pm/none/**")).build());
		givenExpression("nodeMetadata() == null ? 42 : 0");

		// THEN
		thenAllowed(expressionResult(datumStream(TOKEN_ID, "/A/1")));
	}

	private void thenDatumStreamDenied(CloudDatumStreamConfiguration datumStream) {
		// WHEN
		final AuthorizationException thrown = catchThrowableOfType(AuthorizationException.class,
				() -> service.datum(datumStream, new BasicQueryFilter()));

		// THEN
		// @formatter:off
		and.then(thrown)
			.as("Datum stream not allowed by its token")
			.isNotNull()
			.returns(AuthorizationException.Reason.ACCESS_DENIED, AuthorizationException::getReason)
			.rootCause()
			.as("Token named, for the user event of a poll task")
			.hasMessageContaining("Not allowed by security token " + TOKEN_ID)
			;
		// @formatter:on
		then(integrationDao).shouldHaveNoInteractions();
		then(datumStreamPropertyDao).shouldHaveNoInteractions();
	}

	/** The DAO provides active tokens only. */
	@Test
	public void token_notActive() {
		given(securityTokenDao.securityTokenForId(TOKEN_ID)).willReturn(null);
		thenDatumStreamDenied(datumStream(TOKEN_ID, "/A/1"));
	}

	@Test
	public void token_daoNotAvailable() {
		service.setSecurityTokenDao(null);
		thenDatumStreamDenied(datumStream(TOKEN_ID, "/A/1"));
	}

	@Test
	public void token_otherAccount() {
		givenToken(randomLong(), SecurityTokenType.User, null);
		thenDatumStreamDenied(datumStream(TOKEN_ID, "/A/1"));
	}

	@Test
	public void token_dataToken() {
		givenToken(USER_ID, SecurityTokenType.ReadNodeData, null);
		thenDatumStreamDenied(datumStream(TOKEN_ID, "/A/1"));
	}

	@Test
	public void token_expired() {
		givenToken(policy().withNotAfter(Instant.EPOCH).build());
		thenDatumStreamDenied(datumStream(TOKEN_ID, "/A/1"));
	}

	/** The policy of a token can change after the datum stream is saved. */
	@Test
	public void token_nodeNotAllowed() {
		givenToken(policy().withNodeIds(Set.of(randomLong())).build());
		thenDatumStreamDenied(datumStream(TOKEN_ID, "/A/1"));
	}

	@Test
	public void token_sourceNotAllowed() {
		givenToken(policy().withSourceIds(Set.of("/A/**")).build());
		thenDatumStreamDenied(datumStream(TOKEN_ID, "/B/1"));
	}

	@Test
	public void token_virtualSourceNotAllowed() {
		givenToken(policy().withSourceIds(Set.of("/A/**")).build());
		final CloudDatumStreamConfiguration datumStream = datumStream(TOKEN_ID, "/A/1");
		datumStream.setServiceProps(Map.of("virtualSourceIds", List.of("/B/1")));
		thenDatumStreamDenied(datumStream);
	}

}
