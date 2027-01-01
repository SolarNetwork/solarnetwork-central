/* ==================================================================
 * ExternalSystemClientRegistrationRepository.java - 28/08/2022 7:41:14 am
 *
 * Copyright 2022 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.oscp.http;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import static org.apache.commons.codec.digest.DigestUtils.sha256Hex;
import java.util.Map;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import net.solarnetwork.central.biz.SecretsBiz;
import net.solarnetwork.central.oscp.dao.ExternalSystemSupportDao;
import net.solarnetwork.central.oscp.domain.AuthRoleInfo;
import net.solarnetwork.central.oscp.domain.ExternalSystemConfiguration;
import net.solarnetwork.central.oscp.domain.ExternalSystemServiceProperties;
import net.solarnetwork.central.oscp.domain.OAuthClientSettings;
import net.solarnetwork.central.oscp.util.AuthRoleSecretKeyFormatter;

/**
 * Repository of OAuth client registrations based on external system
 * configuration.
 *
 * <p>
 * The {@code registrationId} passed to {@link #findByRegistrationId(String)}
 * must be in the form as returned by
 * {@link #registrationId(ExternalSystemConfiguration)}. It changes with the
 * URLs of a system, so that anything saved by registration ID, such as the
 * secret or an access token, is not used for other servers than it was given
 * for.
 * </p>
 *
 * @author matt
 * @version 1.2
 */
public class ExternalSystemClientRegistrationRepository implements ClientRegistrationRepository {

	private static final char URLS_DELIMITER = '@';
	private static final int URLS_DIGEST_LENGTH = 32;

	private final ExternalSystemSupportDao systemSupportDao;
	private @Nullable Function<AuthRoleInfo, String> secretsKeyFormatter;
	private @Nullable SecretsBiz secretsBiz;

	/**
	 * Constructor.
	 *
	 * @param systemSupportDao
	 *        the system support DAO
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public ExternalSystemClientRegistrationRepository(ExternalSystemSupportDao systemSupportDao) {
		super();
		this.systemSupportDao = requireNonNullArgument(systemSupportDao, "systemSupportDao");
	}

	/**
	 * Get the client registration ID of a system.
	 *
	 * @param conf
	 *        the configuration of the system
	 * @return the ID, which is unique to the system and its URLs
	 * @since 1.2
	 */
	public static String registrationId(ExternalSystemConfiguration conf) {
		final OAuthClientSettings settings = conf.oauthClientSettings();
		final String urls = "%s\n%s".formatted(conf.getBaseUrl(),
				settings != null ? settings.tokenUrl() : null);
		return conf.getAuthRole().asIdentifier() + URLS_DELIMITER
				+ sha256Hex(urls).substring(0, URLS_DIGEST_LENGTH);
	}

	@Override
	public @Nullable ClientRegistration findByRegistrationId(String registrationId) {
		final int urlsIndex = registrationId.lastIndexOf(URLS_DELIMITER);
		if ( urlsIndex < 0 ) {
			throw new IllegalArgumentException("Invalid registration ID [%s]".formatted(registrationId));
		}
		AuthRoleInfo role = AuthRoleInfo.forIdentifier(registrationId.substring(0, urlsIndex));
		ExternalSystemConfiguration conf = systemSupportDao.externalSystemConfiguration(role.role(),
				role.id());
		if ( conf == null ) {
			throw new EmptyResultDataAccessException(
					"Configuration for %s %s not found.".formatted(role.role(), role.id().ident()), 1);
		}
		OAuthClientSettings settings = conf.oauthClientSettings();
		if ( settings == null ) {
			throw new IllegalArgumentException("%s %s configuration does not support OAuth."
					.formatted(role.role(), role.id().ident()));
		}
		if ( !registrationId.equals(registrationId(conf)) ) {
			throw new IllegalStateException(
					"The URLs of %s %s have changed.".formatted(role.role(), role.id().ident()));
		}
		String secret = settings.clientSecret();
		if ( secret == null && secretsBiz != null && secretsKeyFormatter != null ) {
			String secretKey = secretsKeyFormatter.apply(role);
			Map<String, Object> data = secretsBiz.getSecretMap(secretKey);
			if ( data != null ) {
				Object v = data.get(ExternalSystemServiceProperties.OAUTH_CLIENT_SECRET);
				if ( v != null ) {
					secret = v.toString();
				}
			}
		}
		if ( secret == null ) {
			throw new IllegalStateException(
					"%s %s configured to use OAuth but does not have client secret available."
							.formatted(role.role(), role.id().ident()));
		}
		// @formatter:off
		return ClientRegistration.withRegistrationId(registrationId)
				.tokenUri(settings.tokenUrl())
				.clientId(settings.clientId())
				.clientSecret(secret)
				.authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
				.build();
		// @formatter:on
	}

	/**
	 * Set the secrets service.
	 *
	 * <p>
	 * The service must not cache secrets, because otherwise a former secret
	 * could be sent to a new URL. Client registrations can be cached.
	 * </p>
	 *
	 * <p>
	 * If {@link #setSecretsKeyFormatter(Function)} has not been called when
	 * this method is called, a default
	 * {@link AuthRoleSecretKeyFormatter#INSTANCE} will be configured.
	 * </p>
	 *
	 * @param secretsBiz
	 *        the service to set
	 */
	public final void setSecretsBiz(@Nullable SecretsBiz secretsBiz) {
		this.secretsBiz = secretsBiz;
		if ( secretsBiz != null && secretsKeyFormatter == null ) {
			setSecretsKeyFormatter(AuthRoleSecretKeyFormatter.INSTANCE);
		}
	}

	/**
	 * Set a formatter for secret key values.
	 *
	 * <p>
	 * This must be configured if {@link #setSecretsBiz(SecretsBiz)} is
	 * configured.
	 * </p>
	 *
	 * @param secretsKeyFormatter
	 *        the formatter to use
	 */
	public final void setSecretsKeyFormatter(
			@Nullable Function<AuthRoleInfo, String> secretsKeyFormatter) {
		this.secretsKeyFormatter = secretsKeyFormatter;
	}

}
