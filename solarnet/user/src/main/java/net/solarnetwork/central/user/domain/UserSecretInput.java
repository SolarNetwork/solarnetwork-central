/* ==================================================================
 * UserSecretInput.java - 22/03/2025 8:41:25 am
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

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HexFormat;
import org.jspecify.annotations.Nullable;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.domain.Secret;

/**
 * DTO for user secret entity.
 * 
 * @author matt
 * @version 1.2
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(description = """
		A secret to save. Give its value, at most 4096 bytes, in one of the `secretValue`,
		`secretBase64` or `secretHex` properties.""")
@JsonPropertyOrder({ "topic", "key", "secretValue", "secretBase64", "secretHex" })
public class UserSecretInput {

	@Schema(description = """
			A name for the secret, unique within its topic. Saving a secret with the topic and name
			of an existing one replaces it.""", example = "my-service-password")
	@NotBlank
	@Size(max = 64)
	private @Nullable String key;

	@Schema(description = """
			The `key` of the key pair to encrypt the secret with. The key pair must already
			exist.""", example = "c2c/i9n")
	@NotBlank
	@Size(max = 64)
	private @Nullable String topic;

	@Schema(hidden = true)
	@NotEmpty
	@Size(max = 4096)
	@Secret
	private byte @Nullable [] secret;

	/**
	 * Constructor.
	 */
	public UserSecretInput() {
		super();
	}

	/**
	 * Get the key name.
	 * 
	 * @return the key name
	 */
	public final @Nullable String getKey() {
		return key;
	}

	/**
	 * Set the key name.
	 * 
	 * @param key
	 *        the key name to set
	 */
	public final void setKey(@Nullable String key) {
		this.key = key;
	}

	/**
	 * Get the topic.
	 * 
	 * @return the topic
	 */
	public final @Nullable String getTopic() {
		return topic;
	}

	/**
	 * Set the topic.
	 * 
	 * @param topic
	 *        the topic to set
	 */
	public final void setTopic(@Nullable String topic) {
		this.topic = topic;
	}

	/**
	 * Get the secret.
	 * 
	 * @return the secret
	 */
	public final byte @Nullable [] getSecret() {
		return secret;
	}

	/**
	 * Set the secret.
	 * 
	 * @param secret
	 *        the secret to set
	 */
	public final void setSecret(byte @Nullable [] secret) {
		this.secret = secret;
	}

	/**
	 * Set the secret as a string value.
	 * 
	 * <p>
	 * The secret will be encoded as UTF-8 bytes.
	 * </p>
	 * 
	 * @param value
	 *        the secret value
	 */
	@Schema(description = "The secret as text, encoded as UTF-8.", example = "foobar")
	public final void setSecretValue(@Nullable String value) {
		secret = (value != null ? value.getBytes(StandardCharsets.UTF_8) : null);
	}

	/**
	 * Set the secret as a Base64-encoded value.
	 * 
	 * @param value
	 *        the secret value
	 */
	@Schema(description = "The secret as Base64-encoded bytes.", example = "Zm9vYmFy")
	public final void setSecretBase64(@Nullable String value) {
		secret = (value != null ? Base64.getDecoder().decode(value) : null);
	}

	/**
	 * Set the secret as a hex-encoded value.
	 * 
	 * @param value
	 *        the secret value
	 */
	@Schema(description = "The secret as hex-encoded bytes.", example = "666f6f626172")
	public final void setSecretHex(@Nullable String value) {
		secret = (value != null ? HexFormat.of().parseHex(value) : null);
	}

}
