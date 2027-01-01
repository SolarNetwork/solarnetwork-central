/* ==================================================================
 * ServerControlConfigurationInput.java - 8/08/2023 5:48:28 am
 *
 * Copyright 2023 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.dnp3.domain;

import static net.solarnetwork.central.domain.EntityConstants.SOURCE_ID_MAX_LENGTH;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.time.Instant;
import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.dnp3.domain.ControlType;
import net.solarnetwork.central.dnp3.domain.ServerControlConfiguration;
import net.solarnetwork.central.domain.UserLongIntegerCompositePK;

/**
 * DTO for DNP3 server control configuration.
 *
 * @author matt
 * @version 1.1
 */
@SuppressWarnings("MultipleNullnessAnnotations")
@Schema(name = "Dnp3ServerControlInput",
		description = "A server control to save: a DNP3 data point that clients can read, and operate.")
public class ServerControlConfigurationInput
		extends BaseServerDatumStreamConfigurationInput<ServerControlConfiguration, ControlType> {

	@SuppressWarnings("NullAway")
	@Override
	public ServerControlConfiguration toEntity(UserLongIntegerCompositePK id, Instant date) {
		ServerControlConfiguration conf = new ServerControlConfiguration(
				requireNonNullArgument(id, "id"), date, getNodeId(), getControlId(), getType());
		populateConfiguration(conf);
		return conf;
	}

	/**
	 * Get the source ID.
	 * <p>
	 * This is an alias for {@link #getControlId()}, and documented as that
	 * only.
	 * </p>
	 *
	 * @return the source ID
	 */
	@Schema(hidden = true)
	@Override
	public @Nullable String getSourceId() {
		return super.getSourceId();
	}

	/**
	 * Get the datum property name.
	 *
	 * @return the property
	 */
	@Schema(description = """
			The property of the datum that the value comes from. Without one it is `val`, or else `value`,
			or else the first status property of the datum.""",
			example = "val")
	@Override
	public @Nullable String getProperty() {
		return super.getProperty();
	}

	/**
	 * Get the control ID.
	 * <p>
	 * This is an alias for {@link #getSourceId()}.
	 * </p>
	 *
	 * @return the control ID
	 */
	@Schema(description = """
			The control to operate, which is also the source of the datum stream that the value comes
			from.""", example = "switch/1")
	@NotNull
	@NotBlank
	@Size(max = SOURCE_ID_MAX_LENGTH)
	public final @Nullable String getControlId() {
		return getSourceId();
	}

	/**
	 * Set the control ID.
	 * <p>
	 * This is an alias for {@link #setSourceId(String)}.
	 * </p>
	 *
	 * @param controlId
	 *        the control ID to set
	 */
	public final void setControlId(@Nullable String controlId) {
		setSourceId(controlId);
	}

}
