/* ==================================================================
 * JdbcSecurityTokenDao.java - 30/12/2026 6:10:00 pm
 *
 * Copyright 2026 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.common.dao.jdbc;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.JdbcOperations;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.core.userdetails.User;
import net.solarnetwork.central.dao.SecurityTokenDao;
import net.solarnetwork.central.security.AuthenticatedToken;
import net.solarnetwork.central.security.SecurityToken;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.domain.SecurityPolicy;

/**
 * JDBC implementation of {@link SecurityTokenDao} that provides active tokens
 * only.
 *
 * <p>
 * The token secret is not read, so an app only needs to be granted access to
 * the {@code auth_token}, {@code user_id}, {@code status}, {@code token_type},
 * and {@code jpolicy} columns of the {@code solaruser.user_auth_token} table.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
public class JdbcSecurityTokenDao implements SecurityTokenDao {

	private static final String SQL = """
			SELECT auth_token, user_id, token_type::text, jpolicy::text
			FROM solaruser.user_auth_token
			WHERE auth_token = ?::bpchar AND status = 'Active'
			""";

	private static final RowMapper<SecurityToken> ROW_MAPPER = (rs, _) -> new AuthenticatedToken(
			new User(rs.getString(1), "", List.of()), SecurityTokenType.valueOf(rs.getString(3)),
			rs.getLong(2), JsonUtils.getObjectFromJSON(rs.getString(4), SecurityPolicy.class));

	private final JdbcOperations jdbcOps;

	/**
	 * Constructor.
	 *
	 * @param jdbcOps
	 *        the JDBC operations
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public JdbcSecurityTokenDao(JdbcOperations jdbcOps) {
		super();
		this.jdbcOps = requireNonNullArgument(jdbcOps, "jdbcOps");
	}

	@Override
	public @Nullable SecurityToken securityTokenForId(String tokenId) {
		final List<SecurityToken> results = jdbcOps.query(SQL, ROW_MAPPER, tokenId);
		return (!results.isEmpty() ? results.getFirst() : null);
	}

}
