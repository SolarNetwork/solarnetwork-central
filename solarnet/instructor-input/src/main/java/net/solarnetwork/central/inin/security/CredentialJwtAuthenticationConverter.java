/* ==================================================================
 * CredentialJwtAuthenticationConverter.java - 12/04/2024 9:43:19 am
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

package net.solarnetwork.central.inin.security;

import static net.solarnetwork.central.inin.security.SecurityUtils.jwtTokenIdentifier;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.io.Serial;
import java.net.URL;
import java.util.Collection;
import java.util.UUID;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.AccountStatusUserDetailsChecker;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsChecker;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Convert a JWT into an authentication token, for an endpoint.
 *
 * @author matt
 * @version 2.0
 */
public class CredentialJwtAuthenticationConverter {

	private final CredentialAuthorizationDao authDao;
	private final Converter<Jwt, Collection<GrantedAuthority>> jwtGrantedAuthoritiesConverter;
	private final String principalClaimName;
	private final UserDetailsChecker userDetailsChecker = new AccountStatusUserDetailsChecker();

	/**
	 * Constructor.
	 *
	 * @param authDao
	 *        the authorization DAO
	 */
	public CredentialJwtAuthenticationConverter(CredentialAuthorizationDao authDao) {
		this(authDao, new JwtScopeGrantedAuthoritiesConverter(), JwtClaimNames.SUB);
	}

	/**
	 * Constructor.
	 *
	 * @param authDao
	 *        the authorization DAO
	 * @param jwtGrantedAuthoritiesConverter
	 *        the converter of a JWT to its authorities
	 * @param principalClaimName
	 *        the name of the claim with the principal
	 */
	public CredentialJwtAuthenticationConverter(CredentialAuthorizationDao authDao,
			Converter<Jwt, Collection<GrantedAuthority>> jwtGrantedAuthoritiesConverter,
			String principalClaimName) {
		super();
		this.authDao = requireNonNullArgument(authDao, "authDao");
		this.jwtGrantedAuthoritiesConverter = requireNonNullArgument(jwtGrantedAuthoritiesConverter,
				"jwtGrantedAuthoritiesConverter");
		this.principalClaimName = requireNonNullArgument(principalClaimName, "principalClaimName");
	}

	/**
	 * Convert a JWT.
	 *
	 * @param jwt
	 *        the JWT to convert
	 * @param endpointId
	 *        the ID of the endpoint to authenticate for
	 * @return the authentication token
	 * @throws AuthenticationException
	 *         if the credential of the JWT is not authorized for the endpoint,
	 *         if the endpoint, credential, or authorization is disabled, or if
	 *         the credential has expired
	 */
	public AbstractAuthenticationToken convert(Jwt jwt, UUID endpointId) {
		Collection<GrantedAuthority> authorities = jwtGrantedAuthoritiesConverter.convert(jwt);
		URL issuer = jwt.getIssuer();
		if ( issuer == null ) {
			throw new BadCredentialsException("Invalid JWT token (no issuer).");
		}
		String principalClaimValue = jwt.getClaimAsString(this.principalClaimName);
		if ( principalClaimValue == null ) {
			throw new BadCredentialsException("Invalid JWT token (no principal claim).");
		}

		String token = jwtTokenIdentifier(issuer, principalClaimValue);

		EndpointUserDetails info = authDao.credentialsForEndpoint(endpointId, token, true);
		if ( info == null ) {
			throw new BadCredentialsException("Invalid JWT token.");
		}
		userDetailsChecker.check(info);
		return new EndpointJwtAuthenticatedToken(jwt, authorities, principalClaimValue, info);
	}

	private static class EndpointJwtAuthenticatedToken extends JwtAuthenticationToken
			implements SecurityEndpointCredential {

		@Serial
		private static final long serialVersionUID = 4692483558955660840L;

		private final EndpointUserDetails info;

		private EndpointJwtAuthenticatedToken(Jwt jwt,
				Collection<? extends GrantedAuthority> authorities, String name,
				EndpointUserDetails info) {
			super(jwt, authorities, name);
			this.info = requireNonNullArgument(info, "info");
		}

		@Override
		public boolean isAuthenticatedWithToken() {
			return true;
		}

		@Override
		public Long getUserId() {
			return info.getUserId();
		}

		@Override
		public UUID getEndpointId() {
			return info.getEndpointId();
		}

		@Override
		public String getUsername() {
			return info.getUsername();
		}

		@Override
		public boolean isOauth() {
			return true;
		}

	}

}
