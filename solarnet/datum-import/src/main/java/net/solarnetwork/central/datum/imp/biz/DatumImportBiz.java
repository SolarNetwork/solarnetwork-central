/* ==================================================================
 * DatumImportBiz.java - 6/11/2018 4:05:56 PM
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

package net.solarnetwork.central.datum.imp.biz;

import java.io.IOException;
import java.util.Collection;
import java.util.Set;
import java.util.concurrent.Future;
import org.jspecify.annotations.Nullable;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumComponents;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumPK;
import net.solarnetwork.central.datum.imp.domain.Configuration;
import net.solarnetwork.central.datum.imp.domain.DatumImportPreviewRequest;
import net.solarnetwork.central.datum.imp.domain.DatumImportReceipt;
import net.solarnetwork.central.datum.imp.domain.DatumImportRequest;
import net.solarnetwork.central.datum.imp.domain.DatumImportResource;
import net.solarnetwork.central.datum.imp.domain.DatumImportState;
import net.solarnetwork.central.datum.imp.domain.DatumImportStatus;
import net.solarnetwork.dao.FilterResults;

/**
 * API for a datum import service.
 *
 * @author matt
 * @version 1.3
 */
public interface DatumImportBiz {

	/**
	 * Get a list of all available input format services.
	 *
	 * @return the available services, never {@code null}
	 */
	Iterable<DatumImportInputFormatService> availableInputFormatServices();

	/**
	 * Submit an import datum request.
	 *
	 * <p>
	 * The import process is not expected to start after calling this method.
	 * Rather it should enter the {@link DatumImportState#Staged} state. To
	 * initiate the import process, the
	 * {@link #updateDatumImportJobStateForUser(Long, String, DatumImportState, Set)}
	 * must be called, passing in the same user ID and the returned
	 * {@link DatumImportStatus#getJobId()} and the
	 * {@link DatumImportState#Queued} state.
	 * </p>
	 *
	 * @param request
	 *        the request
	 * @param resource
	 *        the resource
	 * @return the receipt
	 * @throws IOException
	 *         if any IO error occurs
	 * @throws net.solarnetwork.central.ValidationException
	 *         if the configuration has no input configuration with a supported
	 *         service, or has settings the service does not support
	 */
	DatumImportReceipt submitDatumImportRequest(DatumImportRequest request, DatumImportResource resource)
			throws IOException;

	/**
	 * Preview a staged import request.
	 *
	 * <p>
	 * This method can only be called after a job ID has been returned from a
	 * previous call to
	 * {@link #submitDatumImportRequest(DatumImportRequest, DatumImportResource)},
	 * and only if the request's {@link Configuration#isStage()} was
	 * {@literal true}.
	 * </p>
	 *
	 * @param request
	 *        the request details
	 * @return a sample of datum extracted from the import request data, never
	 *         {@code null}
	 */
	Future<FilterResults<GeneralNodeDatumComponents, GeneralNodeDatumPK>> previewStagedImportRequest(
			DatumImportPreviewRequest request);

	/**
	 * Get the status of a specific job.
	 *
	 * @param userId
	 *        the user ID that owns the job
	 * @param jobId
	 *        the ID of the job to get
	 * @return the job status, or {@code null} if not available
	 */
	@Nullable
	DatumImportStatus datumImportJobStatusForUser(Long userId, String jobId);

	/**
	 * Replace the configuration of an existing job.
	 *
	 * <p>
	 * This method can only be called on a job in the
	 * {@link DatumImportState#Staged} state. The job is then associated with
	 * the security token of the active user, or with none if a token is not
	 * used. If the configuration has no group key, then the job keeps the one
	 * it has.
	 * </p>
	 *
	 * @param userId
	 *        the user ID that owns the job
	 * @param jobId
	 *        the ID of the job to get
	 * @param configuration
	 *        the configuration to save with the job
	 * @return the job status, or {@code null} if not available
	 * @throws DatumImportValidationException
	 *         if the job is not in the {@link DatumImportState#Staged} state
	 * @throws net.solarnetwork.central.ValidationException
	 *         if the configuration has no input configuration with a supported
	 *         service, or has settings the service does not support
	 */
	@Nullable
	DatumImportStatus updateDatumImportJobConfigurationForUser(Long userId, String jobId,
			Configuration configuration);

	/**
	 * Find all available job statuses for a specific user.
	 *
	 * @param userId
	 *        the ID of the user to find the job statuses for
	 * @param states
	 *        the specific states to limit the results to, or {@code null} for
	 *        all states
	 * @return the job statuses, never {@code null}
	 */
	Collection<DatumImportStatus> datumImportJobStatusesForUser(Long userId,
			@Nullable Set<DatumImportState> states);

	/**
	 * Update the state of a specific job.
	 *
	 * @param userId
	 *        the user ID that owns the job
	 * @param jobId
	 *        the ID of the job to update
	 * @param desiredState
	 *        the state to change the job to
	 * @param expectedStates
	 *        a set of states that must include the job's current state in order
	 *        to change it to {@code desiredState}, or {@code null} if the
	 *        current state of the job does not matter
	 * @return the job status, or {@code null} if not available
	 * @throws DatumImportValidationException
	 *         if {@code desiredState} is {@link DatumImportState#Queued} and
	 *         the state of the job is not one of {@code expectedStates}; for
	 *         any other desired state the job is returned unchanged
	 */
	@Nullable
	DatumImportStatus updateDatumImportJobStateForUser(Long userId, String jobId,
			DatumImportState desiredState, @Nullable Set<DatumImportState> expectedStates);

	/**
	 * Delete jobs.
	 *
	 * <p>
	 * Note that currently claimed or executing jobs will not be removed. The
	 * data that was submitted with the removed jobs is deleted as well.
	 * </p>
	 *
	 * @param userId
	 *        the user ID that owns the job
	 * @param jobIds
	 *        the set of job IDs to delete
	 * @return the job statuses specified by {@code jobIds} that were <b>not</b>
	 *         removed, i.e. because of their current execution state, never
	 *         {@code null}
	 */
	Collection<DatumImportStatus> deleteDatumImportJobsForUser(Long userId, Set<String> jobIds);

	/**
	 * Delete jobs.
	 *
	 * <p>
	 * The data that was submitted with the removed jobs is deleted as well.
	 * </p>
	 *
	 * @param userId
	 *        the user ID that owns the job
	 * @param jobIds
	 *        the set of job IDs to delete
	 * @param force
	 *        if {@code true} then also delete claimed or executing jobs
	 * @return the job statuses specified by {@code jobIds} that were <b>not</b>
	 *         removed, i.e. because of their current execution state, never
	 *         {@code null}
	 * @since 1.2
	 */
	Collection<DatumImportStatus> deleteDatumImportJobsForUser(Long userId, Set<String> jobIds,
			boolean force);

}
