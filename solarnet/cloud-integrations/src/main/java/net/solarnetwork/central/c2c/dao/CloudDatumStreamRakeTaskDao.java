/* ==================================================================
 * CloudDatumStreamRakeTaskDao.java - 20/09/2025 6:45:08 pm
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

package net.solarnetwork.central.c2c.dao;

import org.jspecify.annotations.Nullable;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamRakeTaskEntity;
import net.solarnetwork.central.common.dao.ClaimableTaskDao;
import net.solarnetwork.central.common.dao.FilterableDeleteDao;
import net.solarnetwork.central.common.dao.GenericCompositeKey2Dao;
import net.solarnetwork.central.domain.BasicClaimableJobState;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.dao.FilterableDao;

/**
 * DAO API for {@link CloudDatumStreamRakeTaskEntity} entities.
 *
 * @author matt
 * @version 1.2
 */
public interface CloudDatumStreamRakeTaskDao
		extends GenericCompositeKey2Dao<CloudDatumStreamRakeTaskEntity, UserLongCompositePK, Long, Long>,
		FilterableDao<CloudDatumStreamRakeTaskEntity, UserLongCompositePK, CloudDatumStreamRakeTaskFilter>,
		FilterableDeleteDao<CloudDatumStreamRakeTaskFilter>,
		ClaimableTaskDao<CloudDatumStreamRakeTaskEntity, UserLongCompositePK> {

	/**
	 * Update a specific task's configuration, if the task is in an expected
	 * state.
	 *
	 * <p>
	 * This will update the same properties as {@code save()}, which include the
	 * datum stream ID and offset that
	 * {@link #updateTask(CloudDatumStreamRakeTaskEntity, BasicClaimableJobState...)}
	 * does <b>not</b> update.
	 * </p>
	 *
	 * @param task
	 *        the task to save
	 * @param expectedStates
	 *        a set of states that must include the task's current state in
	 *        order to update the task, or {@code null} if the current state of
	 *        the task does not matter
	 * @return {@literal true} if the task was updated
	 * @since 1.2
	 */
	boolean updateTaskConfiguration(CloudDatumStreamRakeTaskEntity task,
			BasicClaimableJobState @Nullable... expectedStates);

}
