/* ==================================================================
 * DaoDatumImportBiz_StorageTests.java - 29/12/2026 1:15:06 pm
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

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.concurrent.CompletableFuture.completedFuture;
import static java.util.concurrent.CompletableFuture.failedFuture;
import static org.assertj.core.api.BDDAssertions.and;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.scheduling.TaskScheduler;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.dao.SecurityTokenDao;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumComponents;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumPK;
import net.solarnetwork.central.datum.imp.biz.DatumImportValidationException;
import net.solarnetwork.central.datum.imp.biz.dao.DaoDatumImportBiz;
import net.solarnetwork.central.datum.imp.dao.DatumImportJobInfoDao;
import net.solarnetwork.central.datum.imp.domain.BasicConfiguration;
import net.solarnetwork.central.datum.imp.domain.BasicDatumImportPreviewRequest;
import net.solarnetwork.central.datum.imp.domain.BasicDatumImportRequest;
import net.solarnetwork.central.datum.imp.domain.BasicInputConfiguration;
import net.solarnetwork.central.datum.imp.domain.DatumImportJobInfo;
import net.solarnetwork.central.datum.imp.domain.DatumImportState;
import net.solarnetwork.central.datum.imp.standard.BasicCsvDatumImportInputFormatService;
import net.solarnetwork.central.datum.imp.support.BasicDatumImportResource;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.domain.BasicSolarNodeOwnership;
import net.solarnetwork.central.domain.SolarNodeOwnership;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.service.ResourceStorageService;

/**
 * Test cases for the use of resource storage by the {@link DaoDatumImportBiz}
 * class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
@Timeout(value = 20, unit = TimeUnit.SECONDS)
public class DaoDatumImportBiz_StorageTests {

	private static final Long TEST_USER_ID = 1L;
	private static final Long TEST_NODE_ID = 2L;

	private static final String DATA = """
			node,source,date,i
			2,a,2026-12-01 01:00:00,"{""w"":1}"
			2,a,2026-12-01 02:00:00,"{""w"":2}"
			""";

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

	private DaoDatumImportBiz biz;

	@BeforeEach
	public void setup() {
		biz = new DaoDatumImportBiz(Clock.systemUTC(), userEventAppenderBiz, scheduler, executor,
				nodeOwnershipDao, securityTokenDao, jobInfoDao, datumDao);
		biz.setWorkDirectory(workDir.toFile());
		biz.setInputServices(List.of(new BasicCsvDatumImportInputFormatService()));
		biz.setResourceStorageService(resourceStorageService);
		lenient().when(resourceStorageService.isConfigured()).thenReturn(true);
		lenient().when(nodeOwnershipDao.ownershipsForUserId(TEST_USER_ID))
				.thenReturn(new SolarNodeOwnership[] { new BasicSolarNodeOwnership(TEST_NODE_ID,
						TEST_USER_ID, "NZ", ZoneOffset.UTC, false, false) });
	}

	private static BasicConfiguration config() {
		final var input = new BasicInputConfiguration(TEST_USER_ID);
		input.setServiceIdentifier(new BasicCsvDatumImportInputFormatService().getId());
		input.setTimeZoneId("UTC");
		final var result = new BasicConfiguration("Test", true);
		result.setInputConfiguration(input);
		return result;
	}

	private void submit() throws IOException {
		biz.submitDatumImportRequest(new BasicDatumImportRequest(config(), TEST_USER_ID),
				new BasicDatumImportResource(new ByteArrayResource(DATA.getBytes(UTF_8)), "text/csv"));
	}

	private void givenUpload(CompletableFuture<Boolean> result) {
		given(resourceStorageService.saveResource(anyString(), any(), anyBoolean(), any())).will(inv -> {
			and.then(inv.getArgument(1, Resource.class).getContentAsString(UTF_8))
					.as("Data available for upload").isEqualTo(DATA);
			return result;
		});
	}

	private void thenJobSaved() {
		then(jobInfoDao).should().save(any());
	}

	@Test
	public void submit_copyDeletedAfterUpload() throws IOException {
		// GIVEN
		givenUpload(completedFuture(true));

		// WHEN
		submit();

		// THEN
		thenJobSaved();
		and.then(workDir).as("Copy deleted, as the storage has the data").isEmptyDirectory();
	}

	@Test
	public void submit_slowUpload() throws IOException {
		// GIVEN
		final var upload = new CompletableFuture<Boolean>();
		givenUpload(upload);
		biz.setResourceStorageWaitMs(1);

		// WHEN
		submit();

		// THEN
		thenJobSaved();
		and.then(workDir).as("Copy kept while it is uploaded").isNotEmptyDirectory();

		// WHEN
		upload.complete(true);

		// THEN
		and.then(workDir).as("Copy deleted after the upload").isEmptyDirectory();
	}

	@Test
	public void submit_slowUpload_fails() throws IOException {
		// GIVEN
		final var upload = new CompletableFuture<Boolean>();
		givenUpload(upload);
		biz.setResourceStorageWaitMs(1);

		// WHEN
		submit();
		upload.completeExceptionally(new IOException("Test failure"));

		// THEN
		thenJobSaved();
		and.then(workDir).as("Copy kept, as the job has no other").isNotEmptyDirectory();
	}

	@Test
	public void submit_uploadNotWaitedFor() throws IOException {
		// GIVEN
		final var upload = new CompletableFuture<Boolean>();
		givenUpload(upload);
		biz.setResourceStorageWaitMs(0);

		// WHEN
		submit();
		upload.complete(true);

		// THEN
		thenJobSaved();
		and.then(workDir).as("Copy deleted after the upload").isEmptyDirectory();
	}

	@Test
	public void submit_uploadFails() {
		// GIVEN
		givenUpload(failedFuture(new IOException("Test failure")));

		// THEN
		and.thenThrownBy(this::submit).hasMessageContaining("Test failure");
		then(jobInfoDao).should(never()).save(any());
		and.then(workDir).as("Copy deleted, as there is no job").isEmptyDirectory();
	}

	@Test
	public void submit_uploadRefused() {
		// GIVEN
		givenUpload(completedFuture(false));

		// THEN
		and.thenThrownBy(this::submit).hasMessageContaining("Failed to save");
		then(jobInfoDao).should(never()).save(any());
		and.then(workDir).as("Copy deleted, as there is no job").isEmptyDirectory();
	}

	@Test
	public void submit_noStorage() throws IOException {
		// GIVEN
		biz.setResourceStorageService(null);

		// WHEN
		submit();

		// THEN
		thenJobSaved();
		and.then(workDir).as("Copy kept, as there is no other").isNotEmptyDirectory();
	}

	private DatumImportJobInfo givenStagedJob() {
		final var info = new DatumImportJobInfo(new UserUuidPK(TEST_USER_ID, UUID.randomUUID()),
				Instant.now());
		info.setConfig(config());
		info.setImportState(DatumImportState.Staged);
		given(jobInfoDao.get(info.id())).willReturn(info);
		return info;
	}

	private static String fileName(DatumImportJobInfo info) {
		return TEST_USER_ID + "-" + info.id().getUuid();
	}

	private void givenStored(DatumImportJobInfo info, Resource resource) {
		given(resourceStorageService.listResources(fileName(info)))
				.willReturn(completedFuture(List.of(resource)));
	}

	private FilterResults<GeneralNodeDatumComponents, GeneralNodeDatumPK> preview(
			DatumImportJobInfo info, int count) throws Exception {
		return biz.previewStagedImportRequest(
				new BasicDatumImportPreviewRequest(TEST_USER_ID, info.id().getUuid().toString(), count))
				.get();
	}

	private void thenPreviewed(FilterResults<GeneralNodeDatumComponents, GeneralNodeDatumPK> result,
			int count) {
		and.then(result).as("Datum previewed").hasSize(count);
	}

	@Test
	public void preview_fromStorage() throws Exception {
		// GIVEN
		final DatumImportJobInfo info = givenStagedJob();
		givenStored(info, new ByteArrayResource(DATA.getBytes(UTF_8)));

		// THEN
		thenPreviewed(preview(info, 10), 2);
		and.then(workDir).as("No copy left").isEmptyDirectory();

		// a preview that does not read all data
		thenPreviewed(preview(info, 1), 1);
		and.then(workDir).as("No copy left").isEmptyDirectory();
	}

	@Test
	public void preview_fromStorage_fails() {
		// GIVEN
		final DatumImportJobInfo info = givenStagedJob();
		givenStored(info, new ByteArrayResource(DATA.replace("02:00", "no").getBytes(UTF_8)));

		// THEN
		and.thenThrownBy(() -> preview(info, 10))
				.hasCauseInstanceOf(DatumImportValidationException.class);
		and.then(workDir).as("No copy left").isEmptyDirectory();
	}

	@Test
	public void preview_fromStorage_atTheSameTime() throws Exception {
		// GIVEN
		final DatumImportJobInfo info = givenStagedJob();
		givenStored(info, new ByteArrayResource(DATA.getBytes(UTF_8)) {

			private boolean first = true;

			@Override
			public InputStream getInputStream() throws IOException {
				if ( first ) {
					first = false;
					try {
						thenPreviewed(preview(info, 10), 2);
					} catch ( Exception e ) {
						throw new IOException(e);
					}
				}
				return super.getInputStream();
			}
		});

		// THEN
		thenPreviewed(preview(info, 10), 2);
		and.then(workDir).as("No copy left").isEmptyDirectory();
	}

	@Test
	public void preview_localCopy() throws Exception {
		// GIVEN
		final DatumImportJobInfo info = givenStagedJob();
		final Path file = Files.writeString(workDir.resolve(fileName(info)), DATA);

		// THEN
		thenPreviewed(preview(info, 10), 2);
		and.then(file).as("Copy of the job kept").exists();
		then(resourceStorageService).should(never()).listResources(any());
	}

}
