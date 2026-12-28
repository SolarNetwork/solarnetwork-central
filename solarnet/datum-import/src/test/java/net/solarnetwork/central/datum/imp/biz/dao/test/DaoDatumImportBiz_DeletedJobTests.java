/* ==================================================================
 * DaoDatumImportBiz_DeletedJobTests.java - 29/12/2026 10:35:18 am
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.atMost;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.scheduling.TaskScheduler;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.dao.SecurityTokenDao;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.domain.GeneralNodeDatum;
import net.solarnetwork.central.datum.imp.biz.DatumImportService;
import net.solarnetwork.central.datum.imp.biz.dao.DaoDatumImportBiz;
import net.solarnetwork.central.datum.imp.dao.DatumImportJobInfoDao;
import net.solarnetwork.central.datum.imp.domain.BasicConfiguration;
import net.solarnetwork.central.datum.imp.domain.BasicInputConfiguration;
import net.solarnetwork.central.datum.imp.domain.DatumImportJobInfo;
import net.solarnetwork.central.datum.imp.domain.DatumImportResource;
import net.solarnetwork.central.datum.imp.domain.DatumImportResult;
import net.solarnetwork.central.datum.imp.domain.DatumImportState;
import net.solarnetwork.central.datum.imp.domain.InputConfiguration;
import net.solarnetwork.central.datum.imp.support.BaseDatumImportInputFormatService;
import net.solarnetwork.central.datum.imp.support.BaseDatumImportInputFormatServiceImportContext;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.domain.BasicSolarNodeOwnership;
import net.solarnetwork.central.domain.LogEventInfo;
import net.solarnetwork.central.domain.SolarNodeOwnership;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.dao.BulkLoadingDao.LoadingContext;
import net.solarnetwork.service.ProgressListener;
import net.solarnetwork.settings.SettingSpecifier;

/**
 * Test cases for jobs that are deleted while the {@link DaoDatumImportBiz}
 * class performs them.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
@Timeout(value = 30, unit = TimeUnit.SECONDS)
public class DaoDatumImportBiz_DeletedJobTests {

	private static final Long TEST_USER_ID = -1L;
	private static final Long TEST_NODE_ID = -2L;
	private static final int DATUM_COUNT = 20;
	private static final String DELETED_MESSAGE = "Import cancelled, because the job was deleted.";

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
	private Future<DatumImportResult> future;

	@Captor
	private ArgumentCaptor<Callable<DatumImportResult>> taskCaptor;

	@Captor
	private ArgumentCaptor<LogEventInfo> eventCaptor;

	private CountDownLatch progressUpdates;
	private DaoDatumImportBiz biz;

	@BeforeEach
	public void setup() {
		biz = new DaoDatumImportBiz(Clock.systemUTC(), userEventAppenderBiz, scheduler, executor,
				nodeOwnershipDao, securityTokenDao, jobInfoDao, datumDao);
		biz.setInputServices(List.of(new TestInputService()));
		given(nodeOwnershipDao.ownershipsForUserId(TEST_USER_ID))
				.willReturn(new SolarNodeOwnership[] { new BasicSolarNodeOwnership(TEST_NODE_ID,
						TEST_USER_ID, "NZ", ZoneOffset.UTC, false, false) });
		given(datumDao.createBulkLoadingContext(any(), any())).willReturn(loadingContext);
		given(loadingContext.getCommittedCount()).willReturn(7L);
	}

	/**
	 * An input service that waits for two progress updates after the 2nd datum.
	 *
	 * <p>
	 * Updates are saved one after the other in a different thread, so by the
	 * start of the 2nd one the result of the 1st one has been handled.
	 * </p>
	 */
	private class TestInputService extends BaseDatumImportInputFormatService {

		private TestInputService() {
			super("test.service");
		}

		@Override
		public ImportContext createImportContext(InputConfiguration config, DatumImportResource resource,
				@Nullable ProgressListener<DatumImportService> progressListener) throws IOException {
			return new BaseDatumImportInputFormatServiceImportContext(config, resource,
					progressListener) {

				@Override
				public Iterator<GeneralNodeDatum> iterator() {
					return new Iterator<>() {

						private int count = 0;

						@Override
						public boolean hasNext() {
							return count < DATUM_COUNT;
						}

						@Override
						public GeneralNodeDatum next() {
							count++;
							if ( count <= 2 ) {
								progressListener.progressChanged(TestInputService.this, count / 100.0);
							}
							if ( count == 2 ) {
								try {
									progressUpdates.await(10, TimeUnit.SECONDS);
								} catch ( InterruptedException e ) {
									throw new IllegalStateException(e);
								}
							}
							return new GeneralNodeDatum(TEST_NODE_ID, Instant.now(), "source");
						}
					};
				}
			};
		}

		@Override
		public String getDisplayName() {
			return "Test";
		}

		@Override
		public List<SettingSpecifier> getSettingSpecifiers() {
			return List.of();
		}

	}

	private DatumImportResult perform(int batchSize, boolean statusUpdated, boolean progressUpdated)
			throws Exception {
		final var info = new DatumImportJobInfo(new UserUuidPK(TEST_USER_ID, UUID.randomUUID()),
				Instant.now());
		final var config = new BasicConfiguration("Test", false, batchSize);
		final var input = new BasicInputConfiguration(TEST_USER_ID);
		input.setServiceIdentifier("test.service");
		config.setInputConfiguration(input);
		info.setConfig(config);
		info.setImportState(DatumImportState.Claimed);
		info.setMetadata(Map.of(DaoDatumImportBiz.EMPTY_INPUT_RESOURCE_META, true));
		given(jobInfoDao.get(info.id())).willReturn(info);
		given(jobInfoDao.updateJobStatus(any())).willReturn(statusUpdated);

		progressUpdates = new CountDownLatch(2);
		lenient().when(jobInfoDao.updateJobProgress(eq(info.id()), anyDouble(), anyLong()))
				.thenAnswer(_ -> {
					progressUpdates.countDown();
					return progressUpdated;
				});

		given(executor.submit(ArgumentMatchers.<Callable<DatumImportResult>> any())).willReturn(future);
		biz.performImport(info.id());
		then(executor).should().submit(taskCaptor.capture());
		return taskCaptor.getValue().call();
	}

	private void thenStopped(DatumImportResult result) {
		// @formatter:off
		and.then(result)
			.as("Import stopped")
			.returns(false, from(DatumImportResult::isSuccess))
			.as("Message says why")
			.returns(DELETED_MESSAGE, from(DatumImportResult::getMessage))
			.as("Count of datum that were saved")
			.returns(7L, from(DatumImportResult::getLoadedCount))
			;

		then(loadingContext).should(atMost(2)).load(any());
		then(loadingContext).should().close();

		then(userEventAppenderBiz).should(atLeastOnce()).addEvent(eq(TEST_USER_ID), eventCaptor.capture());
		and.then(eventCaptor.getValue())
			.as("Event says why")
			.returns(DELETED_MESSAGE, from(LogEventInfo::getMessage))
			;
		// @formatter:on
		thenNotSavedAgain();
	}

	private void thenNotSavedAgain() {
		then(jobInfoDao).should(never()).save(any());
	}

	@Test
	public void deleted_duringImport() throws Exception {
		// WHEN
		final DatumImportResult result = perform(0, true, false);

		// THEN
		thenStopped(result);
		then(loadingContext).should(never()).commit();
	}

	@Test
	public void deleted_duringImport_batches() throws Exception {
		// WHEN
		final DatumImportResult result = perform(5, true, false);

		// THEN
		thenStopped(result);
		then(loadingContext).should(never()).commit();
	}

	@Test
	public void deleted_duringImport_noTransaction() throws Exception {
		// WHEN
		final DatumImportResult result = perform(1, true, false);

		// THEN
		thenStopped(result);

		// the datum were saved already, and the commit saves their statistics
		final InOrder order = Mockito.inOrder(loadingContext);
		then(loadingContext).should(order).commit();
		then(loadingContext).should(order).close();
	}

	@Test
	public void deleted_beforeImport() throws Exception {
		// WHEN
		final DatumImportResult result = perform(0, false, true);

		// THEN
		thenStopped(result);
		then(loadingContext).should(never()).commit();
	}

	@Test
	public void notDeleted() throws Exception {
		// WHEN
		final DatumImportResult result = perform(0, true, true);

		// THEN
		and.then(result).as("Import completed").returns(true, from(DatumImportResult::isSuccess));
		then(loadingContext).should(times(DATUM_COUNT)).load(any());
		then(loadingContext).should().commit();
		then(jobInfoDao).should(times(2)).updateJobStatus(any());
		thenNotSavedAgain();
	}

}
