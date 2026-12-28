/* ==================================================================
 * DaoDatumImportBiz_DeleteFilesTests.java - 29/12/2026 11:20:42 am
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

import static java.util.concurrent.CompletableFuture.completedFuture;
import static java.util.concurrent.CompletableFuture.failedFuture;
import static org.assertj.core.api.BDDAssertions.and;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.scheduling.TaskScheduler;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.dao.SecurityTokenDao;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.imp.biz.dao.DaoDatumImportBiz;
import net.solarnetwork.central.datum.imp.dao.DatumImportJobInfoDao;
import net.solarnetwork.central.datum.imp.domain.DatumImportJobInfo;
import net.solarnetwork.central.datum.imp.domain.DatumImportState;
import net.solarnetwork.central.datum.imp.domain.DatumImportStatus;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.service.ResourceStorageService;

/**
 * Test cases for the data files of jobs that are deleted with the
 * {@link DaoDatumImportBiz} class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
@Timeout(value = 20, unit = TimeUnit.SECONDS)
public class DaoDatumImportBiz_DeleteFilesTests {

	private static final Long TEST_USER_ID = 1L;
	private static final Long TEST_USER_ID_2 = 2L;

	@TempDir
	private Path workDir;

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
	private ResourceStorageService resourceStorageService;

	@Captor
	private ArgumentCaptor<Iterable<String>> pathsCaptor;

	private DaoDatumImportBiz biz;

	@BeforeEach
	public void setup() {
		biz = new DaoDatumImportBiz(Clock.systemUTC(), userEventAppenderBiz, scheduler, executor,
				nodeOwnershipDao, securityTokenDao, jobInfoDao, datumDao);
		biz.setWorkDirectory(workDir.toFile());
	}

	private Path givenFile(Long userId, UUID jobId) throws IOException {
		return Files.writeString(workDir.resolve(userId + "-" + jobId), "test");
	}

	private void givenStorage(CompletableFuture<Set<String>> result) {
		biz.setResourceStorageService(resourceStorageService);
		given(resourceStorageService.isConfigured()).willReturn(true);
		given(resourceStorageService.deleteResources(any())).willReturn(result);
	}

	private Collection<DatumImportStatus> delete(UUID... jobIds) {
		return biz.deleteDatumImportJobsForUser(TEST_USER_ID,
				Set.of(List.of(jobIds).stream().map(UUID::toString).toArray(String[]::new)));
	}

	@Test
	public void fileDeleted() throws IOException {
		// GIVEN
		final UUID jobId = UUID.randomUUID();
		final Path file = givenFile(TEST_USER_ID, jobId);
		final Path otherJob = givenFile(TEST_USER_ID, UUID.randomUUID());
		final Path otherUser = givenFile(TEST_USER_ID_2, jobId);

		// WHEN
		delete(jobId);

		// THEN
		and.then(file).as("File of deleted job deleted").doesNotExist();
		and.then(otherJob).as("File of other job kept").exists();
		and.then(otherUser).as("File of other user kept").exists();
	}

	@Test
	public void filesDeletedFromStorage() throws IOException {
		// GIVEN
		final UUID jobId1 = UUID.randomUUID();
		final UUID jobId2 = UUID.randomUUID();
		final Path file1 = givenFile(TEST_USER_ID, jobId1);
		givenStorage(completedFuture(Set.of()));

		// WHEN
		delete(jobId1, jobId2);

		// THEN
		and.then(file1).as("Local file deleted").doesNotExist();
		then(resourceStorageService).should().deleteResources(pathsCaptor.capture());
		and.then(pathsCaptor.getValue()).as("Files of both jobs deleted from storage")
				.containsExactlyInAnyOrder(TEST_USER_ID + "-" + jobId1, TEST_USER_ID + "-" + jobId2);
	}

	@Test
	public void fileKept_jobNotDeleted() throws IOException {
		// GIVEN
		final var executing = new DatumImportJobInfo(new UserUuidPK(TEST_USER_ID, UUID.randomUUID()),
				Instant.now());
		executing.setImportState(DatumImportState.Executing);
		final UUID executingId = executing.id().getUuid();
		final UUID deletedId = UUID.randomUUID();
		final Path executingFile = givenFile(TEST_USER_ID, executingId);
		final Path deletedFile = givenFile(TEST_USER_ID, deletedId);
		givenStorage(completedFuture(Set.of()));

		// the executing job is still there after the delete
		given(jobInfoDao.findForUser(TEST_USER_ID, null)).willReturn(List.of(executing));

		// WHEN
		final Collection<DatumImportStatus> result = delete(executingId, deletedId);

		// THEN
		and.then(result).as("Executing job returned, as it was not deleted")
				.extracting(DatumImportStatus::getJobId).containsExactly(executingId.toString());
		and.then(executingFile).as("File of executing job kept").exists();
		and.then(deletedFile).as("File of deleted job deleted").doesNotExist();
		then(resourceStorageService).should().deleteResources(pathsCaptor.capture());
		and.then(pathsCaptor.getValue()).as("Only file of deleted job deleted from storage")
				.containsExactly(TEST_USER_ID + "-" + deletedId);
	}

	@Test
	public void nothingDeleted_storageNotCalled() throws IOException {
		// GIVEN
		final var executing = new DatumImportJobInfo(new UserUuidPK(TEST_USER_ID, UUID.randomUUID()),
				Instant.now());
		executing.setImportState(DatumImportState.Executing);
		given(jobInfoDao.findForUser(TEST_USER_ID, null)).willReturn(List.of(executing));
		biz.setResourceStorageService(resourceStorageService);

		// WHEN
		delete(executing.id().getUuid());

		// THEN
		then(resourceStorageService).should(never()).deleteResources(any());
	}

	@Test
	public void storageNotConfigured() throws IOException {
		// GIVEN
		final UUID jobId = UUID.randomUUID();
		final Path file = givenFile(TEST_USER_ID, jobId);
		biz.setResourceStorageService(resourceStorageService);
		given(resourceStorageService.isConfigured()).willReturn(false);

		// WHEN
		delete(jobId);

		// THEN
		and.then(file).as("Local file deleted").doesNotExist();
		then(resourceStorageService).should(never()).deleteResources(any());
	}

	@Test
	public void storageNotWaitedFor() throws IOException {
		// GIVEN
		final UUID jobId = UUID.randomUUID();
		givenStorage(new CompletableFuture<>()); // never completes

		// WHEN
		final Collection<DatumImportStatus> result = delete(jobId);

		// THEN
		and.then(result).as("Returned without waiting for storage").isEmpty();
		then(resourceStorageService).should().deleteResources(any());
	}

	@Test
	public void storageFails() throws IOException {
		// GIVEN
		final UUID jobId = UUID.randomUUID();
		givenStorage(failedFuture(new IOException("Test failure")));

		// WHEN
		final Collection<DatumImportStatus> result = delete(jobId);

		// THEN
		and.then(result).as("Job deleted, even if its file is not").isEmpty();

		// GIVEN
		given(resourceStorageService.deleteResources(any()))
				.willThrow(new IllegalStateException("Test failure"));

		// WHEN
		final Collection<DatumImportStatus> result2 = delete(jobId);

		// THEN
		and.then(result2).as("Job deleted, even if its file is not").isEmpty();
	}

}
