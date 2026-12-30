/* ==================================================================
 * CredentialConfigurationInput.java - 25/02/2024 7:34:30 am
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

package net.solarnetwork.central.user.inin.domain;

import static net.solarnetwork.central.support.DateTimeUtils.parseTimestamp;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.time.Instant;
import java.time.ZoneOffset;
import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.domain.Secret;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.validation.ValidTimestamp;
import net.solarnetwork.central.inin.domain.CredentialConfiguration;

/**
 * DTO for instruction input credential configuration.
 *
 * @author matt
 * @version 1.1
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(name = "InstructionInputCredentialInput", description = """
		Credentials to post messages to endpoints with: a username and password, or an OAuth
		client.""")
public class CredentialConfigurationInput
		extends BaseInstructionInputConfigurationInput<CredentialConfiguration, UserLongCompositePK> {

	@Schema(description = """
			The username, which must be unique within the account. With `oauth`, the URL of the
			issuer followed by the ID of the client, in the form `{issuerUrl}/{clientId}`, which must
			be unique within SolarNetwork.""", example = "my-system")
	@NotNull
	@NotBlank
	@Size(max = 256)
	private @Nullable String username;

	@Schema(description = """
			The password, which can not be only white space. Without `oauth`, a credential must have
			one. If it is left out of an update, or empty, the saved password is kept. With `oauth` it
			is not used, and any saved password is removed.""", format = "password",
			example = "Secret.123")
	@Size(max = 64)
	@Pattern(regexp = "^(\\s*\\S[\\s\\S]*)?$")
	@Secret
	private @Nullable String password;

	@Schema(description = """
			A date from which the credential is refused, such as `2027-12-31 10:30:00Z`,
			`2027-12-31T10:30:00Z`, or `2027-12-31`. Without a time zone or offset, such as `Z`, the
			date is in the UTC time zone. A date without a time is midnight. If left out, or empty,
			the credential does not expire.""", example = "2027-12-31 00:00:00Z")
	@ValidTimestamp
	private @Nullable String expires;

	@Schema(description = """
			`true` to authorize posts with OAuth client credentials, instead of a password.""",
			defaultValue = "false")
	private boolean oauth;

	/**
	 * Constructor.
	 */
	public CredentialConfigurationInput() {
		super();
	}

	@SuppressWarnings("NullAway")
	@Override
	public CredentialConfiguration toEntity(UserLongCompositePK id, Instant date) {
		CredentialConfiguration conf = new CredentialConfiguration(requireNonNullArgument(id, "id"),
				date, username);
		populateConfiguration(conf);
		return conf;
	}

	@SuppressWarnings("NullAway")
	@Override
	protected void populateConfiguration(CredentialConfiguration conf) {
		super.populateConfiguration(conf);
		conf.setUsername(username);
		conf.setPassword(password);
		if ( expires != null && !expires.isBlank() ) {
			Instant ts = parseTimestamp(expires, ZoneOffset.UTC);
			if ( ts == null ) {
				throw new IllegalArgumentException("Invalid expiration date format.");
			}
			conf.setExpires(ts);
		}
		conf.setOauth(oauth);
	}

	/**
	 * Get the username.
	 *
	 * @return the username
	 */
	public final @Nullable String getUsername() {
		return username;
	}

	/**
	 * Set the username.
	 *
	 * @param username
	 *        the username to set
	 */
	public final void setUsername(@Nullable String username) {
		this.username = username;
	}

	/**
	 * Get the password.
	 *
	 * @return the password
	 */
	public final @Nullable String getPassword() {
		return password;
	}

	/**
	 * Set the password.
	 *
	 * @param password
	 *        the password to set, or {@code null} to keep the existing password
	 *        of a credential; an empty value will be normalized to {@code null}
	 */
	public final void setPassword(@Nullable String password) {
		this.password = (password != null && password.isEmpty() ? null : password);
	}

	/**
	 * Get the expiration date.
	 *
	 * @return the expiration date, as a timestamp string
	 */
	public final @Nullable String getExpires() {
		return expires;
	}

	/**
	 * Set the expiration date.
	 *
	 * @param expires
	 *        the expiration date to set, in a form that
	 *        {@link net.solarnetwork.central.support.DateTimeUtils#parseTimestamp(String, java.time.ZoneId)}
	 *        supports; UTC is used if there is no time zone
	 */
	public final void setExpires(@Nullable String expires) {
		this.expires = expires;
	}

	/**
	 * Get the OAuth mode.
	 *
	 * @return {@literal true} if the {@code username} represents an OAuth
	 *         client credentials issuer URL
	 */
	public final boolean isOauth() {
		return oauth;
	}

	/**
	 * Set the OAuth mode.
	 *
	 * @param oauth
	 *        {@literal true} if the {@code username} represents an OAuth client
	 *        credentials issuer URL
	 */
	public final void setOauth(boolean oauth) {
		this.oauth = oauth;
	}

}
