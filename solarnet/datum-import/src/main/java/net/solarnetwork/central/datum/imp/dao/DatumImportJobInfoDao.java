/* ==================================================================
 * DatumImportJobInfoDao.java - 7/11/2018 11:24:47 AM
 *
 * Copyright 2018 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.datum.imp.dao;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import net.solarnetwork.central.dao.ClaimableJobDao;
import net.solarnetwork.central.datum.imp.domain.Configuration;
import net.solarnetwork.central.datum.imp.domain.DatumImportJobInfo;
import net.solarnetwork.central.datum.imp.domain.DatumImportState;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.dao.GenericDao;

/**
 * DAO API for {@link DatumImportJobInfo} entities.
 *
 * @author matt
 * @version 1.4
 */
public interface DatumImportJobInfoDao extends GenericDao<DatumImportJobInfo, UserUuidPK>,
		ClaimableJobDao<Configuration, Long, DatumImportState, DatumImportJobInfo, UserUuidPK> {

	/**
	 * Find all available job info entities for a specific user.
	 *
	 * @param userId
	 *        the ID of the user to get the entities for
	 * @param states
	 *        an optional set of states to restrict the results to, or
	 *        {@code null} for any state
	 * @return the matching results, never {@code null}
	 */
	List<DatumImportJobInfo> findForUser(Long userId, @Nullable Set<DatumImportState> states);

	/**
	 * Update the configuration of a specific job, and the token the job is
	 * associated with.
	 *
	 * <p>
	 * Only a job in the {@link DatumImportState#Staged} state is updated. If
	 * the configuration has no group key, then the job keeps the one it has.
	 * </p>
	 *
	 * @param id
	 *        the ID of the job to update
	 * @param configuration
	 *        the configuration to save with the job
	 * @param tokenId
	 *        the ID of the security token to associate with the job, or
	 *        {@code null} for none
	 * @return {@code true} if the job was updated
	 * @since 1.4
	 */
	boolean updateJobConfiguration(UserUuidPK id, Configuration configuration, @Nullable String tokenId);

	/**
	 * Update the status of an existing job, from its state to its results.
	 *
	 * <p>
	 * Unlike {@link #save(net.solarnetwork.dao.Entity)} this does not create a
	 * job that does not exist, so a job that was deleted stays deleted. A job
	 * in the {@link DatumImportState#Retracted} state is about to be deleted,
	 * and is not updated.
	 * </p>
	 *
	 * @param info
	 *        the job info to update
	 * @return {@code true} if the job was updated, or {@code false} if it does
	 *         not exist or is retracted
	 * @since 1.4
	 */
	boolean updateJobStatus(DatumImportJobInfo info);

	/**
	 * Delete job info entities for a specific user.
	 *
	 * @param userId
	 *        the ID of the user to get the entities for
	 * @param jobIds
	 *        if provided, a set of job IDs to delete; otherwise all jobs for
	 *        user are deleted
	 * @param states
	 *        an optional set of states to restrict the deletion to, or
	 *        {@code null} for any state
	 * @return the number of deleted jobs
	 */
	int deleteForUser(Long userId, @Nullable Set<UUID> jobIds, @Nullable Set<DatumImportState> states);

}
