/* ==================================================================
 * DeleteAuthToken.java - 1/01/2027 8:30:00 pm
 *
 * Copyright 2027 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.oscp.dao.jdbc.sql;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.core.SqlProvider;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.oscp.domain.OscpRole;

/**
 * Delete an authorization token.
 *
 * <p>
 * For a capacity provider or optimizer this is the token of the external
 * system. For a flexibility provider it is the token that an external system
 * authenticates with in SolarNetwork, which is not deleted as long as a system
 * uses it.
 * </p>
 *
 * <p>
 * The token itself must not be selected, because SolarUser has no access to it.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public final class DeleteAuthToken implements PreparedStatementCreator, SqlProvider {

	private final OscpRole type;
	private final UserLongCompositePK id;

	/**
	 * Constructor.
	 *
	 * @param type
	 *        the type of token to delete
	 * @param id
	 *        the ID associated with the token
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}, or the {@code id} is not
	 *         assigned
	 */
	public DeleteAuthToken(OscpRole type, UserLongCompositePK id) {
		super();
		this.type = requireNonNullArgument(type, "type");
		this.id = requireNonNullArgument(id, "id");
		if ( !id.entityIdIsAssigned() ) {
			throw new IllegalArgumentException("The entity ID must be assigned.");
		}
	}

	@Override
	public String getSql() {
		if ( type == OscpRole.FlexibilityProvider ) {
			return """
					DELETE FROM solaroscp.oscp_fp_token t
					WHERE t.user_id = ? AND t.id = ?
						AND NOT EXISTS (
							SELECT 1
							FROM solaroscp.oscp_cp_conf c
							WHERE c.user_id = t.user_id AND c.fp_id = t.id
						)
						AND NOT EXISTS (
							SELECT 1
							FROM solaroscp.oscp_co_conf c
							WHERE c.user_id = t.user_id AND c.fp_id = t.id
						)
					""";
		}
		return """
				DELETE FROM solaroscp.oscp_%s_token
				WHERE user_id = ? AND id = ?
				""".formatted(type.getAlias());
	}

	@Override
	public PreparedStatement createPreparedStatement(Connection con) throws SQLException {
		PreparedStatement stmt = con.prepareStatement(getSql());
		stmt.setObject(1, id.getUserId(), Types.BIGINT);
		stmt.setObject(2, id.getEntityId(), Types.BIGINT);
		return stmt;
	}

}
