/* ==================================================================
 * UserAuthTokenDeleteSupportTests.java - 30/12/2026 8:10:00 pm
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

package net.solarnetwork.central.reg.support.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.IntStream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamConfigurationDao;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.datum.export.domain.ScheduleType;
import net.solarnetwork.central.din.dao.EndpointConfigurationDao;
import net.solarnetwork.central.din.domain.EndpointConfiguration;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.reg.support.UserAuthTokenDeleteSupport;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.user.biz.UserBiz;
import net.solarnetwork.central.user.datum.expire.dao.ExpireUserDataConfigurationDao;
import net.solarnetwork.central.user.datum.expire.domain.ExpireUserDataConfiguration;
import net.solarnetwork.central.user.datum.export.dao.UserDatumExportConfigurationDao;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportConfiguration;
import net.solarnetwork.domain.Result;
import net.solarnetwork.domain.datum.ObjectDatumKind;

/**
 * Test cases for the {@link UserAuthTokenDeleteSupport} class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class UserAuthTokenDeleteSupportTests {

	@Mock
	private UserBiz userBiz;

	@Mock
	private EndpointConfigurationDao endpointDao;

	@Mock
	private net.solarnetwork.central.inin.dao.EndpointConfigurationDao instructionEndpointDao;

	@Mock
	private UserDatumExportConfigurationDao exportDao;

	@Mock
	private ExpireUserDataConfigurationDao expireDao;

	@Mock
	private CloudDatumStreamConfigurationDao datumStreamDao;

	private Long userId;
	private String tokenId;
	private UserAuthTokenDeleteSupport support;

	@BeforeEach
	public void setup() {
		userId = randomLong();
		tokenId = randomString(20);
		final var messageSource = new ResourceBundleMessageSource();
		messageSource.setBasename("messages");
		messageSource.setDefaultEncoding("UTF-8");
		support = new UserAuthTokenDeleteSupport(userBiz, endpointDao, instructionEndpointDao, exportDao,
				expireDao, datumStreamDao, messageSource);
	}

	private EndpointConfiguration endpoint(String name, @Nullable String tokenId) {
		final var conf = new EndpointConfiguration(userId, UUID.randomUUID(), Instant.now(), name);
		conf.setTokenId(tokenId);
		return conf;
	}

	private net.solarnetwork.central.inin.domain.EndpointConfiguration instructionEndpoint(String name,
			@Nullable String tokenId) {
		final var conf = new net.solarnetwork.central.inin.domain.EndpointConfiguration(userId,
				UUID.randomUUID(), Instant.now(), name);
		conf.setTokenId(tokenId);
		return conf;
	}

	private UserDatumExportConfiguration export(String name, @Nullable String tokenId) {
		final var conf = new UserDatumExportConfiguration(new UserLongCompositePK(userId, randomLong()),
				Instant.now(), name, ScheduleType.Daily, 0, Instant.now());
		conf.setTokenId(tokenId);
		return conf;
	}

	private ExpireUserDataConfiguration expirePolicy(String name, @Nullable String tokenId) {
		final var conf = new ExpireUserDataConfiguration(randomLong(), userId, Instant.now(), name,
				"test");
		conf.setTokenId(tokenId);
		return conf;
	}

	private CloudDatumStreamConfiguration datumStream(String name, @Nullable String tokenId) {
		final var conf = new CloudDatumStreamConfiguration(userId, randomLong(), Instant.now(), name,
				"test", ObjectDatumKind.Node);
		conf.setTokenId(tokenId);
		return conf;
	}

	@Test
	public void deleted() {
		// WHEN
		final ResponseEntity<Result<Object>> result = support.deleteToken(userId, tokenId,
				Locale.ENGLISH);

		// THEN
		// @formatter:off
		then(userBiz).should().deleteUserAuthToken(userId, tokenId);
		then(endpointDao).shouldHaveNoInteractions();

		and.then(result)
			.as("OK")
			.returns(HttpStatus.OK, from(ResponseEntity::getStatusCode))
			.extracting(ResponseEntity::getBody)
			.returns(true, from(Result::getSuccess))
			;
		// @formatter:on
	}

	@Test
	public void inUse() {
		// GIVEN
		willThrow(new DataIntegrityViolationException("Boom.")).given(userBiz)
				.deleteUserAuthToken(userId, tokenId);
		given(endpointDao.findAll(userId, null)).willReturn(List.of(endpoint("Solar {0} <b>", tokenId),
				endpoint("Web", null), endpoint("Other", randomString(20)), endpoint("Meter", tokenId)));
		given(instructionEndpointDao.findAll(userId, null)).willReturn(
				List.of(instructionEndpoint("Web", null), instructionEndpoint("Limit", tokenId)));
		given(exportDao.findConfigurationsForUser(userId)).willReturn(
				List.of(export("Weekly", tokenId), export("Web", null), export("Daily", tokenId)));
		given(expireDao.findConfigurationsForUser(userId))
				.willReturn(List.of(expirePolicy("Web", null), expirePolicy("Old raw data", tokenId)));
		given(datumStreamDao.findAll(userId, null))
				.willReturn(List.of(datumStream("Web", null), datumStream("Inverter", tokenId)));

		// WHEN
		final ResponseEntity<Result<Object>> result = support.deleteToken(userId, tokenId,
				Locale.ENGLISH);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Unprocessable")
			.returns(HttpStatus.UNPROCESSABLE_CONTENT, from(ResponseEntity::getStatusCode))
			.extracting(ResponseEntity::getBody)
			.returns(false, from(Result::getSuccess))
			.as("Code of a foreign key violation")
			.returns("DAO.00105", from(Result::getCode))
			.extracting(Result::getMessage)
			.asString()
			.as("Everything saved with the token named, sorted")
			.contains(": datum input endpoints (Meter, Solar {0} <b>); "
					+ "instruction input endpoints (Limit); datum exports (Daily, Weekly); "
					+ "datum expire policies (Old raw data); cloud datum streams (Inverter).")
			.as("Others not named")
			.doesNotContain("Web", "Other")
			;
		// @formatter:on
	}

	@Test
	public void inUse_many() {
		// GIVEN
		willThrow(new DataIntegrityViolationException("Boom.")).given(userBiz)
				.deleteUserAuthToken(userId, tokenId);
		given(endpointDao.findAll(userId, null)).willReturn(IntStream.rangeClosed(1, 12)
				.mapToObj(n -> endpoint("E%02d".formatted(n), tokenId)).toList());

		// WHEN
		final ResponseEntity<Result<Object>> result = support.deleteToken(userId, tokenId,
				Locale.ENGLISH);

		// THEN
		// @formatter:off
		and.then(result.getBody())
			.extracting(Result::getMessage)
			.asString()
			.as("First 10 endpoints named")
			.contains(": datum input endpoints "
					+ "(E01, E02, E03, E04, E05, E06, E07, E08, E09, E10, \u2026).")
			.doesNotContain("E11")
			;
		// @formatter:on
	}

	@Test
	public void otherViolation() {
		// GIVEN
		final var error = new DataIntegrityViolationException("Boom.");
		willThrow(error).given(userBiz).deleteUserAuthToken(userId, tokenId);
		given(endpointDao.findAll(userId, null)).willReturn(List.of(endpoint("Web", null)));

		// THEN
		// @formatter:off
		and.thenThrownBy(() -> support.deleteToken(userId, tokenId, Locale.ENGLISH))
			.as("Error not caused by a use of the token thrown as it is")
			.isSameAs(error)
			;
		// @formatter:on
	}

	@Test
	public void denied() {
		// GIVEN
		final var error = new AuthorizationException(Reason.ACCESS_DENIED, tokenId);
		willThrow(error).given(userBiz).deleteUserAuthToken(any(), any());

		// THEN
		// @formatter:off
		and.thenThrownBy(() -> support.deleteToken(userId, tokenId, Locale.ENGLISH))
			.isSameAs(error)
			;
		// @formatter:on
		then(endpointDao).shouldHaveNoInteractions();
	}

}
