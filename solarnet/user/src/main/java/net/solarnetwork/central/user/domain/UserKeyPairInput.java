/* ==================================================================
 * UserKeyPairInput.java - 22/03/2025 8:41:25 am
 * 
 * Copyright 2025 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.domain;

import org.jspecify.annotations.Nullable;
import jakarta.validation.constraints.NotBlank;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.domain.Secret;

/**
 * DTO for user key pair entity.
 * 
 * @author matt
 * @version 1.2
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(description = "A key pair to save.")
public class UserKeyPairInput {

	@Schema(description = """
			A name for the key pair, unique within the account. Saving a key pair with the name of
			an existing one replaces it: secrets saved with a different key can then no longer be
			decrypted.""", example = "c2c/i9n")
	@NotBlank
	@Size(max = 64)
	private @Nullable String key;

	@Schema(description = """
			The RSA private key, PEM-encoded and unencrypted, in PKCS#1 (`BEGIN RSA PRIVATE KEY`)
			or PKCS#8 (`BEGIN PRIVATE KEY`) form, as the `openssl genrsa 2048` command prints
			it.""", example = """
			-----BEGIN PRIVATE KEY-----
			MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQC...
			-----END PRIVATE KEY-----""")
	@NotBlank
	@Size(max = 16384)
	@Secret
	private @Nullable String keyPem;

	@Schema(description = """
			A password to encrypt the key pair with. SolarNetwork stores only a digest of it, in
			its secret store.""", format = "password", example = "Secret.123")
	@NotBlank
	@Size(max = 64)
	@Secret
	private @Nullable String password;

	/**
	 * Constructor.
	 */
	public UserKeyPairInput() {
		super();
	}

	/**
	 * Get the key name.
	 * 
	 * @return the key name
	 */
	public @Nullable String getKey() {
		return key;
	}

	/**
	 * Set the key name.
	 * 
	 * @param key
	 *        the key name to set
	 */
	public void setKey(@Nullable String key) {
		this.key = key;
	}

	/**
	 * Get the key data.
	 * 
	 * @return the key data as a PEM encoded string
	 */
	public @Nullable String getKeyPem() {
		return keyPem;
	}

	/**
	 * Set the key data as a PEM encoded string.
	 * 
	 * @param keyPem
	 *        the key data to set
	 */
	public void setKeyPem(@Nullable String keyPem) {
		this.keyPem = keyPem;
	}

	/**
	 * Get the password.
	 * 
	 * @return the password
	 */
	public @Nullable String getPassword() {
		return password;
	}

	/**
	 * Set the password.
	 * 
	 * @param password
	 *        the password to set
	 */
	public void setPassword(@Nullable String password) {
		this.password = password;
	}

}
