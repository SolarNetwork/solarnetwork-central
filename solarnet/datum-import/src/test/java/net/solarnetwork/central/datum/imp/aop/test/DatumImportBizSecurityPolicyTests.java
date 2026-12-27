/* ==================================================================
 * DatumImportBizSecurityPolicyTests.java - 28/12/2026 9:30:00 am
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

package net.solarnetwork.central.datum.imp.aop.test;

import static net.solarnetwork.central.test.aop.SecuredProxies.securedProxy;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.assertj.core.api.BDDAssertions.thenNoException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import net.solarnetwork.central.datum.imp.aop.DatumImportSecurityAspect;
import net.solarnetwork.central.datum.imp.biz.DatumImportBiz;
import net.solarnetwork.central.datum.imp.dao.DatumImportJobInfoDao;
import net.solarnetwork.central.datum.imp.domain.BasicConfiguration;
import net.solarnetwork.central.datum.imp.domain.DatumImportJobInfo;
import net.solarnetwork.central.datum.imp.domain.DatumImportState;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.test.tenant.SecurityContextExtension;
import net.solarnetwork.central.test.tenant.TestActor;
import net.solarnetwork.central.test.tenant.TestTenant;
import net.solarnetwork.central.test.tenant.TestTenants;

/**
 * Verify that datum import jobs can only be changed by the security tokens
 * allowed to, with the {@code DatumImportSecurityAspect} aspect applied.
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(SecurityContextExtension.class)
public class DatumImportBizSecurityPolicyTests {

	private TestTenant a;
	private DatumImportJobInfoDao jobInfoDao;
	private DatumImportBiz delegate;
	private DatumImportBiz biz;

	@BeforeEach
	public void setup() {
		final TestTenants tenants = new TestTenants();
		a = tenants.a();
		jobInfoDao = mock(DatumImportJobInfoDao.class);
		delegate = mock(DatumImportBiz.class);
		biz = securedProxy(delegate, new DatumImportSecurityAspect(tenants.ownershipDao(), jobInfoDao))
				.proxy();
	}

	private String givenJob(@Nullable String tokenId) {
		final var id = new UserUuidPK(a.userId(), UUID.randomUUID());
		final var info = new DatumImportJobInfo(id, Instant.now());
		info.setTokenId(tokenId);
		given(jobInfoDao.get(id)).willReturn(info);
		return id.getUuid().toString();
	}

	private List<String> givenJobsOfOthers() {
		return List.of(givenJob(null), givenJob(a.userToken().tokenId()), givenJob(
				a.newToken(SecurityTokenType.User, a.restrictedUserToken().policy()).tokenId()));
	}

	private static BasicConfiguration config() {
		return new BasicConfiguration("Test", true);
	}

	private static void thenDenied(String description, Runnable action) {
		// @formatter:off
		thenExceptionOfType(AuthorizationException.class)
			.as(description)
			.isThrownBy(action::run)
			.returns(Reason.ACCESS_DENIED, from(AuthorizationException::getReason))
			;
		// @formatter:on
	}

	@Test
	public void restrictedToken_jobsOfOthers_denied() {
		// GIVEN
		final List<String> jobIds = givenJobsOfOthers();
		a.restrictedTokenActor().become();

		// THEN
		for ( String jobId : jobIds ) {
			thenDenied("Configuration cannot be updated",
					() -> biz.updateDatumImportJobConfigurationForUser(a.userId(), jobId, config()));
			thenDenied("Cannot be confirmed", () -> biz.updateDatumImportJobStateForUser(a.userId(),
					jobId, DatumImportState.Queued, null));
			thenDenied("Cannot be deleted",
					() -> biz.deleteDatumImportJobsForUser(a.userId(), Set.of(jobId)));
			thenDenied("Cannot be deleted by force",
					() -> biz.deleteDatumImportJobsForUser(a.userId(), Set.of(jobId), true));
		}
		thenDenied("None can be deleted",
				() -> biz.deleteDatumImportJobsForUser(a.userId(), Set.copyOf(jobIds)));
		then(delegate).shouldHaveNoInteractions();
	}

	@Test
	public void restrictedToken_ownJob() {
		// GIVEN
		final String jobId = givenJob(a.restrictedUserToken().tokenId());
		final var config = config();
		a.restrictedTokenActor().become();

		// WHEN
		biz.updateDatumImportJobConfigurationForUser(a.userId(), jobId, config);
		biz.updateDatumImportJobStateForUser(a.userId(), jobId, DatumImportState.Queued, null);
		biz.deleteDatumImportJobsForUser(a.userId(), Set.of(jobId), true);

		// THEN
		then(delegate).should().updateDatumImportJobConfigurationForUser(a.userId(), jobId, config);
		then(delegate).should().updateDatumImportJobStateForUser(a.userId(), jobId,
				DatumImportState.Queued, null);
		then(delegate).should().deleteDatumImportJobsForUser(a.userId(), Set.of(jobId), true);
	}

	@Test
	public void restrictedToken_deleteSome() {
		// GIVEN
		final String own = givenJob(a.restrictedUserToken().tokenId());
		final String other = givenJob(null);
		final String unknown = UUID.randomUUID().toString();
		a.restrictedTokenActor().become();

		// WHEN
		biz.deleteDatumImportJobsForUser(a.userId(), Set.of(own, other, unknown));

		// THEN
		// the job of another is left out, and one that does not exist makes no difference
		then(delegate).should().deleteDatumImportJobsForUser(a.userId(), Set.of(own, unknown));
	}

	@Test
	public void restrictedToken_unknownJob() {
		// GIVEN
		final String unknown = UUID.randomUUID().toString();
		a.restrictedTokenActor().become();

		// THEN
		// @formatter:off
		thenNoException()
			.as("A job that does not exist is left to the service")
			.isThrownBy(() -> {
				biz.updateDatumImportJobStateForUser(a.userId(), unknown, DatumImportState.Queued, null);
				biz.deleteDatumImportJobsForUser(a.userId(), Set.of(unknown));
				biz.deleteDatumImportJobsForUser(a.userId(), Set.of());
			})
			;
		// @formatter:on
	}

	@Test
	public void unrestrictedActors_jobsOfOthers() {
		// GIVEN
		final List<String> jobIds = givenJobsOfOthers();
		final var config = config();

		for ( TestActor actor : List.of(a.userActor(), a.tokenActor()) ) {
			actor.become();
			for ( String jobId : jobIds ) {
				// THEN
				// @formatter:off
				thenNoException()
					.as("Job can be changed by %s", actor)
					.isThrownBy(() -> {
						biz.updateDatumImportJobConfigurationForUser(a.userId(), jobId, config);
						biz.updateDatumImportJobStateForUser(a.userId(), jobId, DatumImportState.Queued,
								null);
						biz.deleteDatumImportJobsForUser(a.userId(), Set.of(jobId));
					})
					;
				// @formatter:on
			}
		}
	}

	@Test
	public void restrictedToken_otherUser_denied() {
		// GIVEN
		final TestTenant b = new TestTenants().b();
		a.restrictedTokenActor().become();

		// THEN
		thenDenied("Jobs of another user cannot be deleted", () -> biz
				.deleteDatumImportJobsForUser(b.userId(), Set.of(UUID.randomUUID().toString())));
		then(jobInfoDao).should(never()).get(any());
		then(delegate).should(never()).deleteDatumImportJobsForUser(any(), any());
		then(delegate).should(never()).deleteDatumImportJobsForUser(any(), any(), anyBoolean());
	}

}
