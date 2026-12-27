/* ==================================================================
 * DatumImportSecurityAspect.java - 9/11/2018 4:47:15 PM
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

package net.solarnetwork.central.datum.imp.aop;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.imp.biz.DatumImportBiz;
import net.solarnetwork.central.datum.imp.dao.DatumImportJobInfoDao;
import net.solarnetwork.central.datum.imp.domain.DatumImportJobInfo;
import net.solarnetwork.central.datum.imp.domain.DatumImportPreviewRequest;
import net.solarnetwork.central.datum.imp.domain.DatumImportRequest;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationSupport;
import net.solarnetwork.central.security.SecurityUtils;

/**
 * Security enforcing AOP aspect for {@link DatumImportBiz}.
 *
 * @author matt
 * @version 2.2
 */
@Aspect
@Component
public class DatumImportSecurityAspect extends AuthorizationSupport {

	private final DatumImportJobInfoDao jobInfoDao;

	/**
	 * Constructor.
	 *
	 * @param nodeOwnershipDao
	 *        the ownership DAO to use
	 * @param jobInfoDao
	 *        the import job DAO to use
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public DatumImportSecurityAspect(SolarNodeOwnershipDao nodeOwnershipDao,
			DatumImportJobInfoDao jobInfoDao) {
		super(nodeOwnershipDao);
		this.jobInfoDao = requireNonNullArgument(jobInfoDao, "jobInfoDao");
	}

	@Pointcut("execution(* net.solarnetwork.central.datum.imp.biz.DatumImportBiz.datumImportJobStatus*ForUser(..)) && args(userId,..)")
	public void actionForUser(Long userId) {
	}

	/**
	 * Match methods that modify import jobs for a user.
	 *
	 * @param userId
	 *        the user ID
	 * @since 2.1
	 */
	@Pointcut("""
			(execution(* net.solarnetwork.central.datum.imp.biz.DatumImportBiz.update*ForUser(..))
			|| execution(* net.solarnetwork.central.datum.imp.biz.DatumImportBiz.delete*ForUser(..)))
			&& args(userId,..)
			""")
	public void modifyForUser(Long userId) {
	}

	/**
	 * Match methods that update an import job for a user.
	 *
	 * @param userId
	 *        the user ID
	 * @param jobId
	 *        the job ID
	 * @since 2.2
	 */
	@Pointcut("execution(* net.solarnetwork.central.datum.imp.biz.DatumImportBiz.update*ForUser(..)) && args(userId,jobId,..)")
	public void updateJobForUser(Long userId, String jobId) {
	}

	/**
	 * Match methods that delete import jobs for a user.
	 *
	 * @param userId
	 *        the user ID
	 * @param jobIds
	 *        the job IDs
	 * @since 2.2
	 */
	@Pointcut("execution(* net.solarnetwork.central.datum.imp.biz.DatumImportBiz.delete*ForUser(..)) && args(userId,jobIds,..)")
	public void deleteJobsForUser(Long userId, Set<String> jobIds) {
	}

	@Pointcut("execution(* net.solarnetwork.central.datum.imp.biz.DatumImportBiz.submitDatumImportRequest(..)) && args(request,..)")
	public void actionForRequest(DatumImportRequest request) {
	}

	@Pointcut("execution(* net.solarnetwork.central.datum.imp.biz.DatumImportBiz.previewStagedImportRequest(..)) && args(request,..)")
	public void actionForPreviewRequest(DatumImportPreviewRequest request) {
	}

	@Before(value = "actionForUser(userId)", argNames = "userId")
	public void actionForUserCheck(Long userId) {
		requireUserReadAccess(userId);
	}

	/**
	 * Check write access to modify import jobs for a user.
	 *
	 * @param userId
	 *        the user ID
	 * @since 2.1
	 */
	@Before(value = "modifyForUser(userId)", argNames = "userId")
	public void modifyForUserCheck(Long userId) {
		requireUserWriteAccess(userId);
	}

	/**
	 * Check that the security token of the active actor can update an import
	 * job.
	 *
	 * <p>
	 * A token with a restricted policy can only update jobs that were saved
	 * with the same token.
	 * </p>
	 *
	 * @param userId
	 *        the user ID
	 * @param jobId
	 *        the job ID
	 * @since 2.2
	 */
	@Before(value = "updateJobForUser(userId, jobId)", argNames = "userId,jobId")
	public void updateJobForUserCheck(Long userId, String jobId) {
		requireUserWriteAccess(userId);
		if ( SecurityUtils.policyIsUnrestricted(getActiveSecurityPolicy()) ) {
			return;
		}
		requireJobTokenAccess(userId, jobId);
	}

	/**
	 * Restrict the import jobs to delete to those that the security token of
	 * the active actor can change.
	 *
	 * <p>
	 * A token with a restricted policy can only delete jobs that were saved
	 * with the same token. Other jobs are left out, or access is denied if
	 * there are no others.
	 * </p>
	 *
	 * @param pjp
	 *        the join point
	 * @param userId
	 *        the user ID
	 * @param jobIds
	 *        the job IDs
	 * @return the result
	 * @throws Throwable
	 *         if any error occurs
	 * @since 2.2
	 */
	@Around(value = "deleteJobsForUser(userId, jobIds)", argNames = "pjp,userId,jobIds")
	public @Nullable Object deleteJobsForUserCheck(ProceedingJoinPoint pjp, Long userId,
			Set<String> jobIds) throws Throwable {
		requireUserWriteAccess(userId);
		if ( jobIds.isEmpty() || SecurityUtils.policyIsUnrestricted(getActiveSecurityPolicy()) ) {
			return pjp.proceed();
		}
		final Set<String> allowed = new LinkedHashSet<>(jobIds.size());
		AuthorizationException denied = null;
		for ( String jobId : jobIds ) {
			try {
				requireJobTokenAccess(userId, jobId);
				allowed.add(jobId);
			} catch ( AuthorizationException e ) {
				denied = e;
			}
		}
		if ( denied == null ) {
			return pjp.proceed();
		} else if ( allowed.isEmpty() ) {
			throw denied;
		}
		final @Nullable Object[] args = pjp.getArgs();
		args[1] = allowed;
		return pjp.proceed(args);
	}

	private void requireJobTokenAccess(Long userId, String jobId) {
		final DatumImportJobInfo info = jobInfoDao.get(new UserUuidPK(userId, UUID.fromString(jobId)));
		if ( info != null ) {
			requireSavedTokenAccess(info.getTokenId(), jobId);
		}
	}

	@Before(value = "actionForRequest(request)", argNames = "request")
	public void requestCheck(DatumImportRequest request) {
		final Long userId = (request != null ? request.getUserId() : null);
		requireUserWriteAccess(userId);
	}

	@Before(value = "actionForPreviewRequest(request)", argNames = "request")
	public void previewRequestCheck(DatumImportPreviewRequest request) {
		final Long userId = (request != null ? request.getUserId() : null);
		requireUserWriteAccess(userId);
	}

}
