/* ==================================================================
 * SecurityTokenAuthenticationFilter.java - Nov 26, 2012 11:01:46 AM
 *
 * Copyright 2012 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.security.web;

import static net.solarnetwork.domain.SecurityPolicy.INVERTED_PATH_MATCH_PREFIX;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.io.IOException;
import java.time.Instant;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.server.PathContainer;
import org.springframework.http.server.RequestPath;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationDetailsSource;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.CredentialsExpiredException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.transaction.TransactionException;
import org.springframework.util.InvalidMimeTypeException;
import org.springframework.util.MimeType;
import org.springframework.util.PathMatcher;
import org.springframework.util.unit.DataSize;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import net.solarnetwork.central.security.SecurityToken;
import net.solarnetwork.central.security.web.config.SecurityTokenFilterSettings;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.web.jakarta.security.AuthenticationData;
import net.solarnetwork.web.jakarta.security.AuthenticationDataFactory;
import net.solarnetwork.web.jakarta.security.AuthenticationScheme;
import net.solarnetwork.web.jakarta.security.HttpSignatureSettings;
import net.solarnetwork.web.jakarta.security.SecurityHttpServletRequestWrapper;
import net.solarnetwork.web.jakarta.security.SecurityTokenAuthenticationEntryPoint;

/**
 * Authentication filter for "SolarNetworkWS" style authentication.
 *
 * <p>
 * This authentication method has been modeled after the Amazon Web Service
 * (<a href=
 * "http://docs.amazonwebservices.com/AmazonS3/latest/dev/S3_Authentication2.html">authentication
 * scheme used by the S3 service</a>). The auth token is fixed at
 * {@link #AUTH_TOKEN_LENGTH} characters. All query parameters (GET or POST) are
 * added to the request path in the message; parameters are sorted
 * lexicographically and then their keys and <em>first</em> value is appended to
 * the path following a {@code ?} character and separated by a {@code &}
 * character.
 * </p>
 *
 * <p>
 * After validating the request authorization, this filter will authenticate the
 * user with Spring Security.
 * </p>
 *
 * @author matt
 * @version 1.17
 */
public class SecurityTokenAuthenticationFilter extends OncePerRequestFilter implements Filter {

	/** The fixed length of the auth token. */
	public static final int AUTH_TOKEN_LENGTH = 20;

	/**
	 * The default value for the {@code maxRequestBodySize} property.
	 *
	 * @since 1.3
	 */
	public static final int DEFAULT_MAX_REQUEST_BODY_SIZE = 65535;

	private final UserDetailsService userDetailsService;
	private final SecurityTokenAuthenticationEntryPoint authenticationEntryPoint;
	private final @Nullable PathMatcher pathMatcher;
	private final @Nullable String pathMatcherPrefixStrip;
	private final SecurityTokenFilterSettings settings;
	private final AuthenticationDetailsSource<HttpServletRequest, ?> authenticationDetailsSource;

	private final Logger log = LoggerFactory.getLogger(getClass());

	/**
	 * Construct with a {@link PathMatcher}.
	 *
	 * @param userDetailsService
	 *        the user details service
	 * @param authenticationEntryPoint
	 *        the authentication entry point
	 * @param authenticationDetailsSource
	 *        the authentication details source, or {@code null} to use a
	 *        default {@link WebAuthenticationDetailsSource}
	 * @param pathMatcher
	 *        the matcher to use, or {@code null} if not supported
	 * @param pathMatcherPrefixStrip
	 *        a path prefix to strip from the decoded request path within the
	 *        application (the request URI with any
	 *        {@link HttpServletRequest#getContextPath()} removed), before
	 *        comparing paths, or {@code null} to not strip any prefix
	 * @param settings
	 *        the settings, or {@code null} to create a default instance
	 * @throws IllegalArgumentException
	 *         if {@code userDetailsService} or {@code authenticationEntryPoint}
	 *         is {@code null}
	 * @since 1.13
	 */
	public SecurityTokenAuthenticationFilter(UserDetailsService userDetailsService,
			SecurityTokenAuthenticationEntryPoint authenticationEntryPoint,
			AuthenticationDetailsSource<HttpServletRequest, ?> authenticationDetailsSource,
			@Nullable PathMatcher pathMatcher, @Nullable String pathMatcherPrefixStrip,
			@Nullable SecurityTokenFilterSettings settings) {
		super();
		this.userDetailsService = requireNonNullArgument(userDetailsService, "userDetailsService");
		this.authenticationEntryPoint = requireNonNullArgument(authenticationEntryPoint,
				"authenticationEntryPoint");
		this.authenticationDetailsSource = (authenticationDetailsSource != null
				? authenticationDetailsSource
				: new WebAuthenticationDetailsSource());
		this.pathMatcher = pathMatcher;
		this.pathMatcherPrefixStrip = pathMatcherPrefixStrip;
		this.settings = (settings != null ? settings : new SecurityTokenFilterSettings());
	}

	@Override
	protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
			throws ServletException, IOException {
		SecurityHttpServletRequestWrapper request = new SecurityHttpServletRequestWrapper(req,
				(int) settings.getMaxRequestBodySize().toBytes(), true,
				(int) settings.getMinimumCompressLength().toBytes(),
				settings.getCompressibleContentTypePattern(),
				(int) settings.getMinimumSpoolLength().toBytes(), settings.getSpoolDirectory());

		AuthenticationData data;
		try {
			// for multipart requests, force the InputStream to be resolved now so the parameters
			// are not parsed by the servlet container; that only matters when there is
			// authorization data to verify, so the content is not read otherwise
			if ( req.getContentType() != null
					&& MediaType.MULTIPART_FORM_DATA
							.isCompatibleWith(MimeType.valueOf(req.getContentType()))
					&& isSupportedAuthenticationScheme(req, settings.getHttpSignatures()) ) {
				request.getContentSHA256();
			}

			data = AuthenticationDataFactory.authenticationDataForAuthorizationHeader(request,
					settings.getHttpSignatures());
		} catch ( net.solarnetwork.web.jakarta.security.SecurityException e ) {
			deny(request, res, new MaxUploadSizeExceededException(
					(int) settings.getMaxRequestBodySize().toBytes(), e));
			return;
		} catch ( SecurityException | InvalidMimeTypeException e ) {
			deny(request, res, e);
			return;
		} catch ( AuthenticationException e ) {
			fail(request, res, e);
			return;
		}

		if ( data == null ) {
			log.trace("Missing Authorization header or unsupported scheme");
			chain.doFilter(request, res);
			return;
		}

		final UserDetails user;
		try {
			user = userDetailsService.loadUserByUsername(data.getAuthTokenId());
		} catch ( AuthenticationException e ) {
			log.debug("Auth token [{}] exception: {}", data.getAuthTokenId(), e.getMessage());
			fail(request, res, new BadCredentialsException("Bad credentials"));
			return;
		} catch ( DataAccessException | TransactionException e ) {
			log.debug("Auth token [{}] transient DAO exception: {}", data.getAuthTokenId(),
					e.getMessage());
			failDao(request, res, e);
			return;
		} catch ( Exception e ) {
			log.debug("Auth token [{}] exception: {}", data.getAuthTokenId(), e.getMessage());
			fail(request, res, new AuthenticationServiceException("Unable to verify credentials", e));
			return;
		}

		if ( !data.verifySignature(user.getPassword() != null ? user.getPassword() : "") ) {
			log.debug("Computed signature does not match received value [{}]",
					data.getSignatureDigest());
			fail(request, res, new BadCredentialsException("Bad credentials"));
			return;
		}

		if ( !data.isDateValid(settings.getMaxDateSkew()) ) {
			log.debug("Request date [{}] diff too large: {}", data.getDate(), data.getDateSkew());
			fail(request, res, new BadCredentialsException("Date skew too large"));
			return;
		}

		if ( user instanceof SecurityToken token ) {
			SecurityPolicy policy = token.getPolicy();
			if ( policy != null && !policy.isValidAt(Instant.now()) ) {
				fail(request, res, new CredentialsExpiredException("Expired token"));
				return;
			}
			if ( !isValidApiPath(request, policy) ) {
				fail(request, res, new BadCredentialsException("Access denied"));
				return;
			}
		}

		log.debug("Authentication success for user: [{}]", user.getUsername());

		SecurityContextHolder.getContext()
				.setAuthentication(createSuccessfulAuthentication(request, user));

		chain.doFilter(request, res);
	}

	/**
	 * Test if a request presents credentials in a supported authentication
	 * scheme.
	 *
	 * @param request
	 *        the request
	 * @param httpSignatureSettings
	 *        the RFC 9421 profile settings
	 * @return {@code true} if the request uses a supported scheme
	 */
	private static boolean isSupportedAuthenticationScheme(HttpServletRequest request,
			HttpSignatureSettings httpSignatureSettings) {
		return isAuthorizationHeaderScheme(request) || (httpSignatureSettings.isEnabled()
				&& AuthenticationDataFactory.isHttpSignatureRequest(request));
	}

	/**
	 * Test if a request presents credentials in an authentication scheme that
	 * uses the {@literal Authorization} HTTP header.
	 *
	 * <p>
	 * Such a scheme takes precedence over an HTTP message signature.
	 * </p>
	 *
	 * @param request
	 *        the request
	 * @return {@code true} if the request has an {@literal Authorization}
	 *         header for a supported scheme
	 * @since 1.17
	 */
	static boolean isAuthorizationHeaderScheme(HttpServletRequest request) {
		final String header = request.getHeader(HttpHeaders.AUTHORIZATION);
		if ( header != null ) {
			for ( AuthenticationScheme scheme : AuthenticationScheme.values() ) {
				if ( scheme.matchingHeaderData(header) != null ) {
					return true;
				}
			}
		}
		return false;
	}

	private boolean isValidApiPath(final HttpServletRequest request,
			final @Nullable SecurityPolicy policy) {
		Set<String> apiPaths = (policy != null ? policy.getApiPaths() : null);
		if ( apiPaths == null || apiPaths.isEmpty() ) {
			return true;
		} else if ( request == null ) {
			return false;
		}
		String path = decodedPathWithinApplication(request);
		if ( path == null ) {
			return false;
		}
		if ( pathMatcherPrefixStrip != null && !pathMatcherPrefixStrip.isEmpty()
				&& path.startsWith(pathMatcherPrefixStrip) ) {
			path = path.substring(pathMatcherPrefixStrip.length());
		}
		for ( String allowedPath : apiPaths ) {
			if ( allowedPath == null || allowedPath.isEmpty() ) {
				continue;
			}
			final boolean inverted;
			if ( allowedPath.startsWith(INVERTED_PATH_MATCH_PREFIX) ) {
				inverted = true;
				allowedPath = allowedPath.substring(INVERTED_PATH_MATCH_PREFIX.length());
			} else {
				inverted = false;
			}
			boolean match;
			if ( pathMatcher != null ) {
				match = pathMatcher.match(allowedPath, path);
			} else {
				match = allowedPath.equals(path);
			}
			if ( inverted ) {
				match = !match;
			}
			if ( match ) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Get the decoded request path within the application.
	 *
	 * <p>
	 * The request URI is parsed the same way Spring MVC parses it for request
	 * mapping: each path segment is percent-decoded as UTF-8 and has any path
	 * parameters removed. API path policies are thus evaluated against the same
	 * path that is used to route the request, so percent-encoding cannot be
	 * used to avoid matching a policy pattern.
	 * </p>
	 *
	 * @param request
	 *        the request
	 * @return the decoded path, or {@code null} if the path cannot be decoded
	 *         unambiguously
	 */
	private static @Nullable String decodedPathWithinApplication(HttpServletRequest request) {
		final String uri = request.getRequestURI();
		if ( uri == null ) {
			return null;
		}
		try {
			final RequestPath requestPath = RequestPath.parse(uri, request.getContextPath());
			final StringBuilder buf = new StringBuilder(uri.length());
			for ( PathContainer.Element e : requestPath.pathWithinApplication().elements() ) {
				if ( e instanceof PathContainer.PathSegment segment ) {
					final String value = segment.valueToMatch();
					if ( value.indexOf('/') >= 0 ) {
						// an encoded path separator makes the decoded path ambiguous
						return null;
					}
					buf.append(value);
				} else {
					buf.append(e.value());
				}
			}
			return buf.toString();
		} catch ( IllegalArgumentException e ) {
			// invalid percent-encoding, or the context path does not prefix the URI
			return null;
		}
	}

	private Authentication createSuccessfulAuthentication(HttpServletRequest request, UserDetails user) {
		UsernamePasswordAuthenticationToken authRequest = new UsernamePasswordAuthenticationToken(user,
				user.getPassword(), user.getAuthorities());
		authRequest.eraseCredentials();
		authRequest.setDetails(authenticationDetailsSource.buildDetails(request));
		return authRequest;
	}

	private void fail(SecurityHttpServletRequestWrapper request, HttpServletResponse response,
			AuthenticationException failed) throws IOException, ServletException {
		SecurityContextHolder.getContext().setAuthentication(null);
		request.deleteCachedContent();
		authenticationEntryPoint.commence(request, response, failed);
	}

	private void deny(SecurityHttpServletRequestWrapper request, HttpServletResponse response,
			Exception e) throws IOException, ServletException {
		SecurityContextHolder.getContext().setAuthentication(null);
		request.deleteCachedContent();
		String msg = e.getMessage();
		if ( msg == null ) {
			msg = "Access denied.";
		}
		authenticationEntryPoint.handle(request, response, new AccessDeniedException(msg, e));
	}

	private void failDao(SecurityHttpServletRequestWrapper request, HttpServletResponse response,
			Exception failed) throws IOException, ServletException {
		SecurityContextHolder.getContext().setAuthentication(null);
		request.deleteCachedContent();
		authenticationEntryPoint.handleTransientResourceException(request, response, failed);
	}

	/**
	 * Get the user details service.
	 *
	 * <p>
	 * The service must return users with valid SolarNetwork usernames (email
	 * addresses) and plain-text authorization token secret passwords via
	 * {@link UserDetails#getUsername()} and {@link UserDetails#getPassword()}.
	 * </p>
	 *
	 * @return the service
	 * @since 1.9
	 */
	public final UserDetailsService getUserDetailsService() {
		return userDetailsService;
	}

	/**
	 * Set the maximum amount of difference in the supplied HTTP {@code Date}
	 * (or {@code X-SN-Date}) header value with the current time as reported by
	 * the system.
	 *
	 * <p>
	 * If this difference is exceeded, authorization fails.
	 * </p>
	 *
	 * @param maxDateSkew
	 *        the maximum allowed date skew
	 */
	public final void setMaxDateSkew(long maxDateSkew) {
		this.settings.setMaxDateSkew(maxDateSkew);
	}

	/**
	 * Set the maximum allowed request body size.
	 *
	 * @param maxRequestBodySize
	 *        the maximum request body size allowed
	 * @since 1.3
	 */
	public final void setMaxRequestBodySize(int maxRequestBodySize) {
		this.settings.setMaxRequestBodySize(DataSize.ofBytes(maxRequestBodySize));
	}

	/**
	 * Get the filter settings.
	 *
	 * @return the settings, never {@code null}
	 * @since 1.7
	 */
	public final SecurityTokenFilterSettings getSettings() {
		return settings;
	}

}
