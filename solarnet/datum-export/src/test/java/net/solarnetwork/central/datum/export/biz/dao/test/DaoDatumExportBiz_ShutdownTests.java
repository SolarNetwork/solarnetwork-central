/* ==================================================================
 * DaoDatumExportBiz_ShutdownTests.java - 28/12/2026 6:30:00 pm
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

package net.solarnetwork.central.datum.export.biz.dao.test;

import static java.util.UUID.randomUUID;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import java.io.IOException;
import java.time.Instant;
import java.time.InstantSource;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.crypto.encrypt.Encryptors;
import net.solarnetwork.central.biz.InMemoryUserEventAppenderBiz;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.export.biz.DatumExportService;
import net.solarnetwork.central.datum.export.biz.dao.DaoDatumExportBiz;
import net.solarnetwork.central.datum.export.dao.DatumExportTaskInfoDao;
import net.solarnetwork.central.datum.export.domain.BasicConfiguration;
import net.solarnetwork.central.datum.export.domain.BasicDataConfiguration;
import net.solarnetwork.central.datum.export.domain.BasicDestinationConfiguration;
import net.solarnetwork.central.datum.export.domain.BasicOutputConfiguration;
import net.solarnetwork.central.datum.export.domain.Configuration;
import net.solarnetwork.central.datum.export.domain.DatumExportResource;
import net.solarnetwork.central.datum.export.domain.DatumExportState;
import net.solarnetwork.central.datum.export.domain.DatumExportStatus;
import net.solarnetwork.central.datum.export.domain.DatumExportTaskInfo;
import net.solarnetwork.central.datum.export.domain.DatumExportUserEvents;
import net.solarnetwork.central.datum.export.domain.ScheduleType;
import net.solarnetwork.central.datum.export.standard.CsvDatumExportOutputFormatService;
import net.solarnetwork.central.datum.export.support.BaseDatumExportDestinationService;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.dao.BasicBulkExportResult;
import net.solarnetwork.service.ProgressListener;
import net.solarnetwork.settings.SettingSpecifier;

/**
 * Test cases for what the {@link DaoDatumExportBiz} class does with exports
 * when it shuts down.
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
public class DaoDatumExportBiz_ShutdownTests implements DatumExportUserEvents {

	private static final long TIMEOUT_SECS = 30;

	@Mock
	private DatumExportTaskInfoDao taskDao;

	@Mock
	private DatumEntityDao datumDao;

	@Mock
	private TaskScheduler scheduler;

	private final CsvDatumExportOutputFormatService output = new CsvDatumExportOutputFormatService();
	private final BlockingDestinationService destination = new BlockingDestinationService();

	/** The states saved for each task, in order. */
	private final Map<UUID, List<DatumExportState>> savedStates = Collections
			.synchronizedMap(new HashMap<>());

	private InMemoryUserEventAppenderBiz events;
	private ThreadPoolTaskExecutor executor;
	private DaoDatumExportBiz service;

	@BeforeEach
	public void setup() {
		events = new InMemoryUserEventAppenderBiz();

		// one export runs at a time, and the others wait
		executor = new ThreadPoolTaskExecutor();
		executor.setCorePoolSize(1);
		executor.setMaxPoolSize(1);
		executor.initialize();

		lenient().when(taskDao.save(any())).thenAnswer(i -> {
			final DatumExportTaskInfo info = i.getArgument(0);
			savedStates.computeIfAbsent(info.id(), _ -> new ArrayList<>()).add(info.getStatus());
			return info.id();
		});

		service = new DaoDatumExportBiz(InstantSource.system(), events, taskDao, datumDao, scheduler,
				executor, Encryptors.noOpText(), List.of(output), List.of(destination), null);
	}

	@AfterEach
	public void teardown() {
		destination.finish.countDown();
		executor.shutdown();
	}

	private static final class BlockingDestinationService extends BaseDatumExportDestinationService {

		private final CountDownLatch started = new CountDownLatch(1);
		private final CountDownLatch finish = new CountDownLatch(1);

		private BlockingDestinationService() {
			super(randomString());
		}

		@Override
		public String getDisplayName() {
			return "Blocking";
		}

		@Override
		public List<SettingSpecifier> getSettingSpecifiers() {
			return List.of();
		}

		@Override
		public void export(Configuration config, Iterable<DatumExportResource> resources,
				Map<String, ?> runtimeProperties, ProgressListener<DatumExportService> progressListener)
				throws IOException {
			started.countDown();
			try {
				if ( !finish.await(TIMEOUT_SECS, TimeUnit.SECONDS) ) {
					throw new IOException("Timeout");
				}
			} catch ( InterruptedException e ) {
				throw new IOException("Interrupted", e);
			}
		}

	}

	private DatumExportTaskInfo request() {
		final var filter = new DatumFilterCommand();
		filter.setLocalStartDate(LocalDateTime.of(2026, 1, 1, 0, 0));
		filter.setLocalEndDate(LocalDateTime.of(2026, 1, 2, 0, 0));
		final var data = new BasicDataConfiguration();
		data.setDatumFilter(filter);
		final var out = new BasicOutputConfiguration();
		out.setServiceIdentifier(output.getId());
		final var dest = new BasicDestinationConfiguration();
		dest.setServiceIdentifier(destination.getId());
		final var config = new BasicConfiguration(randomString(), ScheduleType.Adhoc, 0);
		config.setDataConfiguration(data);
		config.setOutputConfiguration(out);
		config.setDestinationConfiguration(dest);

		final var request = new DatumExportTaskInfo(randomUUID());
		request.setUserId(randomLong());
		request.setExportDate(Instant.now());
		request.setConfig(config);
		request.setStatus(DatumExportState.Claimed);
		return request;
	}

	private List<Object> eventTaskIds(String message) {
		return events.getEvents().stream().filter(e -> message.equals(e.getMessage()))
				.map(e -> JsonUtils.getStringMap(e.getData()).get(CONFIG_ID_DATA_KEY)).toList();
	}

	@Test
	public void waitingExports_backToQueue() throws Exception {
		// GIVEN
		given(datumDao.bulkExport(any(), any())).willReturn(new BasicBulkExportResult(0));
		final var running = request();
		final var waiting1 = request();
		final var waiting2 = request();
		final DatumExportStatus runningStatus = service.performExport(running);
		then(destination.started.await(TIMEOUT_SECS, TimeUnit.SECONDS)).as("First export runs").isTrue();
		service.performExport(waiting1);
		service.performExport(waiting2);

		// WHEN
		service.serviceDidShutdown();
		destination.finish.countDown();
		runningStatus.get(TIMEOUT_SECS, TimeUnit.SECONDS);
		executor.submit(() -> {
			// wait for anything that is still in the executor
		}).get(TIMEOUT_SECS, TimeUnit.SECONDS);

		// THEN
		// @formatter:off
		then(savedStates)
			.as("Running export completes")
			.containsEntry(running.id(), List.of(DatumExportState.Executing, DatumExportState.Completed))
			.as("Waiting exports can be claimed again, and did not run")
			.containsEntry(waiting1.id(), List.of(DatumExportState.Queued))
			.containsEntry(waiting2.id(), List.of(DatumExportState.Queued))
			;
		then(eventTaskIds("Export datum"))
			.as("Only the export that started has a start event")
			.containsExactly(running.id().toString())
			;
		then(eventTaskIds("Export datum failed")).as("Nothing failed").isEmpty();
		// @formatter:on
	}

	private void thenRejected(DatumExportTaskInfo request) {
		// @formatter:off
		thenExceptionOfType(RejectedExecutionException.class)
			.as("The caller can try it again later")
			.isThrownBy(() -> service.performExport(request))
			;
		then(events.getEvents()).as("No events for an export that did not start").isEmpty();
		then(savedStates).as("Left to the caller").isEmpty();
		then(service.statusForJob(request.id().toString())).as("Not known").isNull();
		// @formatter:on
	}

	@Test
	public void performExport_afterShutdown() {
		// GIVEN
		service.serviceDidShutdown();

		thenRejected(request());
	}

	@Test
	public void performExport_executorShutdown() {
		// GIVEN
		executor.shutdown();

		thenRejected(request());
	}

}
