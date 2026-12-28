/* ==================================================================
 * DaoDatumExportBiz_FailureTests.java - 28/12/2026 11:00:00 pm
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
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.assertj.core.api.InstanceOfAssertFactories.map;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import java.io.EOFException;
import java.io.IOException;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.scheduling.TaskScheduler;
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
import net.solarnetwork.central.datum.export.domain.DatumExportResult;
import net.solarnetwork.central.datum.export.domain.DatumExportTaskInfo;
import net.solarnetwork.central.datum.export.domain.DatumExportUserEvents;
import net.solarnetwork.central.datum.export.domain.ScheduleType;
import net.solarnetwork.central.datum.export.standard.CsvDatumExportOutputFormatService;
import net.solarnetwork.central.datum.export.support.BaseDatumExportDestinationService;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.domain.UserEvent;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.dao.BasicBulkExportResult;
import net.solarnetwork.service.ProgressListener;
import net.solarnetwork.settings.SettingSpecifier;

/**
 * Test cases for exports that fail with the {@link DaoDatumExportBiz} class.
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
public class DaoDatumExportBiz_FailureTests implements DatumExportUserEvents {

	/** What an event says, instead of the details of an internal error. */
	private static final String INTERNAL_ERROR = "The datum could not be exported because of an internal error.";

	@Mock
	private DatumExportTaskInfoDao taskDao;

	@Mock
	private DatumEntityDao datumDao;

	@Mock
	private TaskScheduler scheduler;

	private final CsvDatumExportOutputFormatService output = new CsvDatumExportOutputFormatService();

	private InMemoryUserEventAppenderBiz events;
	private FailingDestinationService destination;

	@BeforeEach
	public void setup() {
		events = new InMemoryUserEventAppenderBiz();
		destination = new FailingDestinationService();
	}

	private static final class FailingDestinationService extends BaseDatumExportDestinationService {

		private @Nullable IOException exception;

		private FailingDestinationService() {
			super(randomString());
		}

		@Override
		public String getDisplayName() {
			return "Failing";
		}

		@Override
		public List<SettingSpecifier> getSettingSpecifiers() {
			return List.of();
		}

		@Override
		public void export(Configuration config, Iterable<DatumExportResource> resources,
				Map<String, ?> runtimeProperties, ProgressListener<DatumExportService> progressListener)
				throws IOException {
			if ( exception != null ) {
				throw exception;
			}
		}

	}

	private DaoDatumExportBiz service(AsyncTaskExecutor executor) {
		return new DaoDatumExportBiz(InstantSource.system(), events, taskDao, datumDao, scheduler,
				executor, Encryptors.noOpText(), List.of(output), List.of(destination), null);
	}

	/** Get a request that works. */
	private DatumExportTaskInfo request() {
		final var filter = new DatumFilterCommand();
		filter.setNodeId(randomLong());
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
		request.setTokenId(randomString());
		request.setExportDate(Instant.now());
		request.setConfig(config);
		return request;
	}

	private void thenFails(DatumExportTaskInfo request, String message) {
		thenFails(request, message, message);
	}

	private void thenFails(DatumExportTaskInfo request, String message, String eventMessage) {
		// WHEN
		final var result = service(new SimpleAsyncTaskExecutor()).performExport(request);

		// THEN
		// @formatter:off
		then(result)
			.as("Export completes")
			.succeedsWithin(Duration.ofSeconds(30))
			.as("Export fails")
			.returns(false, from(DatumExportResult::isSuccess))
			.as("Task says why")
			.returns(message, from(DatumExportResult::getMessage))
			;
		// @formatter:on
		thenFailedEventGenerated(request, eventMessage, true);
	}

	private void thenFailedEventGenerated(DatumExportTaskInfo request, String message, boolean started) {
		// @formatter:off
		then(events.getEvents())
			.filteredOn(e -> !e.hasTag(PROGRESS_TAG))
			.as("Failed event generated, after a start event if the export started")
			.extracting(UserEvent::getMessage)
			.containsExactlyElementsOf(started
				? List.of("Export datum", "Export datum failed")
				: List.of("Export datum failed"))
			;
		then(events.getEvents().getLast())
			.as("Event for the owner of the export")
			.returns(request.getUserId(), from(UserEvent::getUserId))
			.as("Tagged as an error")
			.returns(DATUM_EXPORT_ERROR_TAGS.toArray(String[]::new), from(UserEvent::getTags))
			.extracting(e -> JsonUtils.getStringMap(e.getData()), map(String.class, Object.class))
			.as("Has the task, the token if there is one, and the reason")
			.isEqualTo(request.getTokenId() != null
				? Map.of(
						CONFIG_ID_DATA_KEY, request.id().toString(),
						TOKEN_ID_DATA_KEY, request.getTokenId(),
						MESSAGE_DATA_KEY, message)
				: Map.of(
						CONFIG_ID_DATA_KEY, request.id().toString(),
						MESSAGE_DATA_KEY, message))
			;
		// @formatter:on
	}

	@Test
	public void noDates() {
		// GIVEN
		final var request = request();
		final var data = new BasicDataConfiguration();
		data.setDatumFilter(new DatumFilterCommand());
		request.getConfig().setDataConfiguration(data);

		thenFails(request, "Adhoc export missing start or end date in data configuration");
	}

	@Test
	public void unknownOutput() {
		// GIVEN
		final var request = request();
		final var out = new BasicOutputConfiguration();
		out.setServiceIdentifier("not.an.output");
		request.getConfig().setOutputConfiguration(out);

		thenFails(request, "No output service available for identifier [not.an.output]");
	}

	@Test
	public void unknownDestination() {
		// GIVEN
		given(datumDao.bulkExport(any(), any())).willReturn(new BasicBulkExportResult(0));
		final var request = request();
		final var dest = new BasicDestinationConfiguration();
		dest.setServiceIdentifier("not.a.destination");
		request.getConfig().setDestinationConfiguration(dest);

		thenFails(request, "No destination service available for identifier [not.a.destination]");
	}

	@Test
	public void destinationError() {
		// GIVEN
		given(datumDao.bulkExport(any(), any())).willReturn(new BasicBulkExportResult(0));
		destination.exception = new IOException("Access denied");

		thenFails(request(), "IOException: Access denied");
	}

	@Test
	public void destinationError_noMessage() {
		// GIVEN
		given(datumDao.bulkExport(any(), any())).willReturn(new BasicBulkExportResult(0));
		destination.exception = new EOFException();

		thenFails(request(), "EOFException");
	}

	@Test
	public void noToken() {
		// GIVEN
		given(datumDao.bulkExport(any(), any())).willReturn(new BasicBulkExportResult(0));
		destination.exception = new IOException("Access denied");
		final var request = request();
		request.setTokenId(null);

		thenFails(request, "IOException: Access denied");
	}

	/**
	 * The event does not have the details of an error of the database.
	 */
	@Test
	public void databaseError() {
		// GIVEN
		given(datumDao.bulkExport(any(), any())).willThrow(new DataAccessResourceFailureException(
				"Query failed", new SQLException("relation \"foo\" does not exist")));

		thenFails(request(), "SQLException: relation \"foo\" does not exist", INTERNAL_ERROR);
	}

	@Test
	public void cannotStart() {
		// GIVEN
		final var request = request();
		final var service = service(new SimpleAsyncTaskExecutor() {

			private static final long serialVersionUID = 1L;

			@Override
			protected void doExecute(Runnable task) {
				throw new IllegalStateException("Boom!");
			}
		});

		// WHEN
		// @formatter:off
		thenExceptionOfType(IllegalStateException.class)
			.as("The caller handles the error")
			.isThrownBy(() -> service.performExport(request))
			;
		// @formatter:on

		// THEN
		thenFailedEventGenerated(request, INTERNAL_ERROR, false);
	}

}
