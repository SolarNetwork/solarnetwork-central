/* ==================================================================
 * DaoDatumImportBiz_StatusTests.java - 29/12/2026 8:10:12 am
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

package net.solarnetwork.central.datum.imp.biz.dao.test;

import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.InstanceOfAssertFactories.map;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.test.util.ReflectionTestUtils;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.dao.SecurityTokenDao;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.imp.biz.DatumImportInputFormatService;
import net.solarnetwork.central.datum.imp.biz.DatumImportValidationException;
import net.solarnetwork.central.datum.imp.biz.dao.DaoDatumImportBiz;
import net.solarnetwork.central.datum.imp.dao.DatumImportJobInfoDao;
import net.solarnetwork.central.datum.imp.domain.BasicConfiguration;
import net.solarnetwork.central.datum.imp.domain.BasicInputConfiguration;
import net.solarnetwork.central.datum.imp.domain.DatumImportJobInfo;
import net.solarnetwork.central.datum.imp.domain.DatumImportResult;
import net.solarnetwork.central.datum.imp.domain.DatumImportState;
import net.solarnetwork.central.datum.imp.domain.DatumImportStatus;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.domain.LogEventInfo;
import net.solarnetwork.central.domain.UserUuidPK;

/**
 * Test cases for the job statuses of the {@link DaoDatumImportBiz} class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoDatumImportBiz_StatusTests {

	private static final Long TEST_USER_ID = -1L;
	private static final Long TEST_USER_ID_2 = -2L;

	@Mock
	private UserEventAppenderBiz userEventAppenderBiz;

	@Mock
	private TaskScheduler scheduler;

	@Mock
	private AsyncTaskExecutor executor;

	@Mock
	private SolarNodeOwnershipDao nodeOwnershipDao;

	@Mock
	private SecurityTokenDao securityTokenDao;

	@Mock
	private DatumImportJobInfoDao jobInfoDao;

	@Mock
	private DatumEntityDao datumDao;

	@Mock
	private Future<DatumImportResult> future;

	@Captor
	private ArgumentCaptor<Callable<DatumImportResult>> taskCaptor;

	@Captor
	private ArgumentCaptor<LogEventInfo> eventCaptor;

	private DaoDatumImportBiz biz;

	@BeforeEach
	public void setup() {
		biz = new DaoDatumImportBiz(Clock.systemUTC(), userEventAppenderBiz, scheduler, executor,
				nodeOwnershipDao, securityTokenDao, jobInfoDao, datumDao);
	}

	private DatumImportJobInfo givenJob(Long userId, DatumImportState state) {
		final var info = new DatumImportJobInfo(new UserUuidPK(userId, UUID.randomUUID()),
				Instant.now());
		info.setConfig(new BasicConfiguration("Test", true));
		info.setImportState(state);
		lenient().when(jobInfoDao.get(info.id())).thenReturn(info);
		return info;
	}

	private DatumImportStatus status(DatumImportJobInfo info) {
		return biz.datumImportJobStatusForUser(info.getUserId(), jobId(info));
	}

	private static String jobId(DatumImportJobInfo info) {
		return info.id().getUuid().toString();
	}

	@ParameterizedTest
	@EnumSource(DatumImportState.class)
	public void flagsFollowState(DatumImportState state) {
		// GIVEN
		final DatumImportJobInfo info = givenJob(TEST_USER_ID, state);
		given(jobInfoDao.findForUser(TEST_USER_ID, null)).willReturn(List.of(info));

		// WHEN
		final DatumImportStatus viewed = status(info);
		final var listed = biz.datumImportJobStatusesForUser(TEST_USER_ID, null);

		// THEN
		final boolean cancelled = state == DatumImportState.Retracted;
		final boolean done = cancelled || state == DatumImportState.Completed;
		// @formatter:off
		and.then(listed)
			.as("Job listed")
			.hasSize(1)
			.first()
			.as("Done if completed or retracted")
			.returns(done, from(DatumImportStatus::isDone))
			.as("Cancelled if retracted")
			.returns(cancelled, from(DatumImportStatus::isCancelled))
			;
		and.thenObject(viewed)
			.as("Done if completed or retracted")
			.returns(done, from(DatumImportStatus::isDone))
			.as("Cancelled if retracted")
			.returns(cancelled, from(DatumImportStatus::isCancelled))
			;
		// @formatter:on
	}

	@Test
	public void flagsFollowState_changedElsewhere() {
		// GIVEN
		final DatumImportJobInfo info = givenJob(TEST_USER_ID, DatumImportState.Queued);
		final DatumImportStatus before = status(info);

		// the job is performed by a different application
		final var completed = new DatumImportJobInfo(info.id(), info.getImportDate());
		completed.setImportState(DatumImportState.Completed);
		given(jobInfoDao.get(info.id())).willReturn(completed);

		// WHEN
		final DatumImportStatus after = status(info);

		// THEN
		// @formatter:off
		and.thenObject(before)
			.as("Job was not done")
			.returns(false, from(DatumImportStatus::isDone))
			;
		and.thenObject(after)
			.as("Job state updated")
			.returns(DatumImportState.Completed, from(DatumImportStatus::getJobState))
			.as("Job is done")
			.returns(true, from(DatumImportStatus::isDone))
			.as("Job is not cancelled")
			.returns(false, from(DatumImportStatus::isCancelled))
			;
		// @formatter:on
	}

	@Test
	public void completedResult() throws Exception {
		// GIVEN
		final DatumImportJobInfo info = givenJob(TEST_USER_ID, DatumImportState.Completed);
		info.setCompleted(Instant.now().truncatedTo(ChronoUnit.MILLIS));
		info.setJobSuccess(true);
		info.setLoadedCount(5);
		info.setMessage("Loaded 5 datum.");

		// WHEN
		final DatumImportResult result = status(info).get(1, TimeUnit.SECONDS);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Success from job")
			.returns(true, from(DatumImportResult::isSuccess))
			.as("Loaded count from job")
			.returns(5L, from(DatumImportResult::getLoadedCount))
			.as("Message from job")
			.returns("Loaded 5 datum.", from(DatumImportResult::getMessage))
			.as("Completion date from job")
			.returns(info.getCompleted(), from(DatumImportResult::getCompletionDate))
			;
		// @formatter:on
	}

	@Test
	public void retractedResult() {
		// GIVEN
		final DatumImportJobInfo info = givenJob(TEST_USER_ID, DatumImportState.Retracted);

		// THEN
		and.thenThrownBy(() -> status(info).get(1, TimeUnit.SECONDS))
				.as("Retracted job has no result, as it was cancelled")
				.isInstanceOf(CancellationException.class);
	}

	@Test
	public void delete_otherJobsNotCancelled() {
		// GIVEN
		final DatumImportJobInfo job1 = givenJob(TEST_USER_ID, DatumImportState.Staged);
		final DatumImportJobInfo job2 = givenJob(TEST_USER_ID, DatumImportState.Queued);
		final DatumImportJobInfo job3 = givenJob(TEST_USER_ID_2, DatumImportState.Queued);
		final List<DatumImportStatus> before = List.of(status(job2), status(job3));

		// WHEN
		status(job1);
		biz.deleteDatumImportJobsForUser(TEST_USER_ID, Set.of(jobId(job1)));

		// THEN
		for ( List<DatumImportStatus> statuses : List.of(before, List.of(status(job2), status(job3))) ) {
			// @formatter:off
			and.then(statuses)
				.allSatisfy(s -> {
					and.thenObject(s)
						.as("Other job is not cancelled")
						.returns(false, from(DatumImportStatus::isCancelled))
						.as("Other job is not done")
						.returns(false, from(DatumImportStatus::isDone))
						;
				})
				;
			// @formatter:on
		}
	}

	private DatumImportJobInfo givenPerformedJob() {
		final DatumImportJobInfo info = givenJob(TEST_USER_ID, DatumImportState.Claimed);
		given(executor.submit(ArgumentMatchers.<Callable<DatumImportResult>> any())).willReturn(future);
		biz.performImport(info.id());
		return info;
	}

	@Test
	public void delete_otherPerformedJobNotCancelled() {
		// GIVEN
		givenPerformedJob();
		final DatumImportJobInfo job = givenJob(TEST_USER_ID, DatumImportState.Staged);

		// WHEN
		biz.deleteDatumImportJobsForUser(TEST_USER_ID, Set.of(jobId(job)), true);

		// THEN
		then(future).should(never()).cancel(anyBoolean());
	}

	@Test
	public void delete_performedJobNotCancelledWithoutForce() {
		// GIVEN
		final DatumImportJobInfo job = givenPerformedJob();

		// WHEN
		biz.deleteDatumImportJobsForUser(TEST_USER_ID, Set.of(jobId(job)));

		// THEN
		then(future).should(never()).cancel(anyBoolean());
	}

	@Test
	public void delete_performedJobCancelledWithForce() {
		// GIVEN
		final DatumImportJobInfo job = givenPerformedJob();

		// WHEN
		biz.deleteDatumImportJobsForUser(TEST_USER_ID, Set.of(jobId(job)), true);

		// THEN
		then(future).should().cancel(true);
	}

	private static List<Arguments> failures() {
		final var cause = new IllegalStateException("Cause.");
		final var wrappedCause = new RuntimeException("Not shown.", cause);
		final String line = "; line 2; <span class=\"input-line\">a,b</span>";
		// @formatter:off
		return List.of(
				  arguments(new DatumImportValidationException("Problem."), "Problem.")
				, arguments(new DatumImportValidationException("Problem.", null, 2L, "a,b"), "Problem." + line)
				, arguments(new DatumImportValidationException("Problem.", cause, 2L, "a,b"), "Problem. Cause." + line)
				, arguments(new DatumImportValidationException("Problem.", wrappedCause, 2L, "a,b"), "Problem. Cause." + line)
				, arguments(new DatumImportValidationException("Problem.", new NullPointerException(), 2L, "a,b"), "Problem." + line)
				, arguments(new IllegalArgumentException("Problem."), "Problem.")
				, arguments(new RuntimeException("Not shown.", cause), "Cause.")
				);
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("failures")
	public void failedMessage(Exception failure, String expected) throws Exception {
		// GIVEN
		final var service = mock(DatumImportInputFormatService.class);
		given(service.getId()).willReturn("test.service");
		given(service.createImportContext(any(), any(), any())).willThrow(failure);
		biz.setInputServices(List.of(service));

		final DatumImportJobInfo info = givenJob(TEST_USER_ID, DatumImportState.Claimed);
		final var input = new BasicInputConfiguration(TEST_USER_ID);
		input.setServiceIdentifier("test.service");
		final var config = new BasicConfiguration("Test", false);
		config.setInputConfiguration(input);
		info.setConfig(config);
		info.setMetadata(Map.of(DaoDatumImportBiz.EMPTY_INPUT_RESOURCE_META, true));
		given(executor.submit(ArgumentMatchers.<Callable<DatumImportResult>> any())).willReturn(future);
		biz.performImport(info.id());
		then(executor).should().submit(taskCaptor.capture());

		// WHEN
		final DatumImportResult result = taskCaptor.getValue().call();

		// THEN
		// @formatter:off
		and.then(result)
			.as("Import failed")
			.returns(false, from(DatumImportResult::isSuccess))
			.as("Message has each problem once")
			.returns(expected, from(DatumImportResult::getMessage))
			;

		then(userEventAppenderBiz).should(atLeastOnce()).addEvent(eq(TEST_USER_ID), eventCaptor.capture());
		and.then(eventCaptor.getValue())
			.as("Error event has same message")
			.returns(expected, from(LogEventInfo::getMessage))
			;
		// @formatter:on
	}

	@Test
	public void onlyPerformedJobsKeptInMemory() {
		// GIVEN
		final DatumImportJobInfo queued = givenJob(TEST_USER_ID, DatumImportState.Queued);
		final DatumImportJobInfo completed = givenJob(TEST_USER_ID, DatumImportState.Completed);
		given(jobInfoDao.findForUser(TEST_USER_ID, null)).willReturn(List.of(queued, completed));
		final DatumImportJobInfo performed = givenPerformedJob();

		// WHEN
		status(queued);
		biz.datumImportJobStatusesForUser(TEST_USER_ID, null);

		// THEN
		// @formatter:off
		and.then(ReflectionTestUtils.getField(biz, "taskMap"))
			.asInstanceOf(map(UserUuidPK.class, DatumImportStatus.class))
			.as("Only the job performed here is kept in memory")
			.containsOnlyKeys(performed.id())
			;
		// @formatter:on
	}

}
