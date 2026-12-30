/* ==================================================================
 * DatumEndpointAuthenticationProvider.java - 23/02/2024 1:30:06 pm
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

package net.solarnetwork.central.din.app.security;

import org.jspecify.annotations.Nullable;
import org.springframework.security.authentication.AccountStatusUserDetailsChecker;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UserDetailsChecker;
import org.springframework.security.crypto.password.PasswordEncoder;
import net.solarnetwork.central.inin.security.CredentialAuthorizationDao;
import net.solarnetwork.central.inin.security.EndpointUserDetails;
import net.solarnetwork.util.ObjectUtils;

/**
 * Authentication provider for endpoint credentials.
 *
 * @author matt
 * @version 1.1
 */
public class InstructionEndpointAuthenticationProvider implements AuthenticationProvider {

	private final CredentialAuthorizationDao authDao;
	private final PasswordEncoder passwordEncoder;
	private final UserDetailsChecker userDetailsChecker = new AccountStatusUserDetailsChecker();

	/**
	 * Constructor.
	 *
	 * @param authDao
	 *        the authorization DAO
	 * @param passwordEncoder
	 *        the password encoder
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public InstructionEndpointAuthenticationProvider(CredentialAuthorizationDao authDao,
			PasswordEncoder passwordEncoder) {
		super();
		this.authDao = ObjectUtils.requireNonNullArgument(authDao, "authDao");
		this.passwordEncoder = ObjectUtils.requireNonNullArgument(passwordEncoder, "passwordEncoder");
	}

	@Override
	public boolean supports(Class<?> authentication) {
		return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
	}

	@Override
	public @Nullable Authentication authenticate(Authentication authentication)
			throws AuthenticationException {
		if ( authentication.getDetails() instanceof EndpointAuthenticationDetails endpointDetails
				&& endpointDetails.getEndpointId() != null
				&& authentication.getPrincipal() instanceof String username
				&& authentication.getCredentials() instanceof String password ) {
			EndpointUserDetails user = authDao.credentialsForEndpoint(endpointDetails.getEndpointId(),
					username, false);
			if ( (user == null) || !passwordEncoder.matches(password, user.getPassword()) ) {
				throw new BadCredentialsException("Bad credentials");
			}

			// refuse if the endpoint, credential, or authorization is disabled, or the
			// credential has expired; only after the password has been verified, so the
			// status is not revealed otherwise
			userDetailsChecker.check(user);

			UsernamePasswordAuthenticationToken result = UsernamePasswordAuthenticationToken
					.authenticated(username, password, user.getAuthorities());
			result.setDetails(user);
			result.eraseCredentials();

			return result;
		}
		return null;
	}

}
