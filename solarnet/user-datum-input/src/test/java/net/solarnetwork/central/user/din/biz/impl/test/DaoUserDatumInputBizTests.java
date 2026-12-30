/* ==================================================================
 * DaoUserDatumInputBizTests.java - 26/02/2024 7:34:00 am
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

package net.solarnetwork.central.user.din.biz.impl.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.time.Instant.now;
import static java.util.UUID.randomUUID;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.domain.datum.GeneralDatum.nodeDatum;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.tuple;
import static org.assertj.core.api.InstanceOfAssertFactories.list;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.never;
import static org.mockito.BDDMockito.then;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.util.MimeType;
import org.springframework.validation.FieldError;
import net.solarnetwork.central.ValidationException;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import net.solarnetwork.central.din.biz.DatumInputEndpointBiz;
import net.solarnetwork.central.din.biz.TransformService;
import net.solarnetwork.central.din.dao.BasicFilter;
import net.solarnetwork.central.din.dao.CredentialConfigurationDao;
import net.solarnetwork.central.din.dao.EndpointAuthConfigurationDao;
import net.solarnetwork.central.din.dao.EndpointConfigurationDao;
import net.solarnetwork.central.din.dao.TransformConfigurationDao;
import net.solarnetwork.central.din.domain.CredentialConfiguration;
import net.solarnetwork.central.din.domain.EndpointAuthConfiguration;
import net.solarnetwork.central.din.domain.EndpointConfiguration;
import net.solarnetwork.central.din.domain.TransformConfiguration;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserUuidLongCompositePK;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.user.din.biz.impl.DaoUserDatumInputBiz;
import net.solarnetwork.central.user.din.domain.CredentialConfigurationInput;
import net.solarnetwork.central.user.din.domain.EndpointAuthConfigurationInput;
import net.solarnetwork.central.user.din.domain.EndpointConfigurationInput;
import net.solarnetwork.central.user.din.domain.TransformConfigurationInput;
import net.solarnetwork.central.user.din.domain.TransformOutput;
import net.solarnetwork.dao.BasicFilterResults;
import net.solarnetwork.dao.Entity;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.BasicLocalizedServiceInfo;
import net.solarnetwork.domain.LocalizedServiceInfo;
import net.solarnetwork.domain.datum.Datum;
import net.solarnetwork.domain.datum.DatumSamples;
import net.solarnetwork.service.PasswordEncoder;

/**
 * Test cases for the {@link DaoUserDatumInputBiz} class.
 *
 * @author matt
 * @version 1.2
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoUserDatumInputBizTests {

	@Mock
	private CredentialConfigurationDao credentialDao;

	@Mock
	private TransformConfigurationDao transformDao;

	@Mock
	private EndpointConfigurationDao endpointDao;

	@Mock
	private EndpointAuthConfigurationDao endpointAuthDao;

	@Mock
	private TransformService transformService;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Captor
	private ArgumentCaptor<Locale> localeCaptor;

	@Captor
	private ArgumentCaptor<CredentialConfiguration> credentialCaptor;

	@Captor
	private ArgumentCaptor<TransformConfiguration> transformCaptor;

	@Captor
	private ArgumentCaptor<EndpointConfiguration> endpointCaptor;

	@Captor
	private ArgumentCaptor<EndpointAuthConfiguration> endpointAuthCaptor;

	@Captor
	private ArgumentCaptor<BasicFilter> filterCaptor;

	@SuppressWarnings("rawtypes")
	@Captor
	private ArgumentCaptor<Map> transformParametersCaptor;

	private DaoUserDatumInputBiz biz;

	@BeforeEach
	public void setup() {
		biz = new DaoUserDatumInputBiz(credentialDao, transformDao, endpointDao, endpointAuthDao,
				Set.of(transformService));

		ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
		biz.setValidator(factory.getValidator());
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

	@Test
	public void availableTransformServices() {
		// GIVEN
		BasicLocalizedServiceInfo info = new BasicLocalizedServiceInfo(randomString(), Locale.ENGLISH,
				null, null, null);
		given(transformService.getLocalizedServiceInfo(any(Locale.class))).willReturn(info);

		// WHEN
		Locale locale = Locale.getDefault();
		Iterable<LocalizedServiceInfo> result = biz.availableTransformServices(locale);

		// THEN
		then(transformService).should().getLocalizedServiceInfo(localeCaptor.capture());

		and.then(localeCaptor.getValue()).as("Provided locale used").isSameAs(locale);

		and.then(result).as("Service info returned").containsExactly(info);
	}

	@Test
	public void credentialConfigurationsForUser() {
		// GIVEN
		Long userId = randomLong();
		CredentialConfiguration conf = new CredentialConfiguration(userId, randomLong(), now(),
				randomString());
		final BasicFilterResults<CredentialConfiguration, UserLongCompositePK> daoResults = new BasicFilterResults<>(
				Arrays.asList(conf));
		given(credentialDao.findFiltered(any(BasicFilter.class), isNull(), isNull(), isNull()))
				.willReturn(daoResults);

		// WHEN
		FilterResults<CredentialConfiguration, UserLongCompositePK> result = biz
				.configurationsForUser(userId, null, CredentialConfiguration.class);

		// THEN
		then(credentialDao).should().findFiltered(filterCaptor.capture(), isNull(), isNull(), isNull());

		BasicFilter expectedFilter = new BasicFilter();
		expectedFilter.setUserId(userId);

		and.then(filterCaptor.getValue()).as("Filter has user ID set").isEqualTo(expectedFilter);

		and.then(result).as("Result provided from DAO").isSameAs(daoResults);
	}

	@Test
	public void transformConfigurationsForUser() {
		// GIVEN
		Long userId = randomLong();
		TransformConfiguration conf = new TransformConfiguration(userId, randomLong(), now(),
				randomString(), randomString());
		final BasicFilterResults<TransformConfiguration, UserLongCompositePK> daoResults = new BasicFilterResults<>(
				Arrays.asList(conf));
		given(transformDao.findFiltered(any(BasicFilter.class), isNull(), isNull(), isNull()))
				.willReturn(daoResults);

		// WHEN
		FilterResults<TransformConfiguration, UserLongCompositePK> result = biz
				.configurationsForUser(userId, null, TransformConfiguration.class);

		// THEN
		then(transformDao).should().findFiltered(filterCaptor.capture(), isNull(), isNull(), isNull());

		BasicFilter expectedFilter = new BasicFilter();
		expectedFilter.setUserId(userId);

		and.then(filterCaptor.getValue()).as("Filter has user ID set").isEqualTo(expectedFilter);

		and.then(result).as("Result provided from DAO").isSameAs(daoResults);
	}

	@Test
	public void endpointConfigurationsForUser() {
		// GIVEN
		Long userId = randomLong();
		EndpointConfiguration conf = new EndpointConfiguration(userId, randomUUID(), now(),
				randomString());
		final BasicFilterResults<EndpointConfiguration, UserUuidPK> daoResults = new BasicFilterResults<>(
				Arrays.asList(conf));
		given(endpointDao.findFiltered(any(BasicFilter.class), isNull(), isNull(), isNull()))
				.willReturn(daoResults);

		// WHEN
		FilterResults<EndpointConfiguration, UserUuidPK> result = biz.configurationsForUser(userId, null,
				EndpointConfiguration.class);

		// THEN
		then(endpointDao).should().findFiltered(filterCaptor.capture(), isNull(), isNull(), isNull());

		BasicFilter expectedFilter = new BasicFilter();
		expectedFilter.setUserId(userId);

		and.then(filterCaptor.getValue()).as("Filter has user ID set").isEqualTo(expectedFilter);

		and.then(result).as("Result provided from DAO").isSameAs(daoResults);
	}

	@Test
	public void endpointAuthConfigurationsForUser() {
		// GIVEN
		Long userId = randomLong();
		EndpointAuthConfiguration conf = new EndpointAuthConfiguration(userId, randomUUID(),
				randomLong(), now());
		final BasicFilterResults<EndpointAuthConfiguration, UserUuidLongCompositePK> daoResults = new BasicFilterResults<>(
				Arrays.asList(conf));
		given(endpointAuthDao.findFiltered(any(BasicFilter.class), isNull(), isNull(), isNull()))
				.willReturn(daoResults);

		// WHEN
		FilterResults<EndpointAuthConfiguration, UserUuidLongCompositePK> result = biz
				.configurationsForUser(userId, null, EndpointAuthConfiguration.class);

		// THEN
		then(endpointAuthDao).should().findFiltered(filterCaptor.capture(), isNull(), isNull(),
				isNull());

		BasicFilter expectedFilter = new BasicFilter();
		expectedFilter.setUserId(userId);

		and.then(filterCaptor.getValue()).as("Filter has user ID set").isEqualTo(expectedFilter);

		and.then(result).as("Result provided from DAO").isSameAs(daoResults);
	}

	@Test
	public void credentialConfigurationForId() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		CredentialConfiguration conf = new CredentialConfiguration(pk, now(), randomString());

		given(credentialDao.get(pk)).willReturn(conf);

		// WHEN
		CredentialConfiguration result = biz.configurationForId(pk, CredentialConfiguration.class);

		// THEN
		and.then(result).as("Result provided from DAO").isSameAs(conf);
	}

	@Test
	public void transformConfigurationForId() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		TransformConfiguration conf = new TransformConfiguration(pk, now(), randomString(),
				randomString());

		given(transformDao.get(pk)).willReturn(conf);

		// WHEN
		TransformConfiguration result = biz.configurationForId(pk, TransformConfiguration.class);

		// THEN
		and.then(result).as("Result provided from DAO").isSameAs(conf);
	}

	@Test
	public void endpointConfigurationForId() {
		// GIVEN
		Long userId = randomLong();
		UUID entityId = randomUUID();
		UserUuidPK pk = new UserUuidPK(userId, entityId);
		EndpointConfiguration conf = new EndpointConfiguration(pk, now(), randomString());

		given(endpointDao.get(pk)).willReturn(conf);

		// WHEN
		EndpointConfiguration result = biz.configurationForId(pk, EndpointConfiguration.class);

		// THEN
		and.then(result).as("Result provided from DAO").isSameAs(conf);
	}

	@Test
	public void endpointAuthConfigurationForId() {
		// GIVEN
		Long userId = randomLong();
		UUID endpointId = randomUUID();
		Long entityId = randomLong();
		UserUuidLongCompositePK pk = new UserUuidLongCompositePK(userId, endpointId, entityId);
		EndpointAuthConfiguration conf = new EndpointAuthConfiguration(pk, now());

		given(endpointAuthDao.get(pk)).willReturn(conf);

		// WHEN
		EndpointAuthConfiguration result = biz.configurationForId(pk, EndpointAuthConfiguration.class);

		// THEN
		and.then(result).as("Result provided from DAO").isSameAs(conf);
	}

	@Test
	public void credentialConfigurationSave() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		CredentialConfiguration conf = new CredentialConfiguration(pk, now(), randomString());
		conf.setPassword("this should be erased");

		// encode password
		final String password = randomString();
		given(passwordEncoder.isPasswordEncrypted(password)).willReturn(false);

		final String encodedPassword = randomString();
		given(passwordEncoder.encode(password)).willReturn(encodedPassword);

		// save and retrieve
		given(credentialDao.save(any(CredentialConfiguration.class))).willReturn(pk);
		given(credentialDao.get(pk)).willReturn(conf);

		// WHEN
		CredentialConfigurationInput input = new CredentialConfigurationInput();
		input.setEnabled(true);
		input.setUsername(randomString());
		input.setPassword(password);
		UserLongCompositePK unassignedId = UserLongCompositePK.unassignedEntityIdKey(userId);
		CredentialConfiguration result = biz.saveConfiguration(unassignedId, input);

		// THEN
		// @formatter:off
		then(credentialDao).should().save(credentialCaptor.capture());

		and.then(credentialCaptor.getValue())
			.as("Credential ID unassigned on DAO save")
			.returns(unassignedId, from(CredentialConfiguration::getId))
			.as("Enabled from input")
			.returns(input.isEnabled(), from(CredentialConfiguration::isEnabled))
			.as("Username from input")
			.returns(input.getUsername(), from(CredentialConfiguration::getUsername))
			.as("Password encoded from input")
			.returns(encodedPassword, from(CredentialConfiguration::getPassword))
			;

		and.then(result)
			.as("Result provided from DAO")
			.isSameAs(conf)
			.as("Password is erased")
			.returns(null, from(CredentialConfiguration::getPassword))
			;
		// @formatter:on
	}

	@Test
	public void transformConfigurationSave() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		TransformConfiguration conf = new TransformConfiguration(pk, now(), randomString(),
				randomString());

		// save and retrieve
		given(transformDao.save(any(TransformConfiguration.class))).willReturn(pk);
		given(transformDao.get(pk)).willReturn(conf);

		// WHEN
		TransformConfigurationInput input = new TransformConfigurationInput();
		input.setEnabled(true);
		input.setName(randomString());
		input.setServiceIdentifier(randomString());

		input.setServiceProperties(Map.of("foo", "bar"));
		UserLongCompositePK unassignedId = UserLongCompositePK.unassignedEntityIdKey(userId);
		TransformConfiguration result = biz.saveConfiguration(unassignedId, input);

		// THEN
		// @formatter:off
		then(transformDao).should().save(transformCaptor.capture());

		and.then(transformCaptor.getValue())
			.as("Credential ID unassigned on DAO save")
			.returns(unassignedId, from(TransformConfiguration::getId))
			.as("Enabled from input")
			.returns(input.isEnabled(), from(TransformConfiguration::isEnabled))
			.as("Name from input")
			.returns(input.getName(), from(TransformConfiguration::getName))
			.as("Service ID from input")
			.returns(input.getServiceIdentifier(), from(TransformConfiguration::getServiceIdentifier))
			.as("Service props from input")
			.returns(input.getServiceProperties(), from(TransformConfiguration::getServiceProperties))
			;

		and.then(result).as("Result provided from DAO").isSameAs(conf);
		// @formatter:on
	}

	@Test
	public void endpointConfigurationSave() {
		// GIVEN
		Long userId = randomLong();
		UUID entityId = randomUUID();
		UserUuidPK pk = new UserUuidPK(userId, entityId);
		EndpointConfiguration conf = new EndpointConfiguration(pk, now(), randomString());

		// save and retrieve
		given(endpointDao.save(any(EndpointConfiguration.class))).willReturn(pk);
		given(endpointDao.get(pk)).willReturn(conf);

		// WHEN
		EndpointConfigurationInput input = new EndpointConfigurationInput();
		input.setEnabled(true);
		input.setName(randomString());
		input.setNodeId(randomLong());
		input.setSourceId(randomString());
		input.setTransformId(randomLong());
		UserUuidPK unassignedId = UserUuidPK.unassignedUuidKey(userId);
		EndpointConfiguration result = biz.saveConfiguration(unassignedId, input);

		// THEN
		// @formatter:off
		then(endpointDao).should().save(endpointCaptor.capture());

		and.then(endpointCaptor.getValue())
			.as("Credential ID unassigned on DAO save")
			.returns(unassignedId, from(EndpointConfiguration::getId))
			.as("Enabled from input")
			.returns(input.isEnabled(), from(EndpointConfiguration::isEnabled))
			.as("Name from input")
			.returns(input.getName(), from(EndpointConfiguration::getName))
			.as("Node ID from input")
			.returns(input.getNodeId(), from(EndpointConfiguration::getNodeId))
			.as("Source ID from input")
			.returns(input.getSourceId(), from(EndpointConfiguration::getSourceId))
			.as("Transform ID from input")
			.returns(input.getTransformId(), from(EndpointConfiguration::getTransformId))
			;

		and.then(result).as("Result provided from DAO").isSameAs(conf);
		// @formatter:on
	}

	@Test
	public void endpointConfigurationSave_update() {
		// GIVEN
		final UserUuidPK pk = new UserUuidPK(randomLong(), randomUUID());
		final EndpointConfiguration conf = new EndpointConfiguration(pk, now(), randomString());

		given(endpointDao.get(pk)).willReturn(conf);
		given(endpointDao.save(any(EndpointConfiguration.class))).willReturn(pk);

		final EndpointConfigurationInput input = new EndpointConfigurationInput();
		input.setName(randomString());
		input.setTransformId(randomLong());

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

		final EndpointConfigurationInput input = new EndpointConfigurationInput();
		input.setName(randomString());
		input.setTransformId(randomLong());

		// WHEN
		thenUnknownObject(() -> biz.saveConfiguration(pk, input));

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

	@Test
	public void endpointAuthConfigurationSave() {
		// GIVEN
		Long userId = randomLong();
		UUID endpointId = randomUUID();
		Long credentialId = randomLong();
		UserUuidLongCompositePK pk = new UserUuidLongCompositePK(userId, endpointId, credentialId);
		EndpointAuthConfiguration conf = new EndpointAuthConfiguration(pk, now());

		// save and retrieve
		given(endpointAuthDao.save(any(EndpointAuthConfiguration.class))).willReturn(pk);
		given(endpointAuthDao.get(pk)).willReturn(conf);

		// WHEN
		EndpointAuthConfigurationInput input = new EndpointAuthConfigurationInput();
		input.setEnabled(true);
		UserUuidLongCompositePK saveId = new UserUuidLongCompositePK(userId, endpointId, credentialId);
		EndpointAuthConfiguration result = biz.saveConfiguration(saveId, input);

		// THEN
		// @formatter:off
		then(endpointAuthDao).should().save(endpointAuthCaptor.capture());

		and.then(endpointAuthCaptor.getValue())
			.as("Credential ID unassigned on DAO save")
			.returns(saveId, from(EndpointAuthConfiguration::getId))
			.as("Enabled from input")
			.returns(input.isEnabled(), from(EndpointAuthConfiguration::isEnabled))
			;

		and.then(result).as("Result provided from DAO").isSameAs(conf);
		// @formatter:on
	}

	@Test
	public void credentialConfigurationDelete() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		CredentialConfiguration conf = new CredentialConfiguration(pk, now(), randomString());

		given(credentialDao.entityKey(pk)).willReturn(conf);

		// WHEN
		biz.deleteConfiguration(pk, CredentialConfiguration.class);

		// THEN
		// @formatter:off
		then(credentialDao).should().delete(credentialCaptor.capture());

		and.then(credentialCaptor.getValue())
			.as("Credential ID as provided")
			.returns(pk, from(Entity::getId))
			;
		// @formatter:on
	}

	@Test
	public void transformConfigurationDelete() {
		// GIVEN
		Long userId = randomLong();
		Long entityId = randomLong();
		UserLongCompositePK pk = new UserLongCompositePK(userId, entityId);
		TransformConfiguration conf = new TransformConfiguration(pk, now(), randomString(),
				randomString());

		given(transformDao.entityKey(pk)).willReturn(conf);

		// WHEN
		biz.deleteConfiguration(pk, TransformConfiguration.class);

		// THEN
		// @formatter:off
		then(transformDao).should().delete(transformCaptor.capture());

		and.then(transformCaptor.getValue())
			.as("Transform ID as provided")
			.returns(pk, from(Entity::getId))
			;
		// @formatter:on
	}

	@Test
	public void endpointConfigurationDelete() {
		// GIVEN
		Long userId = randomLong();
		UUID entityId = randomUUID();
		UserUuidPK pk = new UserUuidPK(userId, entityId);
		EndpointConfiguration conf = new EndpointConfiguration(pk, now(), randomString());

		given(endpointDao.entityKey(pk)).willReturn(conf);

		// WHEN
		biz.deleteConfiguration(pk, EndpointConfiguration.class);

		// THEN
		// @formatter:off
		then(endpointDao).should().delete(endpointCaptor.capture());

		and.then(endpointCaptor.getValue())
			.as("Endpoint ID as provided")
			.returns(pk, from(Entity::getId))
			;
		// @formatter:on
	}

	@Test
	public void endpointAuthConfigurationDelete() {
		// GIVEN
		Long userId = randomLong();
		UUID endpointId = randomUUID();
		Long credentialId = randomLong();
		UserUuidLongCompositePK pk = new UserUuidLongCompositePK(userId, endpointId, credentialId);
		EndpointAuthConfiguration conf = new EndpointAuthConfiguration(pk, now());

		given(endpointAuthDao.entityKey(pk)).willReturn(conf);

		// WHEN
		biz.deleteConfiguration(pk, EndpointAuthConfiguration.class);

		// THEN
		// @formatter:off
		then(endpointAuthDao).should().delete(endpointAuthCaptor.capture());

		and.then(endpointAuthCaptor.getValue())
			.as("EndpointAuth ID as provided")
			.returns(pk, from(Entity::getId))
			;
		// @formatter:on
	}

	@SuppressWarnings("unchecked")
	@Test
	public void previewTransform_cacheKeyIncludesModificationDate() throws Exception {
		// GIVEN
		final Long userId = randomLong();
		final Long transformId = randomLong();
		final UserLongCompositePK xformPk = new UserLongCompositePK(userId, transformId);
		final String serviceId = randomString();

		final TransformConfiguration xform = new TransformConfiguration(xformPk, now(), randomString(),
				serviceId);
		xform.setModified(now().truncatedTo(ChronoUnit.SECONDS));

		given(transformDao.get(xformPk)).willReturn(xform);
		given(transformService.getId()).willReturn(serviceId);
		given(transformService.supportsInput(any(), any())).willReturn(true);
		given(transformService.transform(any(), any(), any(), any())).willReturn(List.of());

		final MimeType contentType = MimeType.valueOf("application/json");
		final InputStream in = new ByteArrayInputStream("{}".getBytes(UTF_8));

		// WHEN
		TransformOutput result = biz.previewTransform(xformPk, null, contentType, in, null);

		// THEN
		// @formatter:off
		then(transformService).should().transform(any(), eq(contentType), eq(xform),
				transformParametersCaptor.capture());

		and.then(result)
			.as("Result provided")
			.isNotNull()
			;

		and.then(transformParametersCaptor.getValue())
			.as("Cache key is the entity ident, which includes the modification date, so that "
					+ "editing the XSLT does not serve a stale cached stylesheet")
			.containsEntry(TransformService.PARAM_CONFIGURATION_CACHE_KEY, xform.ident())
			.as("Entity ident differs from the primary key ident")
			.doesNotContainEntry(TransformService.PARAM_CONFIGURATION_CACHE_KEY, xformPk.ident())
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(nullValues = "-", textBlock = """
			# endpoint      , parameters  , expected
			-, -            , -, -        , 1, transform
			-, -            , 2, param    , 2, param
			-, -            , 2, -        , 2, transform
			-, -            , -, param    , 1, param
			-, -            , x, -        , 1, transform
			3, endpoint     , -, -        , 3, endpoint
			3, endpoint     , 2, param    , 3, endpoint
			3, -            , 2, param    , 3, param
			-, endpoint     , 2, param    , 2, endpoint
			3, -            , x, -        , 3, transform
			""")
	public void previewTransform_nodeAndSourceId(@Nullable Long endpointNodeId,
			@Nullable String endpointSourceId, @Nullable String paramNodeId,
			@Nullable String paramSourceId, Long expectedNodeId, String expectedSourceId)
			throws Exception {
		// GIVEN
		final Long userId = randomLong();
		final UserLongCompositePK xformPk = new UserLongCompositePK(userId, randomLong());
		final String serviceId = randomString();
		given(transformDao.get(xformPk))
				.willReturn(new TransformConfiguration(xformPk, now(), randomString(), serviceId));

		final UserUuidPK endpointPk = new UserUuidPK(userId, randomUUID());
		final EndpointConfiguration endpoint = new EndpointConfiguration(endpointPk, now(),
				randomString());
		endpoint.setNodeId(endpointNodeId);
		endpoint.setSourceId(endpointSourceId);
		given(endpointDao.get(endpointPk)).willReturn(endpoint);

		final Datum datum = nodeDatum(1L, "transform", now(),
				new DatumSamples(Map.of("foo", 1), null, null));
		given(transformService.getId()).willReturn(serviceId);
		given(transformService.supportsInput(any(), any())).willReturn(true);
		given(transformService.transform(any(), any(), any(), any())).willReturn(List.of(datum));

		final Map<String, Object> parameters = new HashMap<>(4);
		if ( paramNodeId != null ) {
			parameters.put(DatumInputEndpointBiz.PARAM_NODE_ID, paramNodeId);
		}
		if ( paramSourceId != null ) {
			parameters.put(DatumInputEndpointBiz.PARAM_SOURCE_ID, paramSourceId);
		}

		// WHEN
		TransformOutput result = biz.previewTransform(xformPk, endpointPk.getUuid(),
				MimeType.valueOf("application/json"), new ByteArrayInputStream("{}".getBytes(UTF_8)),
				parameters);

		// THEN
		// @formatter:off
		and.then(result.message())
			.as("Transform succeeded")
			.isNull()
			;
		and.then(result.datum())
			.as("ID of endpoint used, or else of parameters, or else of transform")
			.extracting(Datum::getObjectId, Datum::getSourceId)
			.containsExactly(tuple(expectedNodeId, expectedSourceId))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(nullValues = "-", textBlock = """
			# endpoint       , given           , expected
			-                , application/json, application/json
			application/json , text/plain      , application/json
			application/json , application/json, application/json
			""")
	public void previewTransform_endpointContentType(@Nullable String endpointContentType,
			String contentType, String expectedContentType) throws Exception {
		// GIVEN
		final Long userId = randomLong();
		final UserLongCompositePK xformPk = new UserLongCompositePK(userId, randomLong());
		final String serviceId = randomString();
		given(transformDao.get(xformPk))
				.willReturn(new TransformConfiguration(xformPk, now(), randomString(), serviceId));

		final UserUuidPK endpointPk = new UserUuidPK(userId, randomUUID());
		final EndpointConfiguration endpoint = new EndpointConfiguration(endpointPk, now(),
				randomString());
		endpoint.setRequestContentType(endpointContentType);
		given(endpointDao.get(endpointPk)).willReturn(endpoint);

		final MimeType expectedType = MimeType.valueOf(expectedContentType);
		given(transformService.getId()).willReturn(serviceId);
		given(transformService.supportsInput(any(), eq(expectedType))).willReturn(true);
		given(transformService.transform(any(), eq(expectedType), any(), any())).willReturn(List.of());

		// WHEN
		TransformOutput result = biz.previewTransform(xformPk, endpointPk.getUuid(),
				MimeType.valueOf(contentType), new ByteArrayInputStream("{}".getBytes(UTF_8)), null);

		// THEN
		// @formatter:off
		and.then(result.message())
			.as("Content type of endpoint used, or else the given one")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void previewTransform_contentTypeNotSupported() {
		// GIVEN
		final UserLongCompositePK xformPk = new UserLongCompositePK(randomLong(), randomLong());
		final String serviceId = randomString();
		given(transformDao.get(xformPk))
				.willReturn(new TransformConfiguration(xformPk, now(), randomString(), serviceId));
		given(transformService.getId()).willReturn(serviceId);
		given(transformService.supportsInput(any(), any())).willReturn(false);

		// THEN
		// @formatter:off
		and.thenThrownBy(() -> biz.previewTransform(xformPk, null, MimeType.valueOf("text/plain"),
				new ByteArrayInputStream(new byte[0]), null))
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessage("Transform service %s does not support input type text/plain.", serviceId)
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

}
