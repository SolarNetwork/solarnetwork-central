/* ==================================================================
 * RetryingOAuth2AuthorizedClientManager.java - 16/10/2024 12:28:17 pm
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

package net.solarnetwork.central.security.service;

import org.jspecify.annotations.Nullable;
import org.springframework.security.oauth2.client.ClientAuthorizationException;
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import net.solarnetwork.util.ObjectUtils;

/**
 * {@link OAuth2AuthorizedClientManager} that re-tries when authorization fails,
 * without the stored refresh token.
 *
 * <p>
 * The reason for this implementation is that sometimes a refresh token is used
 * but it turns out to be invalidated. By trying again without the refresh
 * token, a new token is forced when the delegate has some other way to obtain
 * one, such as the client credentials or password grants.
 * </p>
 *
 * <p>
 * The stored authorized client is never removed by this class. A failed refresh
 * does not mean the refresh token is invalid: the token service might be
 * unavailable, or limiting requests. When the refresh token is the only way to
 * obtain a new access token, such as one first obtained from an authorization
 * code, removing it would lose the authorization for good. If the retry does
 * not produce a new access token the original exception is thrown, and the
 * stored authorized client is left as it is for a later attempt.
 * </p>
 *
 * @author matt
 * @version 1.1
 */
public class RetryingOAuth2AuthorizedClientManager implements OAuth2AuthorizedClientManager {

	private final OAuth2AuthorizedClientManager delegate;
	private final OAuth2AuthorizedClientService clientService;

	/**
	 * Constructor.
	 *
	 * @param delegate
	 *        the delegate manager
	 * @param clientService
	 *        the client service
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public RetryingOAuth2AuthorizedClientManager(OAuth2AuthorizedClientManager delegate,
			OAuth2AuthorizedClientService clientService) {
		super();
		this.delegate = ObjectUtils.requireNonNullArgument(delegate, "delegate");
		this.clientService = ObjectUtils.requireNonNullArgument(clientService, "clientService");
	}

	@Override
	public @Nullable OAuth2AuthorizedClient authorize(OAuth2AuthorizeRequest authorizeRequest) {
		try {
			return delegate.authorize(authorizeRequest);
		} catch ( ClientAuthorizationException e ) {
			final OAuth2AuthorizedClient result;
			try {
				result = authorizeWithoutRefreshToken(authorizeRequest, e);
			} catch ( RuntimeException e2 ) {
				e2.addSuppressed(e);
				throw e2;
			}
			if ( result == null ) {
				throw e;
			}
			return result;
		}
	}

	/**
	 * Try to authorize again after a failure, without using the stored refresh
	 * token.
	 *
	 * @param authorizeRequest
	 *        the request that failed
	 * @param failure
	 *        the failure
	 * @return the newly authorized client, or {@code null} if the delegate has
	 *         no other way to authorize the client
	 */
	private @Nullable OAuth2AuthorizedClient authorizeWithoutRefreshToken(
			OAuth2AuthorizeRequest authorizeRequest, ClientAuthorizationException failure) {
		final OAuth2AuthorizedClient stored = clientService.loadAuthorizedClient(
				failure.getClientRegistrationId(), authorizeRequest.getPrincipal().getName());
		if ( stored == null ) {
			// nothing stored, or the delegate removed it as no longer valid
			return delegate.authorize(authorizeRequest);
		}

		// leave the stored client alone, as its refresh token might be the only
		// way to authorize: try with a copy that has no refresh token instead
		final var withoutRefreshToken = new OAuth2AuthorizedClient(stored.getClientRegistration(),
				stored.getPrincipalName(), stored.getAccessToken());
		// @formatter:off
		final OAuth2AuthorizeRequest retryRequest = OAuth2AuthorizeRequest
				.withAuthorizedClient(withoutRefreshToken)
				.principal(authorizeRequest.getPrincipal())
				.attributes(attrs -> attrs.putAll(authorizeRequest.getAttributes()))
				.build();
		// @formatter:on
		final OAuth2AuthorizedClient result = delegate.authorize(retryRequest);
		if ( result == null || result.getAccessToken().getTokenValue()
				.equals(stored.getAccessToken().getTokenValue()) ) {
			// same access token: the delegate did not authorize the client again
			return null;
		}
		return result;
	}

}
