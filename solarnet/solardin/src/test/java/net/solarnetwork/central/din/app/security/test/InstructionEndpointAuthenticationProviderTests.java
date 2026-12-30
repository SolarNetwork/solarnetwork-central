/* ==================================================================
 * InstructionEndpointAuthenticationProviderTests.java - 30/12/2026 5:10:00 pm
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

package net.solarnetwork.central.din.app.security.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.catchThrowableOfType;
import static org.assertj.core.api.BDDAssertions.then;
import static org.mockito.BDDMockito.given;
import java.util.UUID;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import net.solarnetwork.central.din.app.security.EndpointAuthenticationDetails;
import net.solarnetwork.central.din.app.security.InstructionEndpointAuthenticationProvider;
import net.solarnetwork.central.inin.security.AuthenticatedEndpointCredentials;
import net.solarnetwork.central.inin.security.CredentialAuthorizationDao;

/**
 * Test cases for the {@link InstructionEndpointAuthenticationProvider} class.
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
public class InstructionEndpointAuthenticationProviderTests {

	@Mock
	private CredentialAuthorizationDao authDao;

	private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

	private InstructionEndpointAuthenticationProvider provider;

	@BeforeEach
	public void setup() {
		provider = new InstructionEndpointAuthenticationProvider(authDao, passwordEncoder);
	}

	@Test
	public void supports_upt() {
		boolean result = provider.supports(UsernamePasswordAuthenticationToken.class);
		then(result).as("UserPassword token supported").isTrue();
	}

	@Test
	public void auth_noDetails() {
		// GIVEN
		var auth = UsernamePasswordAuthenticationToken.unauthenticated("user", "pass");

		// WHEN
		Authentication result = provider.authenticate(auth);

		// THEN
		then(result).as("Not authenticated because no UserDetails provided").isNull();
	}

	@Test
	public void auth_notEndpointDetails() {
		// GIVEN
		var auth = UsernamePasswordAuthenticationToken.unauthenticated("user", "pass");
		var authDetails = new WebAuthenticationDetails("127.0.0.1", null);
		auth.setDetails(authDetails);

		// WHEN
		Authentication result = provider.authenticate(auth);

		// THEN
		then(result).as("Not authenticated because UserDetails not EndpointAuthenticationDetails")
				.isNull();
	}

	@Test
	public void auth_ok() {
		// GIVEN
		final Long userId = randomLong();
		final UUID endpointId = UUID.randomUUID();
		final String username = randomString();
		final String password = randomString();
		final String passwordEncoded = passwordEncoder.encode(password);

		var auth = UsernamePasswordAuthenticationToken.unauthenticated(username, password);
		var authDetails = new EndpointAuthenticationDetails("127.0.0.1", null, userId, endpointId);
		auth.setDetails(authDetails);

		AuthenticatedEndpointCredentials details = new AuthenticatedEndpointCredentials(userId,
				endpointId, username, passwordEncoded, true, false, false);
		given(authDao.credentialsForEndpoint(endpointId, username, false)).willReturn(details);

		// WHEN
		Authentication result = provider.authenticate(auth);

		// THEN
		// @formatter:off
		then(result)
			.as("Authenticated ")
			.isNotNull()
			.as("Username from input")
			.returns(username, Authentication::getPrincipal)
			.as("Password cleared")
			.returns(null, Authentication::getCredentials)
			.extracting(Authentication::getDetails)
			.as("UserDetails is AuthenticatedEndpointCredentials from DAO")
			.isSameAs(details)
			.asInstanceOf(InstanceOfAssertFactories.type(AuthenticatedEndpointCredentials.class))
			.as("UserDetails password cleared")
			.returns(null, AuthenticatedEndpointCredentials::getPassword)
			;
		// @formatter:on
	}

	@Test
	public void auth_badPassword() {
		// GIVEN
		final Long userId = randomLong();
		final UUID endpointId = UUID.randomUUID();
		final String username = randomString();
		final String password = randomString();
		final String passwordEncoded = passwordEncoder.encode(password);

		var auth = UsernamePasswordAuthenticationToken.unauthenticated(username, "bad.password");
		var authDetails = new EndpointAuthenticationDetails("127.0.0.1", null, userId, endpointId);
		auth.setDetails(authDetails);

		AuthenticatedEndpointCredentials details = new AuthenticatedEndpointCredentials(userId,
				endpointId, username, passwordEncoded, true, false, false);
		given(authDao.credentialsForEndpoint(endpointId, username, false)).willReturn(details);

		// WHEN
		BadCredentialsException result = catchThrowableOfType(BadCredentialsException.class,
				() -> provider.authenticate(auth));

		// THEN
		// @formatter:off
		then(result)
			.as("Bad password results in exception")
			.isNotNull()
			;
		// @formatter:on
	}

	@Test
	public void auth_userNotFound() {
		// GIVEN
		final Long userId = randomLong();
		final UUID endpointId = UUID.randomUUID();
		final String username = randomString();

		var auth = UsernamePasswordAuthenticationToken.unauthenticated(username, "bad.password");
		var authDetails = new EndpointAuthenticationDetails("127.0.0.1", null, userId, endpointId);
		auth.setDetails(authDetails);

		given(authDao.credentialsForEndpoint(endpointId, username, false)).willReturn(null);

		// WHEN
		BadCredentialsException result = catchThrowableOfType(BadCredentialsException.class,
				() -> provider.authenticate(auth));

		// THEN
		// @formatter:off
		then(result)
			.as("User not found results in exception")
			.isNotNull()
			;
		// @formatter:on
	}

	/**
	 * Authenticate with a credential that has a given status.
	 *
	 * @param enabled
	 *        {@code true} if the credential is enabled for the endpoint
	 * @param expired
	 *        {@code true} if the credential has expired
	 * @param validPassword
	 *        {@code true} to provide the right password
	 * @return the exception thrown, or {@code null}
	 */
	private AuthenticationException authenticateWithStatus(boolean enabled, boolean expired,
			boolean validPassword) {
		final Long userId = randomLong();
		final UUID endpointId = UUID.randomUUID();
		final String username = randomString();
		final String password = randomString();

		var auth = UsernamePasswordAuthenticationToken.unauthenticated(username,
				validPassword ? password : "bad.password");
		auth.setDetails(new EndpointAuthenticationDetails("127.0.0.1", null, userId, endpointId));

		given(authDao.credentialsForEndpoint(endpointId, username, false))
				.willReturn(new AuthenticatedEndpointCredentials(userId, endpointId, username,
						passwordEncoder.encode(password), enabled, expired, false));

		return catchThrowableOfType(AuthenticationException.class, () -> provider.authenticate(auth));
	}

	@Test
	public void auth_disabled() {
		// WHEN
		AuthenticationException result = authenticateWithStatus(false, false, true);

		// THEN
		// @formatter:off
		then(result)
			.as("Disabled endpoint, credential, or authorization results in exception")
			.isInstanceOf(DisabledException.class)
			;
		// @formatter:on
	}

	@Test
	public void auth_expired() {
		// WHEN
		AuthenticationException result = authenticateWithStatus(true, true, true);

		// THEN
		// @formatter:off
		then(result)
			.as("Expired credential results in exception")
			.isInstanceOf(CredentialsExpiredException.class)
			;
		// @formatter:on
	}

	@Test
	public void auth_disabled_badPassword() {
		// WHEN
		AuthenticationException result = authenticateWithStatus(false, true, false);

		// THEN
		// @formatter:off
		then(result)
			.as("Status not revealed without the right password")
			.isInstanceOf(BadCredentialsException.class)
			;
		// @formatter:on
	}

}
