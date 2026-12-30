/* ==================================================================
 * DaoUserInstructionInputBizTests.java - 24/09/2026 11:04:37 am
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

package net.solarnetwork.central.user.inin.biz.impl.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.time.Instant.now;
import static java.util.UUID.randomUUID;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.tuple;
import static org.assertj.core.api.InstanceOfAssertFactories.list;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.never;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willAnswer;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.util.MimeType;
import org.springframework.validation.FieldError;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserUuidLongCompositePK;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.central.inin.biz.RequestTransformService;
import net.solarnetwork.central.inin.biz.ResponseTransformService;
import net.solarnetwork.central.inin.biz.TransformConstants;
import net.solarnetwork.central.inin.dao.BasicFilter;
import net.solarnetwork.central.inin.dao.CredentialConfigurationDao;
import net.solarnetwork.central.inin.dao.EndpointAuthConfigurationDao;
import net.solarnetwork.central.inin.dao.EndpointConfigurationDao;
import net.solarnetwork.central.inin.dao.TransformConfigurationDao;
import net.solarnetwork.central.inin.domain.CredentialConfiguration;
import net.solarnetwork.central.inin.domain.EndpointAuthConfiguration;
import net.solarnetwork.central.inin.domain.EndpointConfiguration;
import net.solarnetwork.central.inin.domain.TransformConfiguration.RequestTransformConfiguration;
import net.solarnetwork.central.inin.domain.TransformConfiguration.ResponseTransformConfiguration;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.user.inin.biz.impl.DaoUserInstructionInputBiz;
import net.solarnetwork.central.user.inin.domain.CredentialConfigurationInput;
import net.solarnetwork.central.user.inin.domain.EndpointConfigurationInput;
import net.solarnetwork.central.user.inin.domain.TransformOutput;
import net.solarnetwork.service.PasswordEncoder;

/**
 * Test cases for the {@link DaoUserInstructionInputBiz} class.
 *
 * @author matt
 * @version 1.1
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoUserInstructionInputBizTests {

	@Mock
	private CredentialConfigurationDao credentialDao;

	@Mock
	private TransformConfigurationDao<RequestTransformConfiguration> requestTransformDao;

	@Mock
	private TransformConfigurationDao<ResponseTransformConfiguration> responseTransformDao;

	@Mock
	private EndpointConfigurationDao endpointDao;

	@Mock
	private EndpointAuthConfigurationDao endpointAuthDao;

	@Mock
	private RequestTransformService requestTransformService;

	@Mock
	private ResponseTransformService responseTransformService;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Captor
	private ArgumentCaptor<BasicFilter> filterCaptor;

	@Captor
	private ArgumentCaptor<CredentialConfiguration> credentialCaptor;

	@Captor
	private ArgumentCaptor<EndpointConfiguration> endpointCaptor;

	private DaoUserInstructionInputBiz biz;

	@BeforeEach
	public void setup() {
		biz = new DaoUserInstructionInputBiz(credentialDao, requestTransformDao, responseTransformDao,
				endpointDao, endpointAuthDao, Set.of(requestTransformService),
				Set.of(responseTransformService));
		biz.setPasswordEncoder(passwordEncoder);
	}

	private static void thenUnknownObject(ThrowingCallable action) {
		// @formatter:off
		and.thenThrownBy(action)
			.as("Object that does not exist is refused")
			.asInstanceOf(type(AuthorizationException.class))
			.returns(Reason.UNKNOWN_OBJECT, from(AuthorizationException::getReason))
			;
		// @formatter:on
	}

	private static EndpointConfigurationInput endpointInput() {
		final EndpointConfigurationInput input = new EndpointConfigurationInput();
		input.setName(randomString());
		input.setRequestTransformId(randomLong());
		input.setResponseTransformId(randomLong());
		return input;
	}

	@Test
	public void endpointConfigurationSave_create() {
		// GIVEN
		final Long userId = randomLong();
		final UserUuidPK pk = new UserUuidPK(userId, randomUUID());
		final EndpointConfiguration conf = new EndpointConfiguration(pk, now(), randomString());

		given(endpointDao.save(any(EndpointConfiguration.class))).willReturn(pk);
		given(endpointDao.get(pk)).willReturn(conf);

		// WHEN
		EndpointConfiguration result = biz.saveConfiguration(UserUuidPK.unassignedUuidKey(userId),
				endpointInput());

		// THEN
		// @formatter:off
		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(conf)
			;
		// @formatter:on
	}

	@Test
	public void endpointConfigurationSave_update() {
		// GIVEN
		final UserUuidPK pk = new UserUuidPK(randomLong(), randomUUID());
		final EndpointConfiguration conf = new EndpointConfiguration(pk, now(), randomString());

		given(endpointDao.get(pk)).willReturn(conf);
		given(endpointDao.save(any(EndpointConfiguration.class))).willReturn(pk);

		final EndpointConfigurationInput input = endpointInput();

		// WHEN
		EndpointConfiguration result = biz.saveConfiguration(pk, input);

		// THEN
		// @formatter:off
		then(endpointDao).should().save(endpointCaptor.capture());

		and.then(endpointCaptor.getValue())
			.as("Given ID saved")
			.returns(pk, from(EndpointConfiguration::getId))
			.as("Name from input")
			.returns(input.getName(), from(EndpointConfiguration::getName))
			;

		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(conf)
			;
		// @formatter:on
	}

	@Test
	public void endpointConfigurationSave_update_unknown() {
		// GIVEN
		final UserUuidPK pk = new UserUuidPK(randomLong(), randomUUID());

		given(endpointDao.get(pk)).willReturn(null);

		// WHEN
		thenUnknownObject(() -> biz.saveConfiguration(pk, endpointInput()));

		// THEN
		then(endpointDao).should(never()).save(any());
	}

	@Test
	public void credentialConfigurationEnable() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());

		given(credentialDao.get(pk)).willReturn(new CredentialConfiguration(pk, now(), randomString()));

		// WHEN
		biz.enableConfiguration(pk, true, CredentialConfiguration.class);

		// THEN
		// @formatter:off
		then(credentialDao).should().updateEnabledStatus(eq(pk.getUserId()), filterCaptor.capture(),
				eq(true));

		and.then(filterCaptor.getValue())
			.as("Given credential enabled")
			.returns(pk.getEntityId(), from(BasicFilter::getCredentialId))
			;
		// @formatter:on
	}

	@Test
	public void credentialConfigurationEnable_all() {
		// GIVEN
		final Long userId = randomLong();

		// WHEN
		biz.enableConfiguration(UserLongCompositePK.unassignedEntityIdKey(userId), true,
				CredentialConfiguration.class);

		// THEN
		// @formatter:off
		then(credentialDao).should().updateEnabledStatus(eq(userId), filterCaptor.capture(), eq(true));

		and.then(filterCaptor.getValue())
			.as("No credential given, so all are enabled")
			.returns(false, from(BasicFilter::hasCredentialCriteria))
			;
		// @formatter:on
	}

	@Test
	public void credentialConfigurationEnable_unknown() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());

		given(credentialDao.get(pk)).willReturn(null);

		// WHEN
		thenUnknownObject(() -> biz.enableConfiguration(pk, true, CredentialConfiguration.class));

		// THEN
		then(credentialDao).should(never()).updateEnabledStatus(any(), any(), anyBoolean());
	}

	@Test
	public void endpointConfigurationEnable_unknown() {
		// GIVEN
		final UserUuidPK pk = new UserUuidPK(randomLong(), randomUUID());

		given(endpointDao.get(pk)).willReturn(null);

		// WHEN
		thenUnknownObject(() -> biz.enableConfiguration(pk, true, EndpointConfiguration.class));

		// THEN
		then(endpointDao).should(never()).updateEnabledStatus(any(), any(), anyBoolean());
	}

	@Test
	public void endpointAuthConfigurationEnable_unknown() {
		// GIVEN
		final UserUuidLongCompositePK pk = new UserUuidLongCompositePK(randomLong(), randomUUID(),
				randomLong());

		given(endpointAuthDao.get(pk)).willReturn(null);

		// WHEN
		thenUnknownObject(() -> biz.enableConfiguration(pk, true, EndpointAuthConfiguration.class));

		// THEN
		then(endpointAuthDao).should(never()).updateEnabledStatus(any(), any(), anyBoolean());
	}

	@SuppressWarnings("unchecked")
	@Test
	public void previewTransform_cacheKeysIncludeModificationDate() throws Exception {
		// GIVEN
		final Long userId = randomLong();
		final UUID endpointId = randomUUID();
		final UserUuidPK endpointPk = new UserUuidPK(userId, endpointId);
		final Long reqTransformId = randomLong();
		final Long resTransformId = randomLong();
		final UserLongCompositePK reqXformPk = new UserLongCompositePK(userId, reqTransformId);
		final UserLongCompositePK resXformPk = new UserLongCompositePK(userId, resTransformId);
		final String reqServiceId = randomString();
		final String resServiceId = randomString();

		final EndpointConfiguration endpoint = new EndpointConfiguration(endpointPk, now(),
				randomString());
		endpoint.setRequestTransformId(reqTransformId);
		endpoint.setResponseTransformId(resTransformId);

		final var reqXform = new RequestTransformConfiguration(reqXformPk, now(), randomString(),
				reqServiceId);
		reqXform.setModified(now().truncatedTo(ChronoUnit.SECONDS));

		final var resXform = new ResponseTransformConfiguration(resXformPk, now(), randomString(),
				resServiceId);
		resXform.setModified(now().truncatedTo(ChronoUnit.SECONDS));

		given(endpointDao.get(endpointPk)).willReturn(endpoint);
		given(requestTransformDao.get(reqXformPk)).willReturn(reqXform);
		given(responseTransformDao.get(resXformPk)).willReturn(resXform);

		// the biz reuses and mutates one parameter map for both transforms, so snapshot
		// what each service actually receives at the time it is called
		final Map<String, Object> reqParams = new HashMap<>(8);
		final Map<String, Object> resParams = new HashMap<>(8);

		given(requestTransformService.getId()).willReturn(reqServiceId);
		given(requestTransformService.supportsInput(any(), any())).willReturn(true);
		given(requestTransformService.transformInput(any(), any(), any(), any())).willAnswer(inv -> {
			reqParams.putAll(inv.getArgument(3, Map.class));
			return List.of();
		});

		given(responseTransformService.getId()).willReturn(resServiceId);
		given(responseTransformService.supportsOutputType(any())).willReturn(true);
		willAnswer(inv -> {
			resParams.putAll(inv.getArgument(3, Map.class));
			return null;
		}).given(responseTransformService).transformOutput(any(), any(), any(), any(), any());

		final MimeType contentType = MimeType.valueOf("application/json");
		final MimeType outputType = MimeType.valueOf("application/json");
		final InputStream in = new ByteArrayInputStream("{}".getBytes(UTF_8));

		// WHEN
		TransformOutput result = biz.previewTransform(endpointPk, contentType, in, outputType, null,
				null);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Result provided")
			.isNotNull()
			;

		and.then(reqParams)
			.as("Request cache key is the entity ident, which includes the modification date, so "
					+ "that editing the XSLT does not serve a stale cached stylesheet")
			.containsEntry(TransformConstants.PARAM_CONFIGURATION_CACHE_KEY, reqXform.ident())
			.as("Request entity ident differs from the primary key ident")
			.doesNotContainEntry(TransformConstants.PARAM_CONFIGURATION_CACHE_KEY, reqXformPk.ident())
			;

		and.then(resParams)
			.as("Response transform receives the assembled parameters, including its own cache key")
			.containsEntry(TransformConstants.PARAM_CONFIGURATION_CACHE_KEY, resXform.ident())
			.as("Response entity ident differs from the primary key ident")
			.doesNotContainEntry(TransformConstants.PARAM_CONFIGURATION_CACHE_KEY, resXformPk.ident())
			.as("Response transform ID provided")
			.containsEntry(TransformConstants.PARAM_TRANSFORM_ID, resTransformId)
			;
		// @formatter:on
	}

	private static CredentialConfigurationInput credentialInput(@Nullable String password) {
		final CredentialConfigurationInput input = new CredentialConfigurationInput();
		input.setUsername(randomString());
		input.setPassword(password);
		return input;
	}

	private void thenPasswordRequired(UserLongCompositePK id, CredentialConfigurationInput input) {
		// @formatter:off
		and.thenThrownBy(() -> biz.saveConfiguration(id, input))
			.as("Credential without a password refused")
			.asInstanceOf(type(ValidationException.class))
			.extracting(e -> e.getErrors().getFieldErrors(), list(FieldError.class))
			.as("Password is required")
			.extracting(FieldError::getObjectName, FieldError::getField, FieldError::getCode)
			.containsExactly(tuple("credentialConfigurationInput", "password", "NotNull"))
			;
		// @formatter:on
		then(credentialDao).should(never()).save(any());
	}

	private CredentialConfiguration thenCredentialSaved() {
		then(credentialDao).should().save(credentialCaptor.capture());
		return credentialCaptor.getValue();
	}

	@ParameterizedTest
	@NullAndEmptySource
	public void credentialConfigurationSave_create_noPassword(@Nullable String password) {
		thenPasswordRequired(UserLongCompositePK.unassignedEntityIdKey(randomLong()),
				credentialInput(password));
	}

	@ParameterizedTest
	@NullAndEmptySource
	public void credentialConfigurationSave_update_noPassword(@Nullable String password) {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		final CredentialConfiguration conf = new CredentialConfiguration(pk, now(), randomString());
		conf.setPassword(randomString());
		given(credentialDao.get(pk)).willReturn(conf);
		given(credentialDao.save(any(CredentialConfiguration.class))).willReturn(pk);

		final CredentialConfigurationInput input = credentialInput(password);

		// WHEN
		biz.saveConfiguration(pk, input);

		// THEN
		// @formatter:off
		and.then(thenCredentialSaved())
			.as("Username from input")
			.returns(input.getUsername(), from(CredentialConfiguration::getUsername))
			.as("No password given to DAO, so that the saved one is kept")
			.returns(null, from(CredentialConfiguration::getPassword))
			;
		then(passwordEncoder).shouldHaveNoInteractions();
		// @formatter:on
	}

	@Test
	public void credentialConfigurationSave_update_noPassword_noneSaved() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		given(credentialDao.get(pk)).willReturn(new CredentialConfiguration(pk, now(), randomString()));

		// THEN
		thenPasswordRequired(pk, credentialInput(null));
	}

	@Test
	public void credentialConfigurationSave_update_noPassword_unknown() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		given(credentialDao.get(pk)).willReturn(null);

		// WHEN
		thenUnknownObject(() -> biz.saveConfiguration(pk, credentialInput(null)));

		// THEN
		then(credentialDao).should(never()).save(any());
	}

	@Test
	public void credentialConfigurationSave_update_password() {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		given(credentialDao.save(any(CredentialConfiguration.class))).willReturn(pk);
		given(credentialDao.get(pk)).willReturn(new CredentialConfiguration(pk, now(), randomString()));

		final CredentialConfigurationInput input = credentialInput(randomString());
		final String encodedPassword = randomString();
		given(passwordEncoder.encode(input.getPassword())).willReturn(encodedPassword);

		// WHEN
		biz.saveConfiguration(pk, input);

		// THEN
		// @formatter:off
		and.then(thenCredentialSaved())
			.as("New password encoded")
			.returns(encodedPassword, from(CredentialConfiguration::getPassword))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "", "not used" })
	public void credentialConfigurationSave_oauth(@Nullable String password) {
		// GIVEN
		final UserLongCompositePK pk = new UserLongCompositePK(randomLong(), randomLong());
		given(credentialDao.save(any(CredentialConfiguration.class))).willReturn(pk);
		given(credentialDao.get(pk)).willReturn(new CredentialConfiguration(pk, now(), randomString()));

		final CredentialConfigurationInput input = credentialInput(password);
		input.setOauth(true);

		// WHEN
		biz.saveConfiguration(UserLongCompositePK.unassignedEntityIdKey(pk.getUserId()), input);

		// THEN
		// @formatter:off
		and.then(thenCredentialSaved())
			.as("OAuth from input")
			.returns(true, from(CredentialConfiguration::isOauth))
			.as("No password, as OAuth does not use it")
			.returns(null, from(CredentialConfiguration::getPassword))
			;
		then(passwordEncoder).shouldHaveNoInteractions();
		// @formatter:on
	}

}
