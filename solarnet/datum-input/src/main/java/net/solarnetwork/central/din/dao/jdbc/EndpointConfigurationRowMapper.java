/* ==================================================================
 * EndpointConfigurationRowMapper.java - 21/02/2024 2:58:02 pm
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

package net.solarnetwork.central.din.dao.jdbc;

import static net.solarnetwork.dao.jdbc.CommonJdbcUtils.timestampInstant;
import static net.solarnetwork.dao.jdbc.CommonJdbcUtils.uuid;
import static net.solarnetwork.util.ObjectUtils.nonnull;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.RowMapper;
import net.solarnetwork.central.din.domain.EndpointConfiguration;

/**
 * Row mapper for {@link EndpointConfiguration} entities.
 *
 * <p>
 * The expected column order in the SQL results is:
 * </p>
 *
 * <ol>
 * <li>user_id (BIGINT)</li>
 * <li>id (LONG)</li>
 * <li>created (TIMESTAMP)</li>
 * <li>modified (TIMESTAMP)</li>
 * <li>enabled (BOOLEAN)</li>
 * <li>cname (TEXT)</li>
 * <li>node_id (BIGINT)</li>
 * <li>source_id (BIGINT)</li>
 * <li>xform_id (BIGINT)</li>
 * <li>pub_flux (BOOLEAN)</li>
 * <li>track_prev (BOOLEAN)</li>
 * <li>incl_res_body (BOOLEAN)</li>
 * <li>req_type (TEXT)</li>
 * <li>auth_token (TEXT)</li>
 * </ol>
 *
 * @author matt
 * @version 1.3
 */
public class EndpointConfigurationRowMapper implements RowMapper<EndpointConfiguration> {

	/** A default instance. */
	public static final RowMapper<EndpointConfiguration> INSTANCE = new EndpointConfigurationRowMapper();

	private final int columnOffset;

	/**
	 * Default constructor.
	 */
	public EndpointConfigurationRowMapper() {
		this(0);
	}

	/**
	 * Constructor.
	 *
	 * @param columnOffset
	 *        a column offset to apply
	 */
	public EndpointConfigurationRowMapper(int columnOffset) {
		this.columnOffset = columnOffset;
	}

	@Override
	public EndpointConfiguration mapRow(ResultSet rs, int rowNum) throws SQLException {
		int p = columnOffset;
		Long userId = nonnull(rs.getObject(++p, Long.class), "userId");
		UUID entityId = uuid(rs, ++p);
		Instant ts = timestampInstant(rs, ++p);
		Instant mod = timestampInstant(rs, ++p);
		boolean enabled = rs.getBoolean(++p);
		String name = nonnull(rs.getString(++p), "name");

		final var conf = new EndpointConfiguration(userId, entityId, ts, name);
		conf.setModified(mod);
		conf.setEnabled(enabled);
		conf.setNodeId(rs.getObject(++p, Long.class));
		conf.setSourceId(rs.getString(++p));
		conf.setTransformId(rs.getObject(++p, Long.class));
		conf.setPublishToSolarFlux(rs.getBoolean(++p));
		conf.setPreviousInputTracking(rs.getBoolean(++p));
		conf.setIncludeResponseBody(rs.getBoolean(++p));
		conf.setRequestContentType(rs.getString(++p));
		conf.setTokenId(rs.getString(++p));
		return conf;
	}

}
