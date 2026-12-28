/* ==================================================================
 * EntityConstantsTests.java - 29/12/2026 4:21:47 pm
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

package net.solarnetwork.central.domain.test;

import static net.solarnetwork.central.domain.EntityConstants.SOURCE_ID_MAX_LENGTH;
import static org.assertj.core.api.BDDAssertions.then;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;
import net.solarnetwork.central.domain.EntityConstants;
import net.solarnetwork.central.test.AbstractJUnit5JdbcDaoTestSupport;

/**
 * Test cases for the {@link EntityConstants} that must match the database.
 *
 * @author matt
 * @version 1.0
 */
public class EntityConstantsTests extends AbstractJUnit5JdbcDaoTestSupport {

	/** Find the length of all character columns for source IDs. */
	private static final String SOURCE_ID_COLUMNS_SQL = """
			SELECT n.nspname || '.' || c.relname || '.' || a.attname AS col, a.atttypmod - 4 AS len
			FROM pg_attribute a
			INNER JOIN pg_class c ON c.oid = a.attrelid
			INNER JOIN pg_namespace n ON n.oid = c.relnamespace
			WHERE c.relkind IN ('r', 'p')
				AND n.nspname LIKE 'solar%'
				AND a.attname IN ('source_id', 'source_ids', 'alias_source_id')
				AND a.atttypid IN ('varchar'::regtype, 'varchar[]'::regtype)
				AND a.atttypmod > 0
			""";

	private Map<String, Integer> sourceIdColumnLengths() {
		final Map<String, Integer> result = new TreeMap<>();
		jdbcTemplate.query(SOURCE_ID_COLUMNS_SQL, rs -> {
			result.put(rs.getString(1), rs.getInt(2));
		});
		return result;
	}

	@Test
	public void sourceIdMaxLength_datumStreams() {
		// @formatter:off
		then(sourceIdColumnLengths())
			.as("Constant is the length of the columns that define datum streams")
			.containsEntry("solardatm.da_datm_meta.source_id", SOURCE_ID_MAX_LENGTH)
			.containsEntry("solardatm.da_loc_datm_meta.source_id", SOURCE_ID_MAX_LENGTH)
			.containsEntry("solardatm.da_datm_alias.source_id", SOURCE_ID_MAX_LENGTH)
			.containsEntry("solardatm.da_datm_alias.alias_source_id", SOURCE_ID_MAX_LENGTH)
			;
		// @formatter:on
	}

	@Test
	public void sourceIdMaxLength_allTables() {
		// @formatter:off
		then(sourceIdColumnLengths())
			.as("All tables accept a source ID with the maximum length")
			.allSatisfy((column, length) -> {
				then(length)
					.as("Length of column %s", column)
					.isGreaterThanOrEqualTo(SOURCE_ID_MAX_LENGTH)
					;
			})
			;
		// @formatter:on
	}

}
