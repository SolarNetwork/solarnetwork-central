/* ==================================================================
 * DatumDeleteProcessorJob.java - 13/11/2018 4:19:27 PM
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

package net.solarnetwork.central.user.datum.expire.jobs;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import net.solarnetwork.central.scheduler.JobSupport;
import net.solarnetwork.central.user.datum.expire.biz.UserDatumDeleteJobBiz;
import net.solarnetwork.central.user.datum.expire.dao.UserDatumDeleteJobInfoDao;
import net.solarnetwork.central.user.datum.expire.domain.DatumDeleteJobInfo;
import net.solarnetwork.central.user.datum.expire.domain.DatumDeleteJobState;
import net.solarnetwork.central.user.datum.expire.domain.DatumDeleteJobStatus;

/**
 * Job to claim datum delete jobs for processing and submit them for execution.
 * 
 * @author matt
 * @version 2.2
 */
public class DatumDeleteProcessorJob extends JobSupport {

	private final UserDatumDeleteJobBiz datumDeleteJobBiz;
	private final UserDatumDeleteJobInfoDao jobInfoDao;

	/**
	 * Constructor.
	 * 
	 * @param datumDeleteJobBiz
	 *        the service to use
	 * @param jobInfoDao
	 *        the DAO to use
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public DatumDeleteProcessorJob(UserDatumDeleteJobBiz datumDeleteJobBiz,
			UserDatumDeleteJobInfoDao jobInfoDao) {
		super("UserExpire", "DatumDeleteProcessor");
		this.datumDeleteJobBiz = requireNonNullArgument(datumDeleteJobBiz, "datumDeleteJobBiz");
		this.jobInfoDao = requireNonNullArgument(jobInfoDao, "jobInfoDao");
		setMaximumWaitMs(5400000L);
		setMaximumIterations(1);
	}

	@Override
	public void run() {
		final int max = getMaximumIterations();
		for ( int i = 0; i < max && !isStopRequested(); i++ ) {
			DatumDeleteJobInfo info = jobInfoDao.claimQueuedJob();
			if ( info == null ) {
				// nothing left to claim
				break;
			}
			try {
				DatumDeleteJobStatus status = datumDeleteJobBiz.performDatumDelete(info.id());
				log.info("Submitted datum delete task {}", status);
			} catch ( RuntimeException e ) {
				log.error("Error submitting datum delete task {}", info, e);
				info.setMessage(e.getMessage());
				info.setJobSuccess(Boolean.FALSE);
				info.setJobState(DatumDeleteJobState.Completed);
				jobInfoDao.save(info);
			}
		}
	}

}
