/* ==================================================================
 * InstructionEndpointJwtAuthenticationProvider.java - 30/12/2026 5:30:00 pm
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

package net.solarnetwork.central.din.app.security;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import net.solarnetwork.central.inin.security.CredentialAuthorizationDao;
import net.solarnetwork.central.inin.security.CredentialJwtAuthenticationConverter;

/**
 * Authentication provider for the OAuth credentials of instruction input
 * endpoints.
 *
 * <p>
 * A JWT does not say which endpoint it is used for, so the endpoint is taken
 * from the {@link EndpointAuthenticationDetails} of the request. The credential
 * must be authorized for that endpoint.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public class InstructionEndpointJwtAuthenticationProvider implements AuthenticationProvider {

	private final JwtDecoder jwtDecoder;
	private final CredentialJwtAuthenticationConverter converter;

	/**
	 * Constructor.
	 *
	 * @param jwtDecoder
	 *        the JWT decoder
	 * @param authDao
	 *        the authorization DAO
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public InstructionEndpointJwtAuthenticationProvider(JwtDecoder jwtDecoder,
			CredentialAuthorizationDao authDao) {
		super();
		this.jwtDecoder = requireNonNullArgument(jwtDecoder, "jwtDecoder");
		this.converter = new CredentialJwtAuthenticationConverter(authDao);
	}

	@Override
	public boolean supports(Class<?> authentication) {
		return BearerTokenAuthenticationToken.class.isAssignableFrom(authentication);
	}

	@Override
	public @Nullable Authentication authenticate(Authentication authentication)
			throws AuthenticationException {
		final UUID endpointId = (authentication
				.getDetails() instanceof EndpointAuthenticationDetails details ? details.getEndpointId()
						: null);
		if ( endpointId == null ) {
			throw new BadCredentialsException("Endpoint not provided");
		}
		final JwtAuthenticationProvider provider = new JwtAuthenticationProvider(jwtDecoder);
		provider.setJwtAuthenticationConverter(jwt -> converter.convert(jwt, endpointId));
		return provider.authenticate(authentication);
	}

}
