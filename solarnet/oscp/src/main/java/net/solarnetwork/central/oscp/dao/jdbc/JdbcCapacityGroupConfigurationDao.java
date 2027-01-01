/* ==================================================================
 * JdbcCapacityGroupConfigurationDao.java - 14/08/2022 7:33:47 am
 *
 * Copyright 2022 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.oscp.dao.jdbc;

import static java.util.stream.StreamSupport.stream;
import static net.solarnetwork.dao.jdbc.CommonJdbcUtils.executeFilterQuery;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.JdbcOperations;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.oscp.dao.BasicConfigurationFilter;
import net.solarnetwork.central.oscp.dao.CapacityGroupConfigurationDao;
import net.solarnetwork.central.oscp.dao.jdbc.sql.DeleteCapacityGroupConfiguration;
import net.solarnetwork.central.oscp.dao.jdbc.sql.InsertCapacityGroupConfiguration;
import net.solarnetwork.central.oscp.dao.jdbc.sql.InsertCapacityGroupMeasurementDate;
import net.solarnetwork.central.oscp.dao.jdbc.sql.ResetNextCapacityGroupMeasurementDate;
import net.solarnetwork.central.oscp.dao.jdbc.sql.SelectCapacityGroupConfiguration;
import net.solarnetwork.central.oscp.dao.jdbc.sql.UpdateCapacityGroupConfiguration;
import net.solarnetwork.central.oscp.dao.jdbc.sql.UpdateCapacityGroupMeasurementDate;
import net.solarnetwork.central.oscp.domain.CapacityGroupConfiguration;
import net.solarnetwork.central.oscp.domain.OscpRole;
import net.solarnetwork.dao.jdbc.CommonJdbcUtils;
import net.solarnetwork.domain.SortDescriptor;

/**
 * JDBC implementation of {@link JdbcCapacityGroupConfigurationDao}.
 *
 * @author matt
 * @version 1.1
 */
public class JdbcCapacityGroupConfigurationDao implements CapacityGroupConfigurationDao {

	private final JdbcOperations jdbcOps;

	/**
	 * Constructor.
	 *
	 * @param jdbcOps
	 *        the JDBC operations
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public JdbcCapacityGroupConfigurationDao(JdbcOperations jdbcOps) {
		super();
		this.jdbcOps = requireNonNullArgument(jdbcOps, "jdbcOps");
	}

	@Override
	public Class<? extends CapacityGroupConfiguration> getObjectType() {
		return CapacityGroupConfiguration.class;
	}

	@Override
	public UserLongCompositePK create(Long userId, CapacityGroupConfiguration entity) {
		final InsertCapacityGroupConfiguration sql = new InsertCapacityGroupConfiguration(userId,
				entity);
		final Long id = CommonJdbcUtils.updateWithGeneratedLong(jdbcOps, sql, "id");
		final var pk = new UserLongCompositePK(userId, id);

		// make sure measurement rows created at same time, for CP and CO
		jdbcOps.update(new InsertCapacityGroupMeasurementDate(OscpRole.CapacityProvider, pk, null));
		jdbcOps.update(new InsertCapacityGroupMeasurementDate(OscpRole.CapacityOptimizer, pk, null));

		return pk;
	}

	@Override
	public UserLongCompositePK save(CapacityGroupConfiguration entity) {
		final var id = requireNonNullArgument(requireNonNullArgument(entity, "entity").getId(),
				"entity.id");
		if ( !id.entityIdIsAssigned() ) {
			return create(id.getUserId(), entity);
		}
		final var sql = new UpdateCapacityGroupConfiguration(id, entity);
		jdbcOps.update(sql);

		// the measurement periods can be shorter now
		jdbcOps.update(ResetNextCapacityGroupMeasurementDate.forGroup(OscpRole.CapacityProvider, id));
		jdbcOps.update(ResetNextCapacityGroupMeasurementDate.forGroup(OscpRole.CapacityOptimizer, id));

		return id;
	}

	@Override
	public Collection<CapacityGroupConfiguration> findAll(Long userId,
			@Nullable List<SortDescriptor> sorts) {
		var filter = new BasicConfigurationFilter();
		filter.setUserId(requireNonNullArgument(userId, "userId"));
		var sql = new SelectCapacityGroupConfiguration(filter);
		var results = executeFilterQuery(jdbcOps, filter, sql,
				CapacityGroupConfigurationRowMapper.INSTANCE);
		return stream(results.spliterator(), false).toList();
	}

	@Override
	public Collection<CapacityGroupConfiguration> findAllForCapacityProvider(Long userId,
			Long capacityProviderId) {
		var filter = new BasicConfigurationFilter();
		filter.setUserId(requireNonNullArgument(userId, "userId"));
		filter.setProviderId(requireNonNullArgument(capacityProviderId, "capacityProviderId"));
		var sql = new SelectCapacityGroupConfiguration(filter);
		var results = executeFilterQuery(jdbcOps, filter, sql,
				CapacityGroupConfigurationRowMapper.INSTANCE);
		return stream(results.spliterator(), false).toList();
	}

	@Override
	public Collection<CapacityGroupConfiguration> findAllForCapacityOptimizer(Long userId,
			Long capacityOptimizerId) {
		var filter = new BasicConfigurationFilter();
		filter.setUserId(requireNonNullArgument(userId, "userId"));
		filter.setOptimizerId(requireNonNullArgument(capacityOptimizerId, "capacityOptimizerId"));
		var sql = new SelectCapacityGroupConfiguration(filter);
		var results = executeFilterQuery(jdbcOps, filter, sql,
				CapacityGroupConfigurationRowMapper.INSTANCE);
		return stream(results.spliterator(), false).toList();
	}

	@Override
	public @Nullable CapacityGroupConfiguration get(UserLongCompositePK id) {
		var filter = new BasicConfigurationFilter();
		filter.setUserId(
				requireNonNullArgument(requireNonNullArgument(id, "id").getUserId(), "id.userId"));
		filter.setConfigurationId(requireNonNullArgument(id.getEntityId(), "id.entityId"));
		var sql = new SelectCapacityGroupConfiguration(filter);
		var results = executeFilterQuery(jdbcOps, filter, sql,
				CapacityGroupConfigurationRowMapper.INSTANCE);
		return stream(results.spliterator(), false).findFirst().orElse(null);
	}

	@Override
	public Collection<CapacityGroupConfiguration> getAll(@Nullable List<SortDescriptor> sorts) {
		throw new UnsupportedOperationException();
	}

	@Override
	public void delete(CapacityGroupConfiguration entity) {
		var filter = new BasicConfigurationFilter();
		filter.setUserId(requireNonNullArgument(requireNonNullArgument(entity, "entity").getUserId(),
				"entity.userId"));
		filter.setConfigurationId(requireNonNullArgument(entity.getEntityId(), "entity.entityId"));
		var sql = new DeleteCapacityGroupConfiguration(filter);
		jdbcOps.update(sql);
	}

	@Override
	public @Nullable CapacityGroupConfiguration findForCapacityProvider(Long userId,
			Long capacityProviderId, String groupIdentifier) {
		var filter = BasicConfigurationFilter.filterForUsers(requireNonNullArgument(userId, "userId"));
		filter.setProviderId(capacityProviderId);
		filter.setIdentifier(groupIdentifier);
		var sql = new SelectCapacityGroupConfiguration(filter);
		var results = executeFilterQuery(jdbcOps, filter, sql,
				CapacityGroupConfigurationRowMapper.INSTANCE);
		return stream(results.spliterator(), false).findFirst().orElse(null);
	}

	@Override
	public @Nullable CapacityGroupConfiguration findForCapacityOptimizer(Long userId,
			Long capacityOptimizerId, String groupIdentifier) {
		var filter = BasicConfigurationFilter.filterForUsers(requireNonNullArgument(userId, "userId"));
		filter.setOptimizerId(capacityOptimizerId);
		filter.setIdentifier(groupIdentifier);
		var sql = new SelectCapacityGroupConfiguration(filter);
		var results = executeFilterQuery(jdbcOps, filter, sql,
				CapacityGroupConfigurationRowMapper.INSTANCE);
		return stream(results.spliterator(), false).findFirst().orElse(null);
	}

	@Override
	public boolean compareAndSetMeasurement(UserLongCompositePK id, OscpRole role, Instant expected,
			Instant ts) {
		int count = jdbcOps.update(new UpdateCapacityGroupMeasurementDate(role, id, expected, ts));
		return (count > 0);
	}

}
