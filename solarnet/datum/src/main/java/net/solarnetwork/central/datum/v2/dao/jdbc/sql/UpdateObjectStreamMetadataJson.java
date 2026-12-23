/* ==================================================================
 * UpdateObjectStreamMetadataJson.java - 27/11/2020 4:48:50 pm
 *
 * Copyright 2020 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.datum.v2.dao.jdbc.sql;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.core.SqlProvider;
import net.solarnetwork.central.datum.v2.dao.ObjectMetadataCriteria;
import net.solarnetwork.domain.datum.ObjectDatumKind;

/**
 * Update the JSON value of a datum metadata stream.
 *
 * <p>
 * Given a JSON value this is an UPSERT, creating the stream if it does not
 * exist. Without one, the JSON value of an existing stream is removed, and no
 * stream is created.
 * </p>
 *
 * @author matt
 * @version 1.1
 * @since 3.8
 */
public final class UpdateObjectStreamMetadataJson implements PreparedStatementCreator, SqlProvider {

	private final ObjectMetadataCriteria filter;
	private final ObjectDatumKind kind;
	private final @Nullable String json;

	/**
	 * Constructor.
	 *
	 * <p>
	 * The {@code filter.getObjectKind()} value will be used if available,
	 * otherwise the {@code Node} kind will be used.
	 * </p>
	 *
	 * @param filter
	 *        the filter
	 * @param json
	 *        the JSON to save, or {@code null} to remove the JSON of an
	 *        existing stream
	 * @throws IllegalArgumentException
	 *         if {@code filter} is {@code null}
	 */
	@SuppressWarnings("NullAway")
	public UpdateObjectStreamMetadataJson(ObjectMetadataCriteria filter, @Nullable String json) {
		this(requireNonNullArgument(filter, "filter"),
				filter.getObjectKind() != null ? filter.getObjectKind() : ObjectDatumKind.Node, json);
	}

	/**
	 * Constructor.
	 *
	 * @param filter
	 *        the filter
	 * @param kind
	 *        the kind
	 * @param json
	 *        the JSON to save, or {@code null} to remove the JSON of an
	 *        existing stream
	 *
	 * @throws IllegalArgumentException
	 *         if {@code filter} is {@code null}
	 */
	public UpdateObjectStreamMetadataJson(ObjectMetadataCriteria filter, ObjectDatumKind kind,
			@Nullable String json) {
		super();
		if ( filter == null ) {
			throw new IllegalArgumentException("The filter argument must not be null.");
		}
		if ( kind == null ) {
			throw new IllegalArgumentException("The kind argument must not be null.");
		}
		this.filter = filter;
		this.kind = kind;
		this.json = json;
	}

	private String sqlTableName() {
		if ( kind == ObjectDatumKind.Location ) {
			return "da_loc_datm_meta";
		}
		return "da_datm_meta";
	}

	private String sqlObjectIdColumnName() {
		return (kind == ObjectDatumKind.Location ? "loc_id" : "node_id");
	}

	@Override
	public String getSql() {
		final StringBuilder buf = new StringBuilder();
		if ( json == null ) {
			sqlRemove(buf);
		} else {
			sqlUpsert(buf);
		}
		return buf.toString();
	}

	private void sqlRemove(StringBuilder buf) {
		buf.append("UPDATE solardatm.").append(sqlTableName()).append(" SET\n");
		buf.append("	jdata = NULL,\n");
		buf.append("	updated = CURRENT_TIMESTAMP\n");
		buf.append("WHERE ").append(sqlObjectIdColumnName()).append(" = ?\n");
		buf.append("	AND source_id = ?");
	}

	private void sqlUpsert(StringBuilder buf) {
		buf.append("INSERT INTO solardatm.").append(sqlTableName()).append(" (");
		buf.append(sqlObjectIdColumnName()).append(", source_id, jdata)\n");
		buf.append("VALUES (?, ?, ?::jsonb)\n");
		buf.append("ON CONFLICT (").append(sqlObjectIdColumnName());
		buf.append(", source_id) DO UPDATE SET\n");
		buf.append("	jdata = EXCLUDED.jdata,\n");
		buf.append("	updated = CURRENT_TIMESTAMP");
	}

	@Override
	public PreparedStatement createPreparedStatement(Connection con) throws SQLException {
		PreparedStatement stmt = con.prepareStatement(getSql());
		stmt.setObject(1, filter.getObjectId());
		stmt.setString(2, filter.getSourceId());
		if ( json != null ) {
			stmt.setString(3, json);
		}
		return stmt;
	}

}
