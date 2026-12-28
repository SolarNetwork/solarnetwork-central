/* ==================================================================
 * UserFluxAggregatePublishConfigurationInput.java - 25/06/2024 8:09:06 am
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

package net.solarnetwork.central.user.datum.flux.domain;

import static net.solarnetwork.central.domain.EntityConstants.SOURCE_ID_MAX_LENGTH;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.time.Instant;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.util.StringUtils;

/**
 * DTO for user SolarFlux aggregate publish configuration.
 *
 * <p>
 * The node and source IDs are held as lists, so that their elements can be
 * validated: a constraint on an array's element type also applies to the field
 * itself.
 * </p>
 * 
 * @author matt
 * @version 1.2
 */
@Schema(name = "FluxAggregatePublishSettingsInput", description = """
		SolarFlux aggregate datum publish settings for some nodes and sources. All the properties are
		saved: omitted lists apply the settings to all nodes or all sources, and omitted flags are
		saved as `false`.""")
public class UserFluxAggregatePublishConfigurationInput {

	@Schema(description = """
			The IDs of the nodes to apply the settings to. Omit for all the account's nodes. Saved
			in ascending order.""", example = "[1, 2]")
	private @Nullable List<@NotNull Long> nodeIds;

	@Schema(description = """
			The source IDs to apply the settings to, which must match a datum stream's source ID
			exactly. Omit for all sources. Saved in ascending order.""",
			example = "[\"/meter/1\", \"/meter/2\"]")
	private @Nullable List<@NotBlank @Size(max = SOURCE_ID_MAX_LENGTH) String> sourceIds;

	@Schema(description = "`true` to publish the aggregate datum of matching streams to SolarFlux.")
	private boolean publish;

	@Schema(description = """
			`true` to publish with the MQTT _retain_ flag set, so SolarFlux keeps the last message
			of each topic and sends it to a client as soon as the client subscribes to that topic.
			When `false`, a client receives only the messages published after it subscribes.""")
	private boolean retain;

	/**
	 * Constructor.
	 */
	public UserFluxAggregatePublishConfigurationInput() {
		super();
	}

	/**
	 * Create an entity from the input properties and a given primary key.
	 *
	 * @param id
	 *        the primary key to use
	 * @param date
	 *        the creation date to use
	 * @return the new entity
	 */
	public UserFluxAggregatePublishConfiguration toEntity(UserLongCompositePK id, Instant date) {
		UserFluxAggregatePublishConfiguration conf = new UserFluxAggregatePublishConfiguration(id, date);
		populateConfiguration(conf);
		return conf;
	}

	/**
	 * Populate input properties onto a configuration instance.
	 *
	 * @param conf
	 *        the configuration to populate
	 */
	private void populateConfiguration(UserFluxAggregatePublishConfiguration conf) {
		requireNonNullArgument(conf, "conf");
		conf.setModified(conf.getCreated());
		conf.setEnabled(true);
		if ( nodeIds != null && !nodeIds.isEmpty() ) {
			Long[] sorted = nodeIds.toArray(Long[]::new);
			Arrays.sort(sorted);
			conf.setNodeIds(sorted);
		}
		if ( sourceIds != null && !sourceIds.isEmpty() ) {
			String[] sorted = sourceIds.toArray(String[]::new);
			Arrays.sort(sorted);
			conf.setSourceIds(sorted);
		}
		conf.setPublish(publish);
		conf.setRetain(retain);
	}

	/**
	 * Get the node IDs.
	 * 
	 * @return the node IDs, or {@code null} for any node
	 */
	public final Long @Nullable [] getNodeIds() {
		return (nodeIds != null ? nodeIds.toArray(Long[]::new) : null);
	}

	/**
	 * Set the node IDs.
	 * 
	 * @param nodeIds
	 *        the node IDs to set
	 */
	public final void setNodeIds(Long @Nullable [] nodeIds) {
		this.nodeIds = (nodeIds != null ? Arrays.asList(nodeIds) : null);
	}

	/**
	 * Get the source IDs.
	 * 
	 * <p>
	 * Source IDs must match a datum stream's source ID exactly: patterns are
	 * not supported.
	 * </p>
	 * 
	 * @return the source IDs
	 */
	public final String @Nullable [] getSourceIds() {
		return (sourceIds != null ? sourceIds.toArray(String[]::new) : null);
	}

	/**
	 * Set the source IDs.
	 * 
	 * @param sourceIds
	 *        the source IDs to set
	 */
	public final void setSourceIds(String @Nullable [] sourceIds) {
		this.sourceIds = (sourceIds != null ? Arrays.asList(sourceIds) : null);
	}

	/**
	 * Get the publish mode.
	 * 
	 * @return {@code true} to publish messages for matching datum streams
	 */
	public final boolean isPublish() {
		return publish;
	}

	/**
	 * Set the publish mode.
	 * 
	 * @param publish
	 *        {@code true} to publish messages for matching datum streams
	 */
	public final void setPublish(boolean publish) {
		this.publish = publish;
	}

	/**
	 * Get the message retain flag to use.
	 * 
	 * @return {@code true} to set the retain flag on published messages
	 */
	public final boolean isRetain() {
		return retain;
	}

	/**
	 * Set the message retain flag to use.
	 * 
	 * @param retain
	 *        {@code true} to set the retain flag on published messages
	 */
	public final void setRetain(boolean retain) {
		this.retain = retain;
	}

	/**
	 * Get the node IDs as a comma-delimited string.
	 *
	 * @return the delimited string
	 */
	@Schema(hidden = true)
	public final @Nullable String getNodeIdsValue() {
		return StringUtils.commaDelimitedStringFromCollection(nodeIds != null ? nodeIds : List.of());
	}

	/**
	 * Set the node IDs set as a comma-delimited string.
	 *
	 * @param value
	 *        the comma-delimited string of node IDs to set
	 */
	public final void setNodeIdsValue(@Nullable String value) {
		Set<String> vals = StringUtils.commaDelimitedStringToSet(value);
		Set<Long> nums = null;
		if ( vals != null ) {
			nums = new LinkedHashSet<>(vals.size());
			for ( String val : vals ) {
				try {
					nums.add(Long.valueOf(val));
				} catch ( IllegalArgumentException e ) {
					// ignore and continue
				}
			}
			if ( nums.isEmpty() ) {
				nums = null;
			}
		}
		setNodeIds(nums != null ? nums.toArray(Long[]::new) : null);
	}

	/**
	 * Get the source IDs as a comma-delimited string.
	 *
	 * @return the delimited string
	 */
	@Schema(hidden = true)
	public final @Nullable String getSourceIdsValue() {
		return StringUtils.commaDelimitedStringFromCollection(sourceIds != null ? sourceIds : List.of());
	}

	/**
	 * Set the source IDs set as a comma-delimited string.
	 *
	 * @param value
	 *        the comma-delimited string of source IDs to set
	 */
	public final void setSourceIdsValue(@Nullable String value) {
		Set<String> vals = StringUtils.commaDelimitedStringToSet(value);
		setSourceIds(vals != null ? vals.toArray(String[]::new) : null);
	}

}
