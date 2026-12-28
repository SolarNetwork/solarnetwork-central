/* ==================================================================
 * DaoDatumImportBiz_PreviewTests.java - 29/12/2026 6:02:18 pm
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.scheduling.TaskScheduler;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.dao.SecurityTokenDao;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.domain.GeneralNodeDatum;
import net.solarnetwork.central.datum.imp.biz.DatumImportInputFormatService;
import net.solarnetwork.central.datum.imp.biz.DatumImportInputFormatService.ImportContext;
import net.solarnetwork.central.datum.imp.biz.dao.DaoDatumImportBiz;
import net.solarnetwork.central.datum.imp.dao.DatumImportJobInfoDao;
import net.solarnetwork.central.datum.imp.domain.BasicConfiguration;
import net.solarnetwork.central.datum.imp.domain.BasicDatumImportPreviewRequest;
import net.solarnetwork.central.datum.imp.domain.BasicInputConfiguration;
import net.solarnetwork.central.datum.imp.domain.DatumImportJobInfo;
import net.solarnetwork.central.datum.imp.domain.DatumImportResult;
import net.solarnetwork.central.datum.imp.domain.DatumImportState;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.domain.BasicSolarNodeOwnership;
import net.solarnetwork.central.domain.SolarNodeOwnership;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.dao.BulkLoadingDao.LoadingContext;

/**
 * Test cases for how the {@link DaoDatumImportBiz} class reads the data of a
 * preview, compared to an import.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoDatumImportBiz_PreviewTests {

	private static final Long TEST_USER_ID = -1L;
	private static final Long TEST_NODE_ID = -2L;
	private static final String TEST_SERVICE_ID = "test.service";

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
	private LoadingContext<GeneralNodeDatum> loadingContext;

	@Mock
	private DatumImportInputFormatService inputService;

	@Mock
	private ImportContext importContext;

	@Mock
	private Future<DatumImportResult> future;

	@Captor
	private ArgumentCaptor<Callable<DatumImportResult>> taskCaptor;

	private DaoDatumImportBiz biz;

	@BeforeEach
	public void setup() {
		biz = new DaoDatumImportBiz(Clock.systemUTC(), userEventAppenderBiz, scheduler, executor,
				nodeOwnershipDao, securityTokenDao, jobInfoDao, datumDao);
		biz.setInputServices(List.of(inputService));
		given(inputService.getId()).willReturn(TEST_SERVICE_ID);
		given(nodeOwnershipDao.ownershipsForUserId(TEST_USER_ID))
				.willReturn(new SolarNodeOwnership[] { new BasicSolarNodeOwnership(TEST_NODE_ID,
						TEST_USER_ID, "NZ", ZoneOffset.UTC, false, false) });
	}

	private DatumImportJobInfo givenJob(DatumImportState state) {
		final var info = new DatumImportJobInfo(new UserUuidPK(TEST_USER_ID, UUID.randomUUID()),
				Instant.now());
		final var input = new BasicInputConfiguration(TEST_USER_ID);
		input.setServiceIdentifier(TEST_SERVICE_ID);
		final var config = new BasicConfiguration("Test", state == DatumImportState.Staged);
		config.setInputConfiguration(input);
		info.setConfig(config);
		info.setImportState(state);
		info.setMetadata(Map.of(DaoDatumImportBiz.EMPTY_INPUT_RESOURCE_META, true));
		given(jobInfoDao.get(info.id())).willReturn(info);
		return info;
	}

	@Test
	public void preview() throws Exception {
		// GIVEN
		final DatumImportJobInfo info = givenJob(DatumImportState.Staged);
		final var datum = new GeneralNodeDatum(TEST_NODE_ID, Instant.now(), "source");
		given(importContext.iterator()).willReturn(List.of(datum).iterator());
		given(inputService.createPreviewContext(any(), any(), any())).willReturn(importContext);

		// WHEN
		final var result = biz.previewStagedImportRequest(
				new BasicDatumImportPreviewRequest(TEST_USER_ID, info.id().getUuid().toString(), 10))
				.get(10, TimeUnit.SECONDS);

		// THEN
		// @formatter:off
		and.then(result)
			.as("Datum of preview context returned")
			.hasSize(1)
			;

		then(inputService).should(never()).createImportContext(any(), any(), any());
		then(importContext).should().close();
		then(datumDao).shouldHaveNoInteractions();
		then(userEventAppenderBiz).shouldHaveNoInteractions();
		// @formatter:on
	}

	@Test
	public void performImport() throws Exception {
		// GIVEN
		final DatumImportJobInfo info = givenJob(DatumImportState.Claimed);
		given(jobInfoDao.updateJobStatus(any())).willReturn(true);
		given(datumDao.createBulkLoadingContext(any(), any())).willReturn(loadingContext);
		given(importContext.iterator()).willReturn(List.<GeneralNodeDatum> of().iterator());
		given(inputService.createImportContext(any(), any(), any())).willReturn(importContext);
		given(executor.submit(ArgumentMatchers.<Callable<DatumImportResult>> any())).willReturn(future);

		// WHEN
		biz.performImport(info.id());
		then(executor).should().submit(taskCaptor.capture());
		final DatumImportResult result = taskCaptor.getValue().call();

		// THEN
		// @formatter:off
		and.then(result.isSuccess())
			.as("Import succeeded")
			.isTrue()
			;

		then(inputService).should(never()).createPreviewContext(any(), any(), any());
		// @formatter:on
	}

}
