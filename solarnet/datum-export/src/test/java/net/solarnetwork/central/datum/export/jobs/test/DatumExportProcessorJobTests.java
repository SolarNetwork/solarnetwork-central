/* ==================================================================
 * DatumExportProcessorJobTests.java - 28/12/2026 6:30:00 pm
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

package net.solarnetwork.central.datum.export.jobs.test;

import static java.util.UUID.randomUUID;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import java.time.Instant;
import java.time.InstantSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.task.TaskRejectedException;
import net.solarnetwork.central.datum.export.biz.DatumExportBiz;
import net.solarnetwork.central.datum.export.dao.DatumExportTaskInfoDao;
import net.solarnetwork.central.datum.export.domain.BasicConfiguration;
import net.solarnetwork.central.datum.export.domain.DatumExportState;
import net.solarnetwork.central.datum.export.domain.DatumExportStatus;
import net.solarnetwork.central.datum.export.domain.DatumExportTaskInfo;
import net.solarnetwork.central.datum.export.jobs.DatumExportProcessorJob;

/**
 * Test cases for the {@link DatumExportProcessorJob} class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DatumExportProcessorJobTests {

	private static final Instant NOW = Instant.parse("2026-12-28T01:02:03Z");

	@Mock
	private DatumExportTaskInfoDao taskDao;

	@Mock
	private DatumExportBiz datumExportBiz;

	@Captor
	private ArgumentCaptor<DatumExportTaskInfo> taskCaptor;

	private DatumExportProcessorJob job;

	@BeforeEach
	public void setup() {
		job = new DatumExportProcessorJob(InstantSource.fixed(NOW), taskDao, datumExportBiz);
		job.setMaximumIterations(10);
	}

	private static DatumExportTaskInfo claimedTask() {
		final var task = new DatumExportTaskInfo(randomUUID());
		task.setUserId(randomLong());
		task.setConfig(new BasicConfiguration());
		task.setStatus(DatumExportState.Claimed);
		return task;
	}

	@Test
	public void run() {
		// GIVEN
		final var task1 = claimedTask();
		final var task2 = claimedTask();
		given(taskDao.claimQueuedTask()).willReturn(task1, task2, null);
		given(datumExportBiz.performExport(any())).willReturn(mock(DatumExportStatus.class));

		// WHEN
		job.run();

		// THEN
		then(datumExportBiz).should().performExport(task1);
		then(datumExportBiz).should().performExport(task2);
		then(taskDao).should(never()).save(any());
	}

	@Test
	public void run_stopRequested() {
		// GIVEN
		final var task = claimedTask();
		given(taskDao.claimQueuedTask()).willReturn(task);
		given(datumExportBiz.performExport(task)).willAnswer(_ -> {
			job.requestStop();
			return mock(DatumExportStatus.class);
		});

		// WHEN
		job.run();

		// THEN
		then(taskDao).should(times(1)).claimQueuedTask();
		then(taskDao).should(never()).save(any());
	}

	/**
	 * An export that is claimed during shutdown goes back to the queue, and
	 * nothing more is claimed.
	 */
	@Test
	public void run_rejected() {
		// GIVEN
		final var task = claimedTask();
		given(taskDao.claimQueuedTask()).willReturn(task);
		given(datumExportBiz.performExport(task)).willThrow(new TaskRejectedException("Shutting down"));

		// WHEN
		job.run();

		// THEN
		then(taskDao).should(times(1)).claimQueuedTask();
		then(taskDao).should().save(taskCaptor.capture());
		// @formatter:off
		and.then(taskCaptor.getValue())
			.as("Same task")
			.isSameAs(task)
			.as("Can be claimed again")
			.returns(DatumExportState.Queued, from(DatumExportTaskInfo::getStatus))
			.as("Not failed")
			.returns(null, from(DatumExportTaskInfo::getMessage))
			.as("Not completed")
			.returns(null, from(DatumExportTaskInfo::getCompleted))
			;
		// @formatter:on
	}

	/**
	 * An export that cannot start for another reason has failed, and has a
	 * completion date so that it is cleaned up.
	 */
	@Test
	public void run_failed() {
		// GIVEN
		final var task1 = claimedTask();
		final var task2 = claimedTask();
		given(taskDao.claimQueuedTask()).willReturn(task1, task2, null);
		given(datumExportBiz.performExport(task1)).willThrow(new IllegalStateException("Boom!"));
		given(datumExportBiz.performExport(task2)).willReturn(mock(DatumExportStatus.class));

		// WHEN
		job.run();

		// THEN
		then(datumExportBiz).should().performExport(task2);
		then(taskDao).should().save(taskCaptor.capture());
		// @formatter:off
		and.then(taskCaptor.getValue())
			.as("Failed task")
			.isSameAs(task1)
			.returns(DatumExportState.Completed, from(DatumExportTaskInfo::getStatus))
			.returns(false, from(DatumExportTaskInfo::getTaskSuccess))
			.returns("Boom!", from(DatumExportTaskInfo::getMessage))
			.as("Has completion date")
			.returns(NOW, from(DatumExportTaskInfo::getCompleted))
			;
		// @formatter:on
	}

}
