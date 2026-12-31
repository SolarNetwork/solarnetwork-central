/* ==================================================================
 * DaoCloudDatumStreamPollServiceTests.java - 11/10/2024 7:12:23 am
 *
 * Copyright 2024 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.c2c.biz.impl.test;

import static java.time.Instant.now;
import static java.time.ZoneOffset.UTC;
import static net.solarnetwork.central.c2c.biz.impl.DaoCloudDatumStreamPollService.DEFAULT_DATUM_STREAM_SETTINGS;
import static net.solarnetwork.central.datum.domain.DatumValidationType.TIME_GAP_VALIDATION_TYPE;
import static net.solarnetwork.central.domain.BasicClaimableJobState.Claimed;
import static net.solarnetwork.central.domain.BasicClaimableJobState.Completed;
import static net.solarnetwork.central.domain.BasicClaimableJobState.Executing;
import static net.solarnetwork.central.domain.BasicClaimableJobState.Queued;
import static net.solarnetwork.central.test.CommonTestUtils.RNG;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.domain.datum.DatumId.nodeId;
import static net.solarnetwork.util.DateUtils.ISO_DATE_TIME_ALT_UTC;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.within;
import static org.assertj.core.api.InstanceOfAssertFactories.map;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.internal.verification.VerificationModeFactory.times;
import java.net.URI;
import java.net.UnknownHostException;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.Period;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.encrypt.Encryptors;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.c2c.biz.CloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.DaoCloudDatumStreamPollService;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamConfigurationDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamPollTaskDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamRakeTaskDao;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamRakeTaskFilter;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamSettingsEntityDao;
import net.solarnetwork.central.c2c.domain.BasicCloudDatumStreamQueryResult;
import net.solarnetwork.central.c2c.domain.BasicCloudDatumStreamSettings;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamPollTaskEntity;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamQueryFilter;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamRakeTaskEntity;
import net.solarnetwork.central.c2c.domain.CloudIntegrationsUserEvents;
import net.solarnetwork.central.c2c.http.RestClientHelper;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.biz.DatumProcessor;
import net.solarnetwork.central.datum.domain.DatumValidationType;
import net.solarnetwork.central.datum.domain.GeneralNodeDatum;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumPK;
import net.solarnetwork.central.datum.v2.dao.BasicDatumCriteria;
import net.solarnetwork.central.datum.v2.dao.DatumAuxiliaryCriteria;
import net.solarnetwork.central.datum.v2.dao.DatumAuxiliaryEntity;
import net.solarnetwork.central.datum.v2.dao.DatumAuxiliaryEntityDao;
import net.solarnetwork.central.datum.v2.dao.DatumStreamMetadataDao;
import net.solarnetwork.central.datum.v2.dao.DatumWriteOnlyDao;
import net.solarnetwork.central.datum.v2.dao.ObjectStreamCriteria;
import net.solarnetwork.central.datum.v2.domain.DatumAuxiliary;
import net.solarnetwork.central.datum.v2.domain.DatumPK;
import net.solarnetwork.central.domain.BasicClaimableJobState;
import net.solarnetwork.central.domain.BasicSolarNodeOwnership;
import net.solarnetwork.central.domain.LogEventInfo;
import net.solarnetwork.central.domain.ObjectDatumStreamMetadataId;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.dao.BasicFilterResults;
import net.solarnetwork.dao.DateRangeCriteria;
import net.solarnetwork.domain.Identity;
import net.solarnetwork.domain.datum.BasicObjectDatumStreamMetadata;
import net.solarnetwork.domain.datum.Datum;
import net.solarnetwork.domain.datum.DatumAuxiliaryRecord;
import net.solarnetwork.domain.datum.DatumAuxiliaryType;
import net.solarnetwork.domain.datum.DatumSamples;
import net.solarnetwork.domain.datum.GeneralDatum;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadata;
import net.solarnetwork.domain.datum.StreamDatum;
import net.solarnetwork.service.RemoteServiceException;

/**
 * Test cases for the {@link DaoCloudDatumStreamPollService} class.
 *
 * @author matt
 * @version 1.7
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoCloudDatumStreamPollServiceTests implements CloudIntegrationsUserEvents {

	private static final Long TEST_USER_ID = randomLong();
	private static final String TEST_DATUM_STREAM_SERVICE_IDENTIFIER = randomString();

	private Clock clock;

	@Mock
	private UserEventAppenderBiz userEventAppenderBiz;

	@Mock
	private SolarNodeOwnershipDao nodeOwnershipDao;

	@Mock
	private CloudDatumStreamPollTaskDao taskDao;

	@Mock
	private CloudDatumStreamRakeTaskDao rakeTaskDao;

	@Mock
	private CloudDatumStreamConfigurationDao datumStreamDao;

	@Mock
	private CloudDatumStreamSettingsEntityDao datumStreamSettingsDao;

	@Mock
	private DatumStreamMetadataDao datumStreamMetadataDao;

	@Mock
	private DatumWriteOnlyDao datumDao;

	@Mock
	private DatumAuxiliaryEntityDao datumAuxiliaryDao;

	@Captor
	private ArgumentCaptor<DatumAuxiliaryCriteria> datumAuxiliaryFilterCaptor;

	@Captor
	private ArgumentCaptor<DatumAuxiliaryEntity> datumAuxiliaryCaptor;

	@Mock
	private CloudDatumStreamService datumStreamService;

	@Mock
	private ExecutorService executor;

	@Mock
	private DatumProcessor fluxProcessor;

	@Captor
	private ArgumentCaptor<CloudDatumStreamQueryFilter> queryFilterCaptor;

	@Captor
	private ArgumentCaptor<CloudDatumStreamPollTaskEntity> taskCaptor;

	@Captor
	private ArgumentCaptor<ObjectStreamCriteria> streamMetadataCriteriaCaptor;

	@Captor
	private ArgumentCaptor<Datum> datumCaptor;

	@Captor
	private ArgumentCaptor<StreamDatum> streamDatumCaptor;

	@Captor
	private ArgumentCaptor<Identity<GeneralNodeDatumPK>> generalNodeDatumCaptor;

	@Captor
	private ArgumentCaptor<LogEventInfo> logEventCaptor;

	@Captor
	private ArgumentCaptor<CloudDatumStreamRakeTaskFilter> rakeTaskFilterCaptor;

	private DaoCloudDatumStreamPollService service;

	@BeforeEach
	public void setup() {
		// clock for "now" is fixed just after the top of the hour, to simulate executing
		// a task just after it's scheduled time
		clock = Clock.fixed(Instant.now().truncatedTo(ChronoUnit.HOURS).plusSeconds(1), ZoneOffset.UTC);

		var datumStreamServices = Map.of(TEST_DATUM_STREAM_SERVICE_IDENTIFIER, datumStreamService);
		service = new DaoCloudDatumStreamPollService(clock, userEventAppenderBiz, nodeOwnershipDao,
				taskDao, rakeTaskDao, datumStreamDao, datumStreamSettingsDao, datumStreamMetadataDao,
				datumDao, datumAuxiliaryDao, executor, datumStreamServices::get);
		service.setFluxPublisher(fluxProcessor);

	}

	@Test
	public void claimTask() {
		// GIVEN
		final CloudDatumStreamPollTaskEntity entity = new CloudDatumStreamPollTaskEntity(TEST_USER_ID,
				randomLong(), BasicClaimableJobState.Unknown, now(), now());

		given(taskDao.claimQueuedTask()).willReturn(entity);

		// WHEN
		CloudDatumStreamPollTaskEntity result = service.claimQueuedTask();

		// THEN
		// @formatter:off
		and.then(result)
			.as("Result from DAO returned")
			.isSameAs(entity)
			;
		// @formatter:on
	}

	@Test
	public void claimTask_null() {
		given(taskDao.claimQueuedTask()).willReturn(null);

		// WHEN
		CloudDatumStreamPollTaskEntity result = service.claimQueuedTask();

		// THEN
		// @formatter:off
		and.then(result)
			.as("Null result from DAO returned")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void executeTask() throws Exception {
		// GIVEN
		// submit task
		var future = new CompletableFuture<CloudDatumStreamPollTaskEntity>();
		given(executor.submit(argThat((Callable<CloudDatumStreamPollTaskEntity> call) -> {
			try {
				future.complete(call.call());
			} catch ( Exception e ) {
				future.completeExceptionally(e);
			}
			return true;
		}))).willReturn(future);

		final Instant hour = clock.instant().truncatedTo(ChronoUnit.HOURS);

		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), TEST_DATUM_STREAM_SERVICE_IDENTIFIER,
				ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(randomLong());
		datumStream.setSchedule("0 0/5 * * * *");
		datumStream.setObjectId(randomLong());
		datumStream.setSourceId(randomString());

		// look up datum stream associated with task
		given(datumStreamDao.get(datumStream.getId())).willReturn(datumStream);

		// resolve datum stream settings
		given(datumStreamSettingsDao.resolveSettings(TEST_USER_ID, datumStream.getConfigId(),
				DEFAULT_DATUM_STREAM_SETTINGS)).willReturn(DEFAULT_DATUM_STREAM_SETTINGS);

		// verify node ownership
		final var nodeOwner = new BasicSolarNodeOwnership(datumStream.getObjectId(), TEST_USER_ID, "NZ",
				UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(datumStream.getObjectId())).willReturn(nodeOwner);

		// update task state to "processing"
		given(taskDao.updateTaskState(datumStream.getId(), Executing, Claimed)).willReturn(true);

		// query for data associated with service configured on datum stream
		// here we return a datum for "5 min ago"
		final Datum datum1 = new GeneralDatum(
				nodeId(datumStream.getObjectId(), datumStream.getSourceId(), hour.minusSeconds(300)),
				new DatumSamples(Map.of("watts", 123), Map.of("wattHours", 23456L), null));
		final Datum datum2 = new GeneralDatum(
				nodeId(datumStream.getObjectId(), datumStream.getSourceId(), hour.minusSeconds(120)),
				new DatumSamples(Map.of("watts", 234), Map.of("wattHours", 34567L), null));
		given(datumStreamService.datum(same(datumStream), any()))
				.willReturn(new BasicCloudDatumStreamQueryResult(List.of(datum1, datum2)));

		// persist datum
		final var streamId = UUID.randomUUID();
		final var datumId1 = new DatumPK(streamId, datum1.getTimestamp());
		final var datumId2 = new DatumPK(streamId, datum2.getTimestamp());
		given(datumDao.store(any(Datum.class))).willReturn(datumId1, datumId2);

		// resolve source IDs
		final Set<String> resolvedSourceIds = Set.of(datumStream.getSourceId());
		given(datumStreamService.datumStreamSourceIds(datumStream)).willReturn(resolvedSourceIds);

		// delete generated auxiliary for query time range
		given(datumAuxiliaryDao.deleteFiltered(any())).willReturn(0L);

		// update task details
		given(taskDao.updateTask(any(), eq(Executing))).willReturn(true);

		// WHEN
		var task = new CloudDatumStreamPollTaskEntity(datumStream.getId(), Claimed, hour,
				hour.minusSeconds(300));

		Future<CloudDatumStreamPollTaskEntity> result = service.executeTask(task);
		CloudDatumStreamPollTaskEntity resultTask = result.get(1, TimeUnit.MINUTES);

		// THEN
		// @formatter:off
		then(datumStreamService).should().datum(same(datumStream), queryFilterCaptor.capture());
		and.then(queryFilterCaptor.getValue())
			.as("The query start date is the startAt of the task")
			.returns(task.getStartAt(), from(CloudDatumStreamQueryFilter::getStartDate))
			.as("The query end date is the current date")
			.returns(clock.instant(), from(CloudDatumStreamQueryFilter::getEndDate))
			;

		then(datumDao).should(times(2)).store(datumCaptor.capture());
		and.then(datumCaptor.getAllValues())
			.as("Persisted datum")
			.allSatisfy(d -> {
				and.then(d)
					.as("Datum kind")
					.returns(datumStream.getKind(), from(Datum::getKind))
					.as("Datum object ID")
					.returns(datumStream.getObjectId(), from(Datum::getObjectId))
					.as("Datum source ID")
					.returns(datumStream.getSourceId(), from(Datum::getSourceId))
					;
			})
			.satisfies(list -> {
				final List<Datum> expectedDatumPks = List.of(datum1, datum2);
				for (int i = 0; i < expectedDatumPks.size(); i++ ) {
					and.then(list).element(i)
						.as("Expected datum %d", i)
						.isEqualTo(expectedDatumPks.get(i))
						;
				}
			})
			;

		// delete generated auxiliary for query range
		then(datumAuxiliaryDao).should().deleteFiltered(datumAuxiliaryFilterCaptor.capture());
		thenDeleteAuxiliaryForQueryRanges(datumStream, resolvedSourceIds, datumAuxiliaryFilterCaptor.getAllValues(),
				queryFilterCaptor.getAllValues());

		then(taskDao).should().updateTask(taskCaptor.capture(), eq(Executing));
		and.then(taskCaptor.getValue())
			.as("Task to update is copy of given task")
			.isNotSameAs(task)
			.as("Task to update has same ID as given task")
			.isEqualTo(task)
			.as("Update task state to Queued to run again")
			.returns(Queued, from(CloudDatumStreamPollTaskEntity::getState))
			.as("Update task execute date to next time based on configuration schedule (every 5min)")
			.returns(task.getExecuteAt().plusSeconds(300), from(CloudDatumStreamPollTaskEntity::getExecuteAt))
			.as("Update task start date to highest date of datum captured")
			.returns(datum2.getTimestamp(), from(CloudDatumStreamPollTaskEntity::getStartAt))
			.as("No message generated for successful execution")
			.returns(null, from(CloudDatumStreamPollTaskEntity::getMessage))
			.as("No service properties generated for successful execution")
			.returns(null, from(CloudDatumStreamPollTaskEntity::getServiceProperties))
			;

		then(userEventAppenderBiz).should(times(2)).addEvent(eq(TEST_USER_ID), logEventCaptor.capture());
		and.then(logEventCaptor.getAllValues())
			.as("Events for start/reset generated")
			.hasSize(2)
			.satisfies(events -> {
				and.then(events).element(0)
					.as("Task start event generated")
					.isNotNull()
					.as("Poll tags provided in event")
					.returns(INTEGRATION_POLL_TAGS.toArray(String[]::new), from(LogEventInfo::getTags))
					.as("Task dates provided in event data")
					.returns(Map.of(
							CONFIG_ID_DATA_KEY, datumStream.getConfigId(),
							EXECUTE_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(task.getExecuteAt()),
							START_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(task.getStartAt()),
							END_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(clock.instant()),
							STARTED_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(clock.instant())
						), from(e -> JsonUtils.getStringMap(e.getData())))
					;

				and.then(events).element(1)
					.as("Task success reset event generated")
					.isNotNull()
					.as("Poll tags provided in event")
					.returns(INTEGRATION_POLL_TAGS.toArray(String[]::new), from(LogEventInfo::getTags))
					.as("Task dates provided in event data")
					.returns(Map.of(
							CONFIG_ID_DATA_KEY, datumStream.getConfigId(),
							EXECUTE_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(task.getExecuteAt().plusSeconds(300)),
							START_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(datum2.getTimestamp()),
							DATUM_COUNT_DATA_KEY, 2,
							DATUM_COUNT_BY_SOURCE_DATA_KEY, Map.of(
									datumStream.getSourceId(), 2
									),
							"datumLastDate", ISO_DATE_TIME_ALT_UTC.format(datum2.getTimestamp()),
							"datumLastDateBySource", Map.of(
									datumStream.getSourceId(), ISO_DATE_TIME_ALT_UTC.format(datum2.getTimestamp())
									)

						), from(e -> JsonUtils.getStringMap(e.getData())))
					;
			})
			;

		and.then(resultTask)
			.as("Result task is same as passed to DAO for update")
			.isSameAs(taskCaptor.getValue())
			;

		// @formatter:on
	}

	private void thenDeleteAuxiliaryForQueryRanges(final CloudDatumStreamConfiguration datumStream,
			final Set<String> resolvedSourceIds,
			final List<DatumAuxiliaryCriteria> capturedAuxiliaryFilters,
			final List<? extends DateRangeCriteria> queryFilters) {
		// @formatter:off
		and.then(capturedAuxiliaryFilters)
			.as("Delete auxiliary called for each queried datum page")
			.hasSize(queryFilters.size())
			.allSatisfy(f -> {
				and.then(f)
					.as("Delete filter for Mark type")
					.returns(DatumAuxiliaryType.Mark, from(DatumAuxiliaryCriteria::getDatumAuxiliaryType))
					.as("Delete filter has generated metadata search filter")
					.returns(CloudDatumStreamService.GENERATED_AUXILIARY_SEARCH_FILTER,
							from(DatumAuxiliaryCriteria::getSearchFilter))
					.as("Delete filter object kind for Datum Stream kind")
					.returns(datumStream.getKind(), from(DatumAuxiliaryCriteria::getObjectKind))
					.as("Delete filter for Datum Stream node ID")
					.returns(datumStream.getObjectId(), from(DatumAuxiliaryCriteria::getObjectId))
					.as("Delete filter for resolved source IDs")
					.returns(resolvedSourceIds.toArray(String[]::new), from(DatumAuxiliaryCriteria::getSourceIds))
					;
			})
			.satisfies(filters -> {
				for (int i = 0, len = filters.size(); i < len; i++ ) {
					and.then(filters).element(i)
						.as("Start date (page %d) from expected page filter", i)
						.returns(queryFilters.get(i).getStartDate(), from(DatumAuxiliaryCriteria::getStartDate))
						.as("End date (page %d) from expected page filter", i)
						.returns(queryFilters.get(i).getEndDate(), from(DatumAuxiliaryCriteria::getEndDate))
						;
				}
			})
			;
	}

	@Test
	public void executeTask_streamCreated() throws Exception {
		// GIVEN
		// submit task
		var future = new CompletableFuture<CloudDatumStreamPollTaskEntity>();
		given(executor.submit(argThat((Callable<CloudDatumStreamPollTaskEntity> call) -> {
			try {
				future.complete(call.call());
			} catch ( Exception e ) {
				future.completeExceptionally(e);
			}
			return true;
		}))).willReturn(future);

		final Instant hour = clock.instant().truncatedTo(ChronoUnit.HOURS);

		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), TEST_DATUM_STREAM_SERVICE_IDENTIFIER,
				ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(randomLong());
		datumStream.setSchedule("0 0/5 * * * *");
		datumStream.setObjectId(randomLong());
		datumStream.setSourceId(randomString());

		// look up datum stream associated with task
		given(datumStreamDao.get(datumStream.getId())).willReturn(datumStream);

		// resolve datum stream settings
		given(datumStreamSettingsDao.resolveSettings(TEST_USER_ID, datumStream.getConfigId(),
				DEFAULT_DATUM_STREAM_SETTINGS)).willReturn(DEFAULT_DATUM_STREAM_SETTINGS);

		// verify node ownership
		final var nodeOwner = new BasicSolarNodeOwnership(datumStream.getObjectId(), TEST_USER_ID, "NZ",
				UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(datumStream.getObjectId())).willReturn(nodeOwner);

		// update task state to "processing"
		given(taskDao.updateTaskState(datumStream.getId(), Executing, Claimed)).willReturn(true);

		// query for data associated with service configured on datum stream
		// here we return a datum for "5 min ago"
		final Datum datum1 = new GeneralDatum(
				nodeId(datumStream.getObjectId(), datumStream.getSourceId(), hour.minusSeconds(300)),
				new DatumSamples(Map.of("watts", 123), Map.of("wattHours", 23456L), null));
		final Datum datum2 = new GeneralDatum(
				nodeId(datumStream.getObjectId(), datumStream.getSourceId(), hour.minusSeconds(120)),
				new DatumSamples(Map.of("watts", 234), Map.of("wattHours", 34567L), null));
		given(datumStreamService.datum(same(datumStream), any()))
				.willReturn(new BasicCloudDatumStreamQueryResult(List.of(datum1, datum2)));

		// look up stream for datum
		final var streamId = UUID.randomUUID();
		ObjectDatumStreamMetadata streamMeta = new BasicObjectDatumStreamMetadata(streamId, "UTC",
				datumStream.getKind(), datumStream.getObjectId(), datumStream.getSourceId(),
				new String[] { "watts" }, new String[] { "wattHours" }, null);
		// @formatter:off
		given(datumStreamMetadataDao.findStreamMetadata(any()))
			.willReturn(null)       // first datum stream meta not found
			.willReturn(streamMeta) // meta created by first datum, so found for next
			;
		// @formatter:on

		// persist datum
		final var datumId1 = new DatumPK(streamId, datum1.getTimestamp());
		given(datumDao.store(any(Datum.class))).willReturn(datumId1);

		final var datumId2 = new DatumPK(streamId, datum2.getTimestamp());
		given(datumDao.store(any(StreamDatum.class))).willReturn(datumId2);

		// resolve source IDs
		final Set<String> resolvedSourceIds = Set.of(datumStream.getSourceId());
		given(datumStreamService.datumStreamSourceIds(datumStream)).willReturn(resolvedSourceIds);

		// delete generated auxiliary for query time range
		given(datumAuxiliaryDao.deleteFiltered(any())).willReturn(0L);

		// update task details
		given(taskDao.updateTask(any(), eq(Executing))).willReturn(true);

		// WHEN
		var task = new CloudDatumStreamPollTaskEntity(datumStream.getId(), Claimed, hour,
				hour.minusSeconds(300));

		Future<CloudDatumStreamPollTaskEntity> result = service.executeTask(task);
		CloudDatumStreamPollTaskEntity resultTask = result.get(1, TimeUnit.MINUTES);

		// THEN
		// @formatter:off
		then(datumStreamService).should().datum(same(datumStream), queryFilterCaptor.capture());
		and.then(queryFilterCaptor.getValue())
			.as("The query start date is the startAt of the task")
			.returns(task.getStartAt(), from(CloudDatumStreamQueryFilter::getStartDate))
			.as("The query end date is the current date")
			.returns(clock.instant(), from(CloudDatumStreamQueryFilter::getEndDate))
			;

		then(datumDao).should().store(datumCaptor.capture());
		and.then(datumCaptor.getValue())
			.as("Equal to 1st datum")
			.isEqualTo(datum1)
			;

		then(datumDao).should().store(streamDatumCaptor.capture());
		and.then(streamDatumCaptor.getValue())
			.as("Stream ID from created stream")
			.returns(streamId, from(StreamDatum::getStreamId))
			.as("Datum timestamp")
			.returns(datum2.getTimestamp(), from(StreamDatum::getTimestamp))
			;

		// delete generated auxiliary for query range
		then(datumAuxiliaryDao).should().deleteFiltered(datumAuxiliaryFilterCaptor.capture());
		thenDeleteAuxiliaryForQueryRanges(datumStream, resolvedSourceIds, datumAuxiliaryFilterCaptor.getAllValues(),
				queryFilterCaptor.getAllValues());

		then(taskDao).should().updateTask(taskCaptor.capture(), eq(Executing));
		and.then(taskCaptor.getValue())
			.as("Task to update is copy of given task")
			.isNotSameAs(task)
			.as("Task to update has same ID as given task")
			.isEqualTo(task)
			.as("Update task state to Queued to run again")
			.returns(Queued, from(CloudDatumStreamPollTaskEntity::getState))
			.as("Update task execute date to next time based on configuration schedule (every 5min)")
			.returns(task.getExecuteAt().plusSeconds(300), from(CloudDatumStreamPollTaskEntity::getExecuteAt))
			.as("Update task start date to highest date of datum captured")
			.returns(datum2.getTimestamp(), from(CloudDatumStreamPollTaskEntity::getStartAt))
			.as("No message generated for successful execution")
			.returns(null, from(CloudDatumStreamPollTaskEntity::getMessage))
			.as("No service properties generated for successful execution")
			.returns(null, from(CloudDatumStreamPollTaskEntity::getServiceProperties))
			;

		then(datumStreamMetadataDao).should(times(2)).findStreamMetadata(streamMetadataCriteriaCaptor.capture());
		and.then(streamMetadataCriteriaCaptor.getAllValues())
			.allSatisfy(f -> {
				and.then(f)
					.as("Node kind used in metadata criteria")
					.returns(ObjectDatumKind.Node, from(ObjectStreamCriteria::getObjectKind))
					.as("Node ID used in metadata criteria")
					.returns(datumStream.getObjectId(), from(ObjectStreamCriteria::getNodeId))
					.as("Source ID used in metadata criteria")
					.returns(datumStream.getSourceId(), from(ObjectStreamCriteria::getSourceId))
					;
			})
			;

		then(userEventAppenderBiz).should(times(2)).addEvent(eq(TEST_USER_ID), logEventCaptor.capture());
		and.then(logEventCaptor.getAllValues())
			.as("Events for start/reset generated")
			.hasSize(2)
			.satisfies(events -> {
				and.then(events).element(0)
					.as("Task start event generated")
					.isNotNull()
					.as("Poll tags provided in event")
					.returns(INTEGRATION_POLL_TAGS.toArray(String[]::new), from(LogEventInfo::getTags))
					.as("Task dates provided in event data")
					.returns(Map.of(
							CONFIG_ID_DATA_KEY, datumStream.getConfigId(),
							EXECUTE_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(task.getExecuteAt()),
							START_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(task.getStartAt()),
							END_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(clock.instant()),
							STARTED_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(clock.instant())
						), from(e -> JsonUtils.getStringMap(e.getData())))
					;

				and.then(events).element(1)
					.as("Task success reset event generated")
					.isNotNull()
					.as("Poll tags provided in event")
					.returns(INTEGRATION_POLL_TAGS.toArray(String[]::new), from(LogEventInfo::getTags))
					.as("Task dates provided in event data")
					.returns(Map.of(
							CONFIG_ID_DATA_KEY, datumStream.getConfigId(),
							EXECUTE_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(task.getExecuteAt().plusSeconds(300)),
							START_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(datum2.getTimestamp()),
							DATUM_COUNT_DATA_KEY, 2,
							DATUM_COUNT_BY_SOURCE_DATA_KEY, Map.of(
									datumStream.getSourceId(), 2
									),
							"datumLastDate", ISO_DATE_TIME_ALT_UTC.format(datum2.getTimestamp()),
							"datumLastDateBySource", Map.of(
									datumStream.getSourceId(), ISO_DATE_TIME_ALT_UTC.format(datum2.getTimestamp())
									)

						), from(e -> JsonUtils.getStringMap(e.getData())))
					;
			})
			;

		and.then(resultTask)
			.as("Result task is same as passed to DAO for update")
			.isSameAs(taskCaptor.getValue())
			;

		// @formatter:on
	}

	@Test
	public void executeTask_existingStream() throws Exception {
		// GIVEN
		// submit task
		var future = new CompletableFuture<CloudDatumStreamPollTaskEntity>();
		given(executor.submit(argThat((Callable<CloudDatumStreamPollTaskEntity> call) -> {
			try {
				future.complete(call.call());
			} catch ( Exception e ) {
				future.completeExceptionally(e);
			}
			return true;
		}))).willReturn(future);

		final Instant hour = clock.instant().truncatedTo(ChronoUnit.HOURS);

		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), TEST_DATUM_STREAM_SERVICE_IDENTIFIER,
				ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(randomLong());
		datumStream.setSchedule("0 0/5 * * * *");
		datumStream.setObjectId(randomLong());
		datumStream.setSourceId(randomString());

		// look up datum stream associated with task
		given(datumStreamDao.get(datumStream.getId())).willReturn(datumStream);

		// resolve datum stream settings
		given(datumStreamSettingsDao.resolveSettings(TEST_USER_ID, datumStream.getConfigId(),
				DEFAULT_DATUM_STREAM_SETTINGS)).willReturn(DEFAULT_DATUM_STREAM_SETTINGS);

		// verify node ownership
		final var nodeOwner = new BasicSolarNodeOwnership(datumStream.getObjectId(), TEST_USER_ID, "NZ",
				UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(datumStream.getObjectId())).willReturn(nodeOwner);

		// update task state to "processing"
		given(taskDao.updateTaskState(datumStream.getId(), Executing, Claimed)).willReturn(true);

		// query for data associated with service configured on datum stream
		// here we return a datum for "5 min ago"
		final Datum datum1 = new GeneralDatum(
				nodeId(datumStream.getObjectId(), datumStream.getSourceId(), hour.minusSeconds(300)),
				new DatumSamples(Map.of("watts", 123), Map.of("wattHours", 23456L), null));
		final Datum datum2 = new GeneralDatum(
				nodeId(datumStream.getObjectId(), datumStream.getSourceId(), hour.minusSeconds(120)),
				new DatumSamples(Map.of("watts", 234), Map.of("wattHours", 34567L), null));
		given(datumStreamService.datum(same(datumStream), any()))
				.willReturn(new BasicCloudDatumStreamQueryResult(List.of(datum1, datum2)));

		// look up stream for datum
		final var streamId = UUID.randomUUID();
		final ObjectDatumStreamMetadata streamMeta = new BasicObjectDatumStreamMetadata(streamId, "UTC",
				datumStream.getKind(), datumStream.getObjectId(), datumStream.getSourceId(),
				new String[] { "watts" }, new String[] { "wattHours" }, null);
		final var streamCriteria = new BasicDatumCriteria();
		streamCriteria.setObjectKind(ObjectDatumKind.Node);
		streamCriteria.setNodeId(datumStream.getObjectId());
		streamCriteria.setSourceId(datumStream.getSourceId());
		given(datumStreamMetadataDao.findStreamMetadata(streamCriteria)).willReturn(streamMeta);

		// persist datum
		final var datumId1 = new DatumPK(streamId, datum1.getTimestamp());
		final var datumId2 = new DatumPK(streamId, datum2.getTimestamp());
		given(datumDao.store(any(StreamDatum.class))).willReturn(datumId1, datumId2);

		// resolve source IDs
		final Set<String> resolvedSourceIds = Set.of(datumStream.getSourceId());
		given(datumStreamService.datumStreamSourceIds(datumStream)).willReturn(resolvedSourceIds);

		// delete generated auxiliary for query time range
		given(datumAuxiliaryDao.deleteFiltered(any())).willReturn(0L);

		// update task details
		given(taskDao.updateTask(any(), eq(Executing))).willReturn(true);

		// WHEN
		var task = new CloudDatumStreamPollTaskEntity(datumStream.getId(), Claimed, hour,
				hour.minusSeconds(300));

		Future<CloudDatumStreamPollTaskEntity> result = service.executeTask(task);
		CloudDatumStreamPollTaskEntity resultTask = result.get(1, TimeUnit.MINUTES);

		// THEN
		// @formatter:off
		then(datumStreamService).should().datum(same(datumStream), queryFilterCaptor.capture());
		and.then(queryFilterCaptor.getValue())
			.as("The query start date is the startAt of the task")
			.returns(task.getStartAt(), from(CloudDatumStreamQueryFilter::getStartDate))
			.as("The query end date is the current date")
			.returns(clock.instant(), from(CloudDatumStreamQueryFilter::getEndDate))
			;

		then(datumDao).should(times(2)).store(streamDatumCaptor.capture());
		and.then(streamDatumCaptor.getAllValues())
			.allSatisfy(d -> {
				and.then(d)
					.as("Stream ID from created stream")
					.returns(streamId, from(StreamDatum::getStreamId))
					;
			})
			.satisfies(list -> {
				final List<DatumPK> expectedIds = List.of(datumId1, datumId2);
				for (int i = 0; i < expectedIds.size(); i++) {
					and.then(list).element(i)
						.as("Stored datum %i timestamp", i)
						.returns(expectedIds.get(i).getTimestamp(), from(StreamDatum::getTimestamp))
						;
				}
			})
			;

		// delete generated auxiliary for query range
		then(datumAuxiliaryDao).should().deleteFiltered(datumAuxiliaryFilterCaptor.capture());
		thenDeleteAuxiliaryForQueryRanges(datumStream, resolvedSourceIds, datumAuxiliaryFilterCaptor.getAllValues(),
				queryFilterCaptor.getAllValues());

		then(taskDao).should().updateTask(taskCaptor.capture(), eq(Executing));
		and.then(taskCaptor.getValue())
			.as("Task to update is copy of given task")
			.isNotSameAs(task)
			.as("Task to update has same ID as given task")
			.isEqualTo(task)
			.as("Update task state to Queued to run again")
			.returns(Queued, from(CloudDatumStreamPollTaskEntity::getState))
			.as("Update task execute date to next time based on configuration schedule (every 5min)")
			.returns(task.getExecuteAt().plusSeconds(300), from(CloudDatumStreamPollTaskEntity::getExecuteAt))
			.as("Update task start date to highest date of datum captured")
			.returns(datum2.getTimestamp(), from(CloudDatumStreamPollTaskEntity::getStartAt))
			.as("No message generated for successful execution")
			.returns(null, from(CloudDatumStreamPollTaskEntity::getMessage))
			.as("No service properties generated for successful execution")
			.returns(null, from(CloudDatumStreamPollTaskEntity::getServiceProperties))
			;

		then(datumStreamMetadataDao).should().findStreamMetadata(streamMetadataCriteriaCaptor.capture());
		and.then(streamMetadataCriteriaCaptor.getValue())
			.as("Node kind used in metadata criteria")
			.returns(ObjectDatumKind.Node, from(ObjectStreamCriteria::getObjectKind))
			.as("Node ID used in metadata criteria")
			.returns(datumStream.getObjectId(), from(ObjectStreamCriteria::getNodeId))
			.as("Source ID used in metadata criteria")
			.returns(datumStream.getSourceId(), from(ObjectStreamCriteria::getSourceId))
			;

		then(userEventAppenderBiz).should(times(2)).addEvent(eq(TEST_USER_ID), logEventCaptor.capture());
		and.then(logEventCaptor.getAllValues())
			.as("Events for start/reset generated")
			.hasSize(2)
			.satisfies(events -> {
				and.then(events).element(0)
					.as("Task start event generated")
					.isNotNull()
					.as("Poll tags provided in event")
					.returns(INTEGRATION_POLL_TAGS.toArray(String[]::new), from(LogEventInfo::getTags))
					.as("Task dates provided in event data")
					.returns(Map.of(
							CONFIG_ID_DATA_KEY, datumStream.getConfigId(),
							EXECUTE_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(task.getExecuteAt()),
							START_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(task.getStartAt()),
							END_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(clock.instant()),
							STARTED_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(clock.instant())
						), from(e -> JsonUtils.getStringMap(e.getData())))
					;

				and.then(events).element(1)
					.as("Task success reset event generated")
					.isNotNull()
					.as("Poll tags provided in event")
					.returns(INTEGRATION_POLL_TAGS.toArray(String[]::new), from(LogEventInfo::getTags))
					.as("Task dates provided in event data")
					.returns(Map.of(
							CONFIG_ID_DATA_KEY, datumStream.getConfigId(),
							EXECUTE_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(task.getExecuteAt().plusSeconds(300)),
							START_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(datum2.getTimestamp()),
							DATUM_COUNT_DATA_KEY, 2,
							DATUM_COUNT_BY_SOURCE_DATA_KEY, Map.of(
									datumStream.getSourceId(), 2
									),
							"datumLastDate", ISO_DATE_TIME_ALT_UTC.format(datum2.getTimestamp()),
							"datumLastDateBySource", Map.of(
									datumStream.getSourceId(), ISO_DATE_TIME_ALT_UTC.format(datum2.getTimestamp())
									)

						), from(e -> JsonUtils.getStringMap(e.getData())))
					;
			})
			;

		and.then(resultTask)
			.as("Result task is same as passed to DAO for update")
			.isSameAs(taskCaptor.getValue())
			;

		// @formatter:on
	}

	@Test
	public void executeTask_existingStream_generateAuxiliary() throws Exception {
		// GIVEN
		// submit task
		var future = new CompletableFuture<CloudDatumStreamPollTaskEntity>();
		given(executor.submit(argThat((Callable<CloudDatumStreamPollTaskEntity> call) -> {
			try {
				future.complete(call.call());
			} catch ( Exception e ) {
				future.completeExceptionally(e);
			}
			return true;
		}))).willReturn(future);

		final Instant hour = clock.instant().truncatedTo(ChronoUnit.HOURS);

		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), TEST_DATUM_STREAM_SERVICE_IDENTIFIER,
				ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(randomLong());
		datumStream.setSchedule("0 0/5 * * * *");
		datumStream.setObjectId(randomLong());
		datumStream.setSourceId(randomString());

		// look up datum stream associated with task
		given(datumStreamDao.get(datumStream.getId())).willReturn(datumStream);

		// resolve datum stream settings
		given(datumStreamSettingsDao.resolveSettings(TEST_USER_ID, datumStream.getConfigId(),
				DEFAULT_DATUM_STREAM_SETTINGS)).willReturn(DEFAULT_DATUM_STREAM_SETTINGS);

		// verify node ownership
		final var nodeOwner = new BasicSolarNodeOwnership(datumStream.getObjectId(), TEST_USER_ID, "NZ",
				UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(datumStream.getObjectId())).willReturn(nodeOwner);

		// update task state to "processing"
		given(taskDao.updateTaskState(datumStream.getId(), Executing, Claimed)).willReturn(true);

		// query for data associated with service configured on datum stream
		// here we return a datum for "5 min ago"
		final Datum datum1 = new GeneralDatum(
				nodeId(datumStream.getObjectId(), datumStream.getSourceId(), hour.minusSeconds(300)),
				new DatumSamples(Map.of("watts", 123), Map.of("wattHours", 23456L), null));
		final Datum datum2 = new GeneralDatum(
				nodeId(datumStream.getObjectId(), datumStream.getSourceId(), hour.minusSeconds(120)),
				new DatumSamples(Map.of("watts", 234), Map.of("wattHours", 34567L), null));

		final List<DatumAuxiliaryRecord> generatedAux = new ArrayList<>(2);
		generatedAux.addAll(DatumAuxiliary.createTimeGapValidationRecords(
				DatumValidationType.TimeGap.getKey(), "/foo/bar/prop/val", null, null,
				datum1.getTimestamp().minus(100, ChronoUnit.HOURS), Duration.ofDays(1),
				datum1.datumIdent()));

		given(datumStreamService.datum(same(datumStream), any())).willReturn(
				new BasicCloudDatumStreamQueryResult(null, null, List.of(datum1, datum2), generatedAux));

		// look up stream for datum
		final var streamId = UUID.randomUUID();
		final ObjectDatumStreamMetadata streamMeta = new BasicObjectDatumStreamMetadata(streamId, "UTC",
				datumStream.getKind(), datumStream.getObjectId(), datumStream.getSourceId(),
				new String[] { "watts" }, new String[] { "wattHours" }, null);
		final var streamCriteria = new BasicDatumCriteria();
		streamCriteria.setObjectKind(ObjectDatumKind.Node);
		streamCriteria.setNodeId(datumStream.getObjectId());
		streamCriteria.setSourceId(datumStream.getSourceId());
		given(datumStreamMetadataDao.findStreamMetadata(streamCriteria)).willReturn(streamMeta);

		// persist datum
		final var datumId1 = new DatumPK(streamId, datum1.getTimestamp());
		final var datumId2 = new DatumPK(streamId, datum2.getTimestamp());
		given(datumDao.store(any(StreamDatum.class))).willReturn(datumId1, datumId2);

		// resolve source IDs
		final Set<String> resolvedSourceIds = Set.of(datumStream.getSourceId());
		given(datumStreamService.datumStreamSourceIds(datumStream)).willReturn(resolvedSourceIds);

		// delete generated auxiliary for query time range
		given(datumAuxiliaryDao.deleteFiltered(any())).willReturn(0L);

		// persist auxiliary, after looking up stream ID
		given(datumStreamMetadataDao.findDatumStreamMetadataIds(any()))
				.willReturn(List.of(new ObjectDatumStreamMetadataId(streamId, ObjectDatumKind.Node,
						datumStream.getObjectId(), datumStream.getSourceId())));

		given(datumAuxiliaryDao.save(any())).will(inv -> {
			return inv.getArgument(0, DatumAuxiliaryEntity.class).getId();
		});

		// update task details
		given(taskDao.updateTask(any(), eq(Executing))).willReturn(true);

		// WHEN
		var task = new CloudDatumStreamPollTaskEntity(datumStream.getId(), Claimed, hour,
				hour.minusSeconds(300));

		Future<CloudDatumStreamPollTaskEntity> result = service.executeTask(task);
		CloudDatumStreamPollTaskEntity resultTask = result.get(1, TimeUnit.MINUTES);

		// THEN
		// @formatter:off
		then(datumStreamService).should().datum(same(datumStream), queryFilterCaptor.capture());
		and.then(queryFilterCaptor.getValue())
			.as("The query start date is the startAt of the task")
			.returns(task.getStartAt(), from(CloudDatumStreamQueryFilter::getStartDate))
			.as("The query end date is the current date")
			.returns(clock.instant(), from(CloudDatumStreamQueryFilter::getEndDate))
			;

		then(datumDao).should(times(2)).store(streamDatumCaptor.capture());
		and.then(streamDatumCaptor.getAllValues())
			.allSatisfy(d -> {
				and.then(d)
					.as("Stream ID from created stream")
					.returns(streamId, from(StreamDatum::getStreamId))
					;
			})
			.satisfies(list -> {
				final List<DatumPK> expectedIds = List.of(datumId1, datumId2);
				for (int i = 0; i < expectedIds.size(); i++) {
					and.then(list).element(i)
						.as("Stored datum %i timestamp", i)
						.returns(expectedIds.get(i).getTimestamp(), from(StreamDatum::getTimestamp))
						;
				}
			})
			;

		// delete generated auxiliary for query range
		then(datumAuxiliaryDao).should().deleteFiltered(datumAuxiliaryFilterCaptor.capture());
		thenDeleteAuxiliaryForQueryRanges(datumStream, resolvedSourceIds, datumAuxiliaryFilterCaptor.getAllValues(),
				queryFilterCaptor.getAllValues());

		// datum stream metadata query for expected kind/node/sources
		then(datumStreamMetadataDao).should().findDatumStreamMetadataIds(streamMetadataCriteriaCaptor.capture());
		and.then(streamMetadataCriteriaCaptor.getValue())
			.as("Stream metadata filter object kind for Datum Stream kind")
			.returns(datumStream.getKind(), from(ObjectStreamCriteria::getObjectKind))
			.as("Stream metadata filter for Datum Stream node ID")
			.returns(datumStream.getObjectId(), from(ObjectStreamCriteria::getNodeId))
			.as("Stream metadata filter for resolved source IDs")
			.returns(resolvedSourceIds.toArray(String[]::new), from(ObjectStreamCriteria::getSourceIds))
			;

		then(datumAuxiliaryDao).should(times(2)).save(datumAuxiliaryCaptor.capture());
		and.then(datumAuxiliaryCaptor.getAllValues())
			.allSatisfy(aux -> {
				and.then(aux)
					.as("Auxiliary stream ID resolved from stream metadata query results")
					.returns(streamId, from(DatumAuxiliaryEntity::getStreamId))
					.as("Auxiliary type is Mark")
					.returns(DatumAuxiliaryType.Mark, from(DatumAuxiliaryEntity::getType))
					.extracting(DatumAuxiliaryEntity::getMetadata)
					.as("Mark is generated by SolarNetwork")
					.returns(DatumAuxiliary.GENERATED_BY_SOLARNETWORK, from(e -> e.getInfoString(DatumAuxiliary.GENERATED_BY_META_KEY)))
					.as("Mark type is data validation")
					.returns(DatumAuxiliary.DATA_VALIDATION_TYPE, from(e -> e.getInfoString(DatumAuxiliary.TYPE_META_KEY)))
					.as("Mark sub-type is time-gap")
					.returns(List.of(TIME_GAP_VALIDATION_TYPE), from(e -> e.getInfo(DatumAuxiliary.SUB_TYPES_META_KEY)))
					;
			})
			.satisfies(records -> {
				for (int i = 0; i < generatedAux.size(); i++ ) {
					final var expected = generatedAux.get(i);
					and.then(records).element(i)
						.as("Generated aux %d timestamp saved as-is", i)
						.returns(expected.getTimestamp(), from(DatumAuxiliaryEntity::getTimestamp))
						.as("Generated aux %d notes saved as-is", i)
						.returns(expected.getNotes(), from(DatumAuxiliaryEntity::getNotes))
						.as("Generated aux %d metadata saved as-is", i)
						.returns(expected.getMetadata(), from(DatumAuxiliaryEntity::getMetadata))
						;

				}
			})
			;

		then(taskDao).should().updateTask(taskCaptor.capture(), eq(Executing));
		and.then(taskCaptor.getValue())
			.as("Task to update is copy of given task")
			.isNotSameAs(task)
			.as("Task to update has same ID as given task")
			.isEqualTo(task)
			.as("Update task state to Queued to run again")
			.returns(Queued, from(CloudDatumStreamPollTaskEntity::getState))
			.as("Update task execute date to next time based on configuration schedule (every 5min)")
			.returns(task.getExecuteAt().plusSeconds(300), from(CloudDatumStreamPollTaskEntity::getExecuteAt))
			.as("Update task start date to highest date of datum captured")
			.returns(datum2.getTimestamp(), from(CloudDatumStreamPollTaskEntity::getStartAt))
			.as("No message generated for successful execution")
			.returns(null, from(CloudDatumStreamPollTaskEntity::getMessage))
			.as("No service properties generated for successful execution")
			.returns(null, from(CloudDatumStreamPollTaskEntity::getServiceProperties))
			;

		then(datumStreamMetadataDao).should().findStreamMetadata(streamMetadataCriteriaCaptor.capture());
		and.then(streamMetadataCriteriaCaptor.getValue())
			.as("Node kind used in metadata criteria")
			.returns(ObjectDatumKind.Node, from(ObjectStreamCriteria::getObjectKind))
			.as("Node ID used in metadata criteria")
			.returns(datumStream.getObjectId(), from(ObjectStreamCriteria::getNodeId))
			.as("Source ID used in metadata criteria")
			.returns(datumStream.getSourceId(), from(ObjectStreamCriteria::getSourceId))
			;

		then(userEventAppenderBiz).should(times(2)).addEvent(eq(TEST_USER_ID), logEventCaptor.capture());
		and.then(logEventCaptor.getAllValues())
			.as("Events for start/reset generated")
			.hasSize(2)
			.satisfies(events -> {
				and.then(events).element(0)
					.as("Task start event generated")
					.isNotNull()
					.as("Poll tags provided in event")
					.returns(INTEGRATION_POLL_TAGS.toArray(String[]::new), from(LogEventInfo::getTags))
					.as("Task dates provided in event data")
					.returns(Map.of(
							CONFIG_ID_DATA_KEY, datumStream.getConfigId(),
							EXECUTE_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(task.getExecuteAt()),
							START_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(task.getStartAt()),
							END_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(clock.instant()),
							STARTED_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(clock.instant())
						), from(e -> JsonUtils.getStringMap(e.getData())))
					;

				and.then(events).element(1)
					.as("Task success reset event generated")
					.isNotNull()
					.as("Poll tags provided in event")
					.returns(INTEGRATION_POLL_TAGS.toArray(String[]::new), from(LogEventInfo::getTags))
					.as("Task dates provided in event data")
					.returns(Map.of(
							CONFIG_ID_DATA_KEY, datumStream.getConfigId(),
							EXECUTE_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(task.getExecuteAt().plusSeconds(300)),
							START_AT_DATA_KEY, ISO_DATE_TIME_ALT_UTC.format(datum2.getTimestamp()),
							DATUM_COUNT_DATA_KEY, 2,
							DATUM_COUNT_BY_SOURCE_DATA_KEY, Map.of(
									datumStream.getSourceId(), 2
									),
							"datumLastDate", ISO_DATE_TIME_ALT_UTC.format(datum2.getTimestamp()),
							"datumLastDateBySource", Map.of(
									datumStream.getSourceId(), ISO_DATE_TIME_ALT_UTC.format(datum2.getTimestamp())
									)

						), from(e -> JsonUtils.getStringMap(e.getData())))
					;
			})
			;

		and.then(resultTask)
			.as("Result task is same as passed to DAO for update")
			.isSameAs(taskCaptor.getValue())
			;

		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "nope", "0", "-5", "0 0 0 30 2 *", "99999999999999" })
	public void executeTask_scheduleNotUsable(String schedule) throws Exception {
		// GIVEN
		var future = new CompletableFuture<CloudDatumStreamPollTaskEntity>();
		given(executor.submit(argThat((Callable<CloudDatumStreamPollTaskEntity> call) -> {
			try {
				future.complete(call.call());
			} catch ( Exception e ) {
				future.completeExceptionally(e);
			}
			return true;
		}))).willReturn(future);

		final Instant hour = clock.instant().truncatedTo(ChronoUnit.HOURS);

		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), TEST_DATUM_STREAM_SERVICE_IDENTIFIER,
				ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(randomLong());
		datumStream.setSchedule(schedule);
		datumStream.setObjectId(randomLong());
		datumStream.setSourceId(randomString());

		given(datumStreamDao.get(datumStream.getId())).willReturn(datumStream);
		given(datumStreamSettingsDao.resolveSettings(TEST_USER_ID, datumStream.getConfigId(),
				DEFAULT_DATUM_STREAM_SETTINGS)).willReturn(DEFAULT_DATUM_STREAM_SETTINGS);
		given(nodeOwnershipDao.ownershipForNodeId(datumStream.getObjectId()))
				.willReturn(new BasicSolarNodeOwnership(datumStream.getObjectId(), TEST_USER_ID, "NZ",
						UTC, true, false));
		given(taskDao.updateTaskState(datumStream.getId(), Executing, Claimed)).willReturn(true);

		// WHEN
		var task = new CloudDatumStreamPollTaskEntity(datumStream.getId(), Claimed, hour,
				hour.minusSeconds(300));
		CloudDatumStreamPollTaskEntity result = service.executeTask(task).get(1, TimeUnit.MINUTES);

		// THEN
		// @formatter:off
		then(datumStreamService).shouldHaveNoInteractions();

		then(taskDao).should().updateTask(taskCaptor.capture(), eq(Executing));
		and.then(result)
			.as("Updated task returned")
			.isSameAs(taskCaptor.getValue())
			.as("Task stopped")
			.returns(Completed, from(CloudDatumStreamPollTaskEntity::getState))
			.as("Execution date unchanged")
			.returns(hour, from(CloudDatumStreamPollTaskEntity::getExecuteAt))
			.as("Message says why")
			.returns("Datum Stream service schedule not provided or usable.",
					from(CloudDatumStreamPollTaskEntity::getMessage))
			.as("Schedule provided in error data")
			.returns(Map.of(CloudIntegrationsUserEvents.SOURCE_DATA_KEY, schedule),
					from(CloudDatumStreamPollTaskEntity::getServiceProps))
			;
		// @formatter:on
	}

	@Test
	public void executeTask_notNodeOwner() throws Exception {
		// GIVEN
		var future = new CompletableFuture<CloudDatumStreamPollTaskEntity>();
		given(executor.submit(argThat((Callable<CloudDatumStreamPollTaskEntity> call) -> {
			try {
				future.complete(call.call());
			} catch ( Exception e ) {
				future.completeExceptionally(e);
			}
			return true;
		}))).willReturn(future);

		final Instant hour = clock.instant().truncatedTo(ChronoUnit.HOURS);

		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), TEST_DATUM_STREAM_SERVICE_IDENTIFIER,
				ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(randomLong());
		datumStream.setSchedule("0 0/5 * * * *");
		datumStream.setObjectId(randomLong());
		datumStream.setSourceId(randomString());

		// look up datum stream associated with task
		given(datumStreamDao.get(datumStream.getId())).willReturn(datumStream);

		// resolve datum stream settings
		given(datumStreamSettingsDao.resolveSettings(TEST_USER_ID, datumStream.getConfigId(),
				DEFAULT_DATUM_STREAM_SETTINGS)).willReturn(DEFAULT_DATUM_STREAM_SETTINGS);

		// verify node ownership (returning different user, so not owner)
		final var nodeOwner = new BasicSolarNodeOwnership(datumStream.getObjectId(), -1L, "NZ", UTC,
				true, false);
		given(nodeOwnershipDao.ownershipForNodeId(datumStream.getObjectId())).willReturn(nodeOwner);

		// update task details for ownerhip check failure
		given(taskDao.updateTask(any(), eq(Claimed))).willReturn(true);

		// WHEN
		var task = new CloudDatumStreamPollTaskEntity(datumStream.getId(), Claimed, hour,
				hour.minusSeconds(300));

		Future<CloudDatumStreamPollTaskEntity> result = service.executeTask(task);
		CloudDatumStreamPollTaskEntity resultTask = result.get(1, TimeUnit.MINUTES);

		// THEN
		// @formatter:off
		then(taskDao).should().updateTask(taskCaptor.capture(), eq(Claimed));
		and.then(taskCaptor.getValue())
			.as("Task to update is copy of given task")
			.isNotSameAs(task)
			.as("Task to update has same ID as given task")
			.isEqualTo(task)
			.as("Update task state to Completed to signal error")
			.returns(Completed, from(CloudDatumStreamPollTaskEntity::getState))
			.as("Task execute date is unchanged")
			.returns(task.getExecuteAt(), from(CloudDatumStreamPollTaskEntity::getExecuteAt))
			.as("Task start date is unchanged")
			.returns(task.getStartAt(), from(CloudDatumStreamPollTaskEntity::getStartAt))
			.as("Update task with error details")
			.satisfies(t -> {
				and.then(t.getMessage())
					.as("Message generated for ownership failure")
					.containsIgnoringCase("denied")
					;
				and.then(t.getServiceProps())
					.as("Offending node ID provided in error data")
					.containsEntry(CloudIntegrationsUserEvents.SOURCE_DATA_KEY, datumStream.getObjectId())
					;
			})
			;

		and.then(resultTask)
			.as("Result task is same as passed to DAO for update")
			.isSameAs(taskCaptor.getValue())
			;

		// @formatter:on
	}

	@Test
	public void executeTask_produceDatumWithObjectIdDifferentFromConfiguration() throws Exception {
		// GIVEN
		// submit task
		var future = new CompletableFuture<CloudDatumStreamPollTaskEntity>();
		given(executor.submit(argThat((Callable<CloudDatumStreamPollTaskEntity> call) -> {
			try {
				future.complete(call.call());
			} catch ( Exception e ) {
				future.completeExceptionally(e);
			}
			return true;
		}))).willReturn(future);

		final Instant hour = clock.instant().truncatedTo(ChronoUnit.HOURS);

		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), TEST_DATUM_STREAM_SERVICE_IDENTIFIER,
				ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(randomLong());
		datumStream.setSchedule("0 0/5 * * * *");
		datumStream.setObjectId(randomLong());
		datumStream.setSourceId(randomString());

		// look up datum stream associated with task
		given(datumStreamDao.get(datumStream.getId())).willReturn(datumStream);

		// resolve datum stream settings
		given(datumStreamSettingsDao.resolveSettings(TEST_USER_ID, datumStream.getConfigId(),
				DEFAULT_DATUM_STREAM_SETTINGS)).willReturn(DEFAULT_DATUM_STREAM_SETTINGS);

		// verify node ownership
		final var nodeOwner = new BasicSolarNodeOwnership(datumStream.getObjectId(), TEST_USER_ID, "NZ",
				UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(datumStream.getObjectId())).willReturn(nodeOwner);

		// update task state to "processing"
		given(taskDao.updateTaskState(datumStream.getId(), Executing, Claimed)).willReturn(true);

		// query for data BUT return node ID != datumStream.objectId, which should not be allowed
		final Datum datum1 = new GeneralDatum(
				nodeId(randomLong(), datumStream.getSourceId(), hour.minusSeconds(300)),
				new DatumSamples(Map.of("watts", 123), Map.of("wattHours", 23456L), null));
		given(datumStreamService.datum(same(datumStream), any()))
				.willReturn(new BasicCloudDatumStreamQueryResult(List.of(datum1)));

		// update task details after object ID check failure
		given(taskDao.updateTask(any(), eq(Executing))).willReturn(true);

		// WHEN
		var task = new CloudDatumStreamPollTaskEntity(datumStream.getId(), Claimed, hour,
				hour.minusSeconds(300));

		Future<CloudDatumStreamPollTaskEntity> result = service.executeTask(task);
		CloudDatumStreamPollTaskEntity resultTask = result.get(1, TimeUnit.MINUTES);

		// THEN
		// @formatter:off
		then(datumStreamService).should().datum(same(datumStream), queryFilterCaptor.capture());
		and.then(queryFilterCaptor.getValue())
			.as("The query start date is the startAt of the task")
			.returns(task.getStartAt(), from(CloudDatumStreamQueryFilter::getStartDate))
			.as("The query end date is the current date")
			.returns(clock.instant(), from(CloudDatumStreamQueryFilter::getEndDate))
			;

		then(taskDao).should().updateTask(taskCaptor.capture(), eq(Executing));
		and.then(taskCaptor.getValue())
			.as("Task to update is copy of given task")
			.isNotSameAs(task)
			.as("Task to update has same ID as given task")
			.isEqualTo(task)
			.as("Update task state to Completed to signal error")
			.returns(Completed, from(CloudDatumStreamPollTaskEntity::getState))
			.as("Task execute date is unchanged")
			.returns(task.getExecuteAt(), from(CloudDatumStreamPollTaskEntity::getExecuteAt))
			.as("Task start date is unchanged")
			.returns(task.getStartAt(), from(CloudDatumStreamPollTaskEntity::getStartAt))
			.as("Update task with error details")
			.satisfies(t -> {
				and.then(t.getMessage())
					.as("Message generated for ownership failure")
					.containsIgnoringCase("denied")
					;
				and.then(t.getServiceProps())
					.as("Offending node ID provided in error data")
					.containsEntry(CloudIntegrationsUserEvents.SOURCE_DATA_KEY, datum1.getObjectId())
					;
				and.then(t.getServiceProps())
					.as("Expected node ID provided in error data")
					.containsEntry("expected", datumStream.getObjectId())
				;
			})
			;

		and.then(resultTask)
			.as("Result task is same as passed to DAO for update")
			.isSameAs(taskCaptor.getValue())
			;

		// @formatter:on
	}

	@SuppressWarnings("unchecked")
	@Test
	public void executeTask_shutdown() throws Exception {
		// GIVEN
		// submit task
		final var rejectedException = new RejectedExecutionException("Executor is shut down.");
		given(executor.submit(any(Callable.class))).willThrow(rejectedException);

		final Instant hour = clock.instant().truncatedTo(ChronoUnit.HOURS);

		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), TEST_DATUM_STREAM_SERVICE_IDENTIFIER,
				ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(randomLong());
		datumStream.setSchedule("0 0/5 * * * *");
		datumStream.setObjectId(randomLong());
		datumStream.setSourceId(randomString());

		// update task state to "queued"
		given(taskDao.updateTaskState(datumStream.getId(), Queued, Claimed)).willReturn(true);

		// WHEN
		var task = new CloudDatumStreamPollTaskEntity(datumStream.getId(), Claimed, hour,
				hour.minusSeconds(300));

		// THEN
		// @formatter:off
		and.thenThrownBy(() -> service.executeTask(task), "Task fails to execute")
			.as("The exception cause is the one thrown by the submit() call")
			.isSameAs(rejectedException)
			;
		// @formatter:on
	}

	@Test
	public void executeTask_fluxPublish() throws Exception {
		// GIVEN
		// submit task
		var future = new CompletableFuture<CloudDatumStreamPollTaskEntity>();
		given(executor.submit(argThat((Callable<CloudDatumStreamPollTaskEntity> call) -> {
			try {
				future.complete(call.call());
			} catch ( Exception e ) {
				future.completeExceptionally(e);
			}
			return true;
		}))).willReturn(future);

		final Instant hour = clock.instant().truncatedTo(ChronoUnit.HOURS);

		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), TEST_DATUM_STREAM_SERVICE_IDENTIFIER,
				ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(randomLong());
		datumStream.setSchedule("0 0/5 * * * *");
		datumStream.setObjectId(randomLong());
		datumStream.setSourceId(randomString());

		// look up datum stream associated with task
		given(datumStreamDao.get(datumStream.getId())).willReturn(datumStream);

		// resolve datum stream settings (SolarIn OFF, SolarFlux ON)
		BasicCloudDatumStreamSettings datumStreamSettings = new BasicCloudDatumStreamSettings(false,
				true);
		given(datumStreamSettingsDao.resolveSettings(TEST_USER_ID, datumStream.getConfigId(),
				DEFAULT_DATUM_STREAM_SETTINGS)).willReturn(datumStreamSettings);

		// verify node ownership
		final var nodeOwner = new BasicSolarNodeOwnership(datumStream.getObjectId(), TEST_USER_ID, "NZ",
				UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(datumStream.getObjectId())).willReturn(nodeOwner);

		// update task state to "processing"
		given(taskDao.updateTaskState(datumStream.getId(), Executing, Claimed)).willReturn(true);

		// query for data associated with service configured on datum stream
		// here we return a datum for "5 min ago"
		final Datum datum1 = new GeneralDatum(
				nodeId(datumStream.getObjectId(), datumStream.getSourceId(), hour.minusSeconds(300)),
				new DatumSamples(Map.of("watts", 123), Map.of("wattHours", 23456L), null));
		final Datum datum2 = new GeneralDatum(
				nodeId(datumStream.getObjectId(), datumStream.getSourceId(), hour.minusSeconds(120)),
				new DatumSamples(Map.of("watts", 234), Map.of("wattHours", 34567L), null));
		given(datumStreamService.datum(same(datumStream), any()))
				.willReturn(new BasicCloudDatumStreamQueryResult(List.of(datum1, datum2)));

		// post datum to SolarFlux
		given(fluxProcessor.processDatum(any())).willReturn(true);

		// update task details
		given(taskDao.updateTask(any(), eq(Executing))).willReturn(true);

		// WHEN
		var task = new CloudDatumStreamPollTaskEntity(datumStream.getId(), Claimed, hour,
				hour.minusSeconds(300));

		Future<CloudDatumStreamPollTaskEntity> result = service.executeTask(task);
		CloudDatumStreamPollTaskEntity resultTask = result.get(1, TimeUnit.MINUTES);

		// THEN
		// @formatter:off
		then(datumStreamService).should().datum(same(datumStream), queryFilterCaptor.capture());
		and.then(queryFilterCaptor.getValue())
			.as("The query start date is the startAt of the task")
			.returns(task.getStartAt(), from(CloudDatumStreamQueryFilter::getStartDate))
			.as("The query end date is the current date")
			.returns(clock.instant(), from(CloudDatumStreamQueryFilter::getEndDate))
			;

		then(taskDao).should().updateTask(taskCaptor.capture(), eq(Executing));
		and.then(taskCaptor.getValue())
			.as("Task to update is copy of given task")
			.isNotSameAs(task)
			.as("Task to update has same ID as given task")
			.isEqualTo(task)
			.as("Update task state to Queued to run again")
			.returns(Queued, from(CloudDatumStreamPollTaskEntity::getState))
			.as("Update task execute date to next time based on configuration schedule (every 5min)")
			.returns(task.getExecuteAt().plusSeconds(300), from(CloudDatumStreamPollTaskEntity::getExecuteAt))
			.as("Update task start date to highest date of datum captured")
			.returns(datum2.getTimestamp(), from(CloudDatumStreamPollTaskEntity::getStartAt))
			.as("No message generated for successful execution")
			.returns(null, from(CloudDatumStreamPollTaskEntity::getMessage))
			.as("No service properties generated for successful execution")
			.returns(null, from(CloudDatumStreamPollTaskEntity::getServiceProperties))
			;

		and.then(resultTask)
			.as("Result task is same as passed to DAO for update")
			.isSameAs(taskCaptor.getValue())
			;

		then(fluxProcessor).should(times(2)).processDatum(generalNodeDatumCaptor.capture());
		and.then(generalNodeDatumCaptor.getAllValues())
			.as("Both datum posted to SolarFlux")
			.hasSize(2)
			.satisfies(list -> {
				and.then(list)
					.element(0, type(GeneralNodeDatum.class))
					.as("GeneralNodeDatum ID derived from datum")
					.returns(new GeneralNodeDatumPK(datum1.getObjectId(), datum1.getTimestamp(), datum1.getSourceId()),
							from(GeneralNodeDatum::getId))
					.as("GeneralNodeDatum properties derviced from datum")
					.returns(datum1.getSampleData(), from(GeneralNodeDatum::getSampleData))
					;
				and.then(list)
					.element(1, type(GeneralNodeDatum.class))
					.as("GeneralNodeDatum ID derived from datum")
					.returns(new GeneralNodeDatumPK(datum2.getObjectId(), datum2.getTimestamp(), datum2.getSourceId()),
							from(GeneralNodeDatum::getId))
					.as("GeneralNodeDatum properties derviced from datum")
					.returns(datum2.getSampleData(), from(GeneralNodeDatum::getSampleData))
					;
			})
			;

		// @formatter:on
	}

	@Test
	public void executeTask_remoteException_clientHttpError() throws Exception {
		// GIVEN
		// submit task
		var future = new CompletableFuture<CloudDatumStreamPollTaskEntity>();
		given(executor.submit(argThat((Callable<CloudDatumStreamPollTaskEntity> call) -> {
			try {
				future.complete(call.call());
			} catch ( Exception e ) {
				future.completeExceptionally(e);
			}
			return true;
		}))).willReturn(future);

		final Instant hour = clock.instant().truncatedTo(ChronoUnit.HOURS);

		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), TEST_DATUM_STREAM_SERVICE_IDENTIFIER,
				ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(randomLong());
		datumStream.setSchedule("0 0/5 * * * *");
		datumStream.setObjectId(randomLong());
		datumStream.setSourceId(randomString());

		// look up datum stream associated with task
		given(datumStreamDao.get(datumStream.getId())).willReturn(datumStream);

		// resolve datum stream settings
		given(datumStreamSettingsDao.resolveSettings(TEST_USER_ID, datumStream.getConfigId(),
				DEFAULT_DATUM_STREAM_SETTINGS)).willReturn(DEFAULT_DATUM_STREAM_SETTINGS);

		// verify node ownership
		final var nodeOwner = new BasicSolarNodeOwnership(datumStream.getObjectId(), TEST_USER_ID, "NZ",
				UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(datumStream.getObjectId())).willReturn(nodeOwner);

		// update task state to "processing"
		given(taskDao.updateTaskState(datumStream.getId(), Executing, Claimed)).willReturn(true);

		// query for data associated with service configured on datum stream; but throw 404 Not Found
		final String httpClientErrorExceptionMessage = randomString();
		final RemoteServiceException remoteServiceException = new RemoteServiceException("Remote error",
				HttpClientErrorException.create(httpClientErrorExceptionMessage, HttpStatus.NOT_FOUND,
						"404 Not Found", new HttpHeaders(), new byte[0], null));
		given(datumStreamService.datum(same(datumStream), any())).willThrow(remoteServiceException);

		// update task details
		given(taskDao.updateTask(any(), eq(Executing))).willReturn(true);

		// WHEN
		var task = new CloudDatumStreamPollTaskEntity(datumStream.getId(), Claimed, hour,
				hour.minusSeconds(300));

		Future<CloudDatumStreamPollTaskEntity> result = service.executeTask(task);

		// THEN
		// @formatter:off
		then(taskDao).should().updateTask(taskCaptor.capture(), eq(Executing));
		and.then(taskCaptor.getValue())
			.as("Task to update is copy of given task")
			.isNotSameAs(task)
			.as("Task to update has same ID as given task")
			.isEqualTo(task)
			.as("Update task state to Queued to run again after client HTTP error")
			.returns(Queued, from(CloudDatumStreamPollTaskEntity::getState))
			.as("Update task execute date to 1min in future")
			.returns(clock.instant().plusSeconds(60), from(CloudDatumStreamPollTaskEntity::getExecuteAt))
			.as("Update task start date unchanged")
			.returns(task.getStartAt(), from(CloudDatumStreamPollTaskEntity::getStartAt))
			.as("Error message saved")
			.returns("Error executing poll task.", from(CloudDatumStreamPollTaskEntity::getMessage))
			.as("Service properties saved with exception message")
			.returns(Map.of(
					"message", httpClientErrorExceptionMessage,
					"errorCount", 1L),
				from(CloudDatumStreamPollTaskEntity::getServiceProperties))
			;

		and.thenThrownBy(() -> {
				result.get(1, TimeUnit.MINUTES);
			}, "ExecutionException thrown")
			.isInstanceOf(ExecutionException.class)
			.cause()
			.isSameAs(remoteServiceException)
			;

		// @formatter:on
	}

	/**
	 * The task stops when the security token of its datum stream does not allow
	 * it any more, and does not store any datum.
	 */
	@Test
	public void executeTask_tokenNotAllowed() throws Exception {
		// GIVEN
		// submit task
		var future = new CompletableFuture<CloudDatumStreamPollTaskEntity>();
		given(executor.submit(argThat((Callable<CloudDatumStreamPollTaskEntity> call) -> {
			try {
				future.complete(call.call());
			} catch ( Exception e ) {
				future.completeExceptionally(e);
			}
			return true;
		}))).willReturn(future);

		final Instant hour = clock.instant().truncatedTo(ChronoUnit.HOURS);

		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), TEST_DATUM_STREAM_SERVICE_IDENTIFIER,
				ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(randomLong());
		datumStream.setSchedule("0 0/5 * * * *");
		datumStream.setObjectId(randomLong());
		datumStream.setSourceId(randomString());

		// look up datum stream associated with task
		given(datumStreamDao.get(datumStream.getId())).willReturn(datumStream);

		// resolve datum stream settings
		given(datumStreamSettingsDao.resolveSettings(TEST_USER_ID, datumStream.getConfigId(),
				DEFAULT_DATUM_STREAM_SETTINGS)).willReturn(DEFAULT_DATUM_STREAM_SETTINGS);

		// verify node ownership
		final var nodeOwner = new BasicSolarNodeOwnership(datumStream.getObjectId(), TEST_USER_ID, "NZ",
				UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(datumStream.getObjectId())).willReturn(nodeOwner);

		// update task state to "processing"
		given(taskDao.updateTaskState(datumStream.getId(), Executing, Claimed)).willReturn(true);

		// query for data associated with service configured on datum stream; but not allowed by the
		// security token the datum stream was saved with
		final String deniedMessage = "Not allowed by security token.";
		final AuthorizationException deniedException = new AuthorizationException(
				AuthorizationException.Reason.ACCESS_DENIED, datumStream.getConfigId(),
				new SecurityException(deniedMessage));
		given(datumStreamService.datum(same(datumStream), any())).willThrow(deniedException);

		// update task details
		given(taskDao.updateTask(any(), eq(Executing))).willReturn(true);

		// WHEN
		var task = new CloudDatumStreamPollTaskEntity(datumStream.getId(), Claimed, hour,
				hour.minusSeconds(300));

		Future<CloudDatumStreamPollTaskEntity> result = service.executeTask(task);

		// THEN
		// @formatter:off
		then(taskDao).should().updateTask(taskCaptor.capture(), eq(Executing));
		and.then(taskCaptor.getValue())
			.as("Task to update is copy of given task")
			.isNotSameAs(task)
			.as("Task to update has same ID as given task")
			.isEqualTo(task)
			.as("Update task state to Completed so it does not run again")
			.returns(Completed, from(CloudDatumStreamPollTaskEntity::getState))
			.as("Update task start date unchanged")
			.returns(task.getStartAt(), from(CloudDatumStreamPollTaskEntity::getStartAt))
			.as("Error message saved")
			.returns("Error executing poll task.", from(CloudDatumStreamPollTaskEntity::getMessage))
			.as("Service properties saved with exception message")
			.returns(Map.of(
					"message", deniedMessage,
					"errorCount", 1L),
				from(CloudDatumStreamPollTaskEntity::getServiceProperties))
			;

		and.thenThrownBy(() -> {
				result.get(1, TimeUnit.MINUTES);
			}, "ExecutionException thrown")
			.isInstanceOf(ExecutionException.class)
			.cause()
			.isSameAs(deniedException)
			;

		// @formatter:on
		then(datumDao).shouldHaveNoInteractions();
	}

	@Test
	public void executeTask_remoteException_unknownHost() throws Exception {
		// GIVEN
		// submit task
		var future = new CompletableFuture<CloudDatumStreamPollTaskEntity>();
		given(executor.submit(argThat((Callable<CloudDatumStreamPollTaskEntity> call) -> {
			try {
				future.complete(call.call());
			} catch ( Exception e ) {
				future.completeExceptionally(e);
			}
			return true;
		}))).willReturn(future);

		final Instant hour = clock.instant().truncatedTo(ChronoUnit.HOURS);

		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), TEST_DATUM_STREAM_SERVICE_IDENTIFIER,
				ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(randomLong());
		datumStream.setSchedule("0 0/5 * * * *");
		datumStream.setObjectId(randomLong());
		datumStream.setSourceId(randomString());

		// look up datum stream associated with task
		given(datumStreamDao.get(datumStream.getId())).willReturn(datumStream);

		// resolve datum stream settings
		given(datumStreamSettingsDao.resolveSettings(TEST_USER_ID, datumStream.getConfigId(),
				DEFAULT_DATUM_STREAM_SETTINGS)).willReturn(DEFAULT_DATUM_STREAM_SETTINGS);

		// verify node ownership
		final var nodeOwner = new BasicSolarNodeOwnership(datumStream.getObjectId(), TEST_USER_ID, "NZ",
				UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(datumStream.getObjectId())).willReturn(nodeOwner);

		// update task state to "processing"
		given(taskDao.updateTaskState(datumStream.getId(), Executing, Claimed)).willReturn(true);

		// query for data associated with service configured on datum stream, with the HTTP helper that cloud
		// services use; but the host cannot be resolved (a label of a DNS name is limited to 63 characters)
		final var http = new RestClientHelper(clock, LoggerFactory.getLogger(getClass()),
				userEventAppenderBiz, RestClient.create(), INTEGRATION_POLL_ERROR_TAGS,
				Encryptors.noOpText(), _ -> null);
		final URI uri = URI.create("http://%s.invalid/".formatted("x".repeat(64)));
		given(datumStreamService.datum(same(datumStream), any())).willAnswer(_ -> http
				.httpGet("List data", datumStream, String.class, _ -> uri, (_, res) -> res.getBody()));

		// update task details
		given(taskDao.updateTask(any(), eq(Executing))).willReturn(true);

		// WHEN
		var task = new CloudDatumStreamPollTaskEntity(datumStream.getId(), Claimed, hour,
				hour.minusSeconds(300));

		Future<CloudDatumStreamPollTaskEntity> result = service.executeTask(task);

		// THEN
		// @formatter:off
		then(taskDao).should().updateTask(taskCaptor.capture(), eq(Executing));
		and.then(taskCaptor.getValue())
			.as("Task to update is copy of given task")
			.isNotSameAs(task)
			.as("Task to update has same ID as given task")
			.isEqualTo(task)
			.as("Update task state to Queued to run again, as the host might be resolved next time")
			.returns(Queued, from(CloudDatumStreamPollTaskEntity::getState))
			.as("Update task execute date to 1min in future")
			.returns(clock.instant().plusSeconds(60), from(CloudDatumStreamPollTaskEntity::getExecuteAt))
			.as("Update task start date unchanged")
			.returns(task.getStartAt(), from(CloudDatumStreamPollTaskEntity::getStartAt))
			.as("Error message saved")
			.returns("Error executing poll task.", from(CloudDatumStreamPollTaskEntity::getMessage))
			.extracting(CloudDatumStreamPollTaskEntity::getServiceProperties, map(String.class, Object.class))
			.as("Error counted, so the task is stopped if this goes on")
			.containsEntry("errorCount", 1L)
			.as("Service properties saved with exception message")
			.hasEntrySatisfying("message", m -> {
				and.then(m).asString().contains(uri.getHost());
			})
			;

		and.thenThrownBy(() -> {
				result.get(1, TimeUnit.MINUTES);
			}, "ExecutionException thrown")
			.isInstanceOf(ExecutionException.class)
			.cause()
			.isInstanceOf(RemoteServiceException.class)
			.hasRootCauseInstanceOf(UnknownHostException.class)
			;

		// @formatter:on
	}

	@Test
	public void executeTask_remoteException_lockNotAcquired() throws Exception {
		// GIVEN
		// submit task
		var future = new CompletableFuture<CloudDatumStreamPollTaskEntity>();
		given(executor.submit(argThat((Callable<CloudDatumStreamPollTaskEntity> call) -> {
			try {
				future.complete(call.call());
			} catch ( Exception e ) {
				future.completeExceptionally(e);
			}
			return true;
		}))).willReturn(future);

		final Instant hour = clock.instant().truncatedTo(ChronoUnit.HOURS);

		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), TEST_DATUM_STREAM_SERVICE_IDENTIFIER,
				ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(randomLong());
		datumStream.setSchedule("0 0/5 * * * *");
		datumStream.setObjectId(randomLong());
		datumStream.setSourceId(randomString());

		// look up datum stream associated with task
		given(datumStreamDao.get(datumStream.getId())).willReturn(datumStream);

		// resolve datum stream settings
		given(datumStreamSettingsDao.resolveSettings(TEST_USER_ID, datumStream.getConfigId(),
				DEFAULT_DATUM_STREAM_SETTINGS)).willReturn(DEFAULT_DATUM_STREAM_SETTINGS);

		// verify node ownership
		final var nodeOwner = new BasicSolarNodeOwnership(datumStream.getObjectId(), TEST_USER_ID, "NZ",
				UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(datumStream.getObjectId())).willReturn(nodeOwner);

		// update task state to "processing"
		given(taskDao.updateTaskState(datumStream.getId(), Executing, Claimed)).willReturn(true);

		// query for data associated with service configured on datum stream; but fail to
		// acquire a lock (such as to authorize an OAuth client)
		final String lockExceptionMessage = randomString();
		final RemoteServiceException remoteServiceException = new RemoteServiceException("Remote error",
				new CannotAcquireLockException("Lock not acquired",
						new SQLException(lockExceptionMessage)));
		given(datumStreamService.datum(same(datumStream), any())).willThrow(remoteServiceException);

		// update task details
		given(taskDao.updateTask(any(), eq(Executing))).willReturn(true);

		// WHEN
		var task = new CloudDatumStreamPollTaskEntity(datumStream.getId(), Claimed, hour,
				hour.minusSeconds(300));

		Future<CloudDatumStreamPollTaskEntity> result = service.executeTask(task);

		// THEN
		// @formatter:off
		then(taskDao).should().updateTask(taskCaptor.capture(), eq(Executing));
		and.then(taskCaptor.getValue())
			.as("Task to update is copy of given task")
			.isNotSameAs(task)
			.as("Task to update has same ID as given task")
			.isEqualTo(task)
			.as("Update task state to Queued to run again after lock not acquired")
			.returns(Queued, from(CloudDatumStreamPollTaskEntity::getState))
			.as("Update task execute date to 1min in future")
			.returns(clock.instant().plusSeconds(60), from(CloudDatumStreamPollTaskEntity::getExecuteAt))
			.as("Update task start date unchanged")
			.returns(task.getStartAt(), from(CloudDatumStreamPollTaskEntity::getStartAt))
			.as("Error message saved")
			.returns("Error executing poll task.", from(CloudDatumStreamPollTaskEntity::getMessage))
			.as("Service properties saved with exception message")
			.returns(Map.of(
					"message", lockExceptionMessage,
					"errorCount", 1L),
				from(CloudDatumStreamPollTaskEntity::getServiceProperties))
			;

		and.thenThrownBy(() -> {
				result.get(1, TimeUnit.MINUTES);
			}, "ExecutionException thrown")
			.isInstanceOf(ExecutionException.class)
			.cause()
			.isSameAs(remoteServiceException)
			;

		// @formatter:on
	}

	@Test
	public void executeTask_remoteException_clientHttpError_requeueGiveUp() throws Exception {
		// GIVEN
		// submit task
		var future = new CompletableFuture<CloudDatumStreamPollTaskEntity>();
		given(executor.submit(argThat((Callable<CloudDatumStreamPollTaskEntity> call) -> {
			try {
				future.complete(call.call());
			} catch ( Exception e ) {
				future.completeExceptionally(e);
			}
			return true;
		}))).willReturn(future);

		final Instant hour = clock.instant().truncatedTo(ChronoUnit.HOURS);

		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), TEST_DATUM_STREAM_SERVICE_IDENTIFIER,
				ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(randomLong());
		datumStream.setSchedule("0 0/5 * * * *");
		datumStream.setObjectId(randomLong());
		datumStream.setSourceId(randomString());

		// look up datum stream associated with task
		given(datumStreamDao.get(datumStream.getId())).willReturn(datumStream);

		// resolve datum stream settings
		given(datumStreamSettingsDao.resolveSettings(TEST_USER_ID, datumStream.getConfigId(),
				DEFAULT_DATUM_STREAM_SETTINGS)).willReturn(DEFAULT_DATUM_STREAM_SETTINGS);

		// verify node ownership
		final var nodeOwner = new BasicSolarNodeOwnership(datumStream.getObjectId(), TEST_USER_ID, "NZ",
				UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(datumStream.getObjectId())).willReturn(nodeOwner);

		// update task state to "processing"
		given(taskDao.updateTaskState(datumStream.getId(), Executing, Claimed)).willReturn(true);

		// query for data associated with service configured on datum stream; but throw 404 Not Found
		final String httpClientErrorExceptionMessage = randomString();
		final RemoteServiceException remoteServiceException = new RemoteServiceException("Remote error",
				HttpClientErrorException.create(httpClientErrorExceptionMessage, HttpStatus.NOT_FOUND,
						"404 Not Found", new HttpHeaders(), new byte[0], null));
		given(datumStreamService.datum(same(datumStream), any())).willThrow(remoteServiceException);

		// update task details
		given(taskDao.updateTask(any(), eq(Executing))).willReturn(true);

		// WHEN
		var task = new CloudDatumStreamPollTaskEntity(datumStream.getId(), Claimed, hour,
				hour.minusSeconds(300));

		// make it so we've hit the requeue maximum count
		Map<String, Object> taskProps = new LinkedHashMap<>(4);
		taskProps.put(ERROR_COUNT_DATA_KEY, service.getRequeueErrorCountMaximum());
		task.putServiceProps(taskProps);

		Future<CloudDatumStreamPollTaskEntity> result = service.executeTask(task);

		// THEN
		// @formatter:off
		then(taskDao).should().updateTask(taskCaptor.capture(), eq(Executing));
		and.then(taskCaptor.getValue())
			.as("Task to update is copy of given task")
			.isNotSameAs(task)
			.as("Task to update has same ID as given task")
			.isEqualTo(task)
			.as("Update task state to Compelted to NOT run again after client HTTP error because of requeue maximum")
			.returns(Completed, from(CloudDatumStreamPollTaskEntity::getState))
			.as("Task execute date unchanged")
			.returns(task.getExecuteAt(), from(CloudDatumStreamPollTaskEntity::getExecuteAt))
			.as("Task start date unchanged")
			.returns(task.getStartAt(), from(CloudDatumStreamPollTaskEntity::getStartAt))
			.as("Error message saved")
			.returns("Error executing poll task.", from(CloudDatumStreamPollTaskEntity::getMessage))
			.as("Service properties saved with exception message")
			.returns(Map.of(
					"message", httpClientErrorExceptionMessage,
					"errorCount", 101L),
				from(CloudDatumStreamPollTaskEntity::getServiceProperties))
			;

		and.thenThrownBy(() -> {
				result.get(1, TimeUnit.MINUTES);
			}, "ExecutionException thrown")
			.isInstanceOf(ExecutionException.class)
			.cause()
			.isSameAs(remoteServiceException)
			;

		// @formatter:on
	}

	@Test
	public void resetTasks() {
		// GIVEN
		final Instant ts = Instant.now();
		final int resetCount = RNG.nextInt(Integer.MAX_VALUE);
		given(taskDao.resetAbandondedExecutingTasks(ts)).willReturn(resetCount);

		// WHEN
		int result = service.resetAbandondedExecutingTasks(ts);

		and.then(result).as("DAO result returned").isEqualTo(resetCount);
	}

	@Test
	public void executeTask_remoteException_clientHttpError_oldExecuteAt() throws Exception {
		// GIVEN
		// submit task
		var future = new CompletableFuture<CloudDatumStreamPollTaskEntity>();
		given(executor.submit(argThat((Callable<CloudDatumStreamPollTaskEntity> call) -> {
			try {
				future.complete(call.call());
			} catch ( Exception e ) {
				future.completeExceptionally(e);
			}
			return true;
		}))).willReturn(future);

		final Instant oldHour = clock.instant().truncatedTo(ChronoUnit.HOURS).minus(1, ChronoUnit.HOURS);

		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), TEST_DATUM_STREAM_SERVICE_IDENTIFIER,
				ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(randomLong());
		datumStream.setSchedule("0 0/5 * * * *");
		datumStream.setObjectId(randomLong());
		datumStream.setSourceId(randomString());

		// look up datum stream associated with task
		given(datumStreamDao.get(datumStream.getId())).willReturn(datumStream);

		// resolve datum stream settings
		given(datumStreamSettingsDao.resolveSettings(TEST_USER_ID, datumStream.getConfigId(),
				DEFAULT_DATUM_STREAM_SETTINGS)).willReturn(DEFAULT_DATUM_STREAM_SETTINGS);

		// verify node ownership
		final var nodeOwner = new BasicSolarNodeOwnership(datumStream.getObjectId(), TEST_USER_ID, "NZ",
				UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(datumStream.getObjectId())).willReturn(nodeOwner);

		// update task state to "processing"
		given(taskDao.updateTaskState(datumStream.getId(), Executing, Claimed)).willReturn(true);

		// query for data associated with service configured on datum stream; but throw 429
		final String httpClientErrorExceptionMessage = randomString();
		final RemoteServiceException remoteServiceException = new RemoteServiceException("Remote error",
				HttpClientErrorException.create(httpClientErrorExceptionMessage,
						HttpStatus.TOO_MANY_REQUESTS, "429 Too Many Requests", new HttpHeaders(),
						new byte[0], null));
		given(datumStreamService.datum(same(datumStream), any())).willThrow(remoteServiceException);

		// update task details
		given(taskDao.updateTask(any(), eq(Executing))).willReturn(true);

		// WHEN
		var task = new CloudDatumStreamPollTaskEntity(datumStream.getId(), Claimed, oldHour,
				oldHour.minusSeconds(300));

		Future<CloudDatumStreamPollTaskEntity> result = service.executeTask(task);

		// THEN
		// @formatter:off
		then(taskDao).should().updateTask(taskCaptor.capture(), eq(Executing));
		and.then(taskCaptor.getValue())
			.as("Task to update is copy of given task")
			.isNotSameAs(task)
			.as("Task to update has same ID as given task")
			.isEqualTo(task)
			.as("Update task state to Queued to run again after client HTTP error")
			.returns(Queued, from(CloudDatumStreamPollTaskEntity::getState))
			.as("Update task execute date to 1min in future")
			.returns(clock.instant().plusSeconds(60), from(CloudDatumStreamPollTaskEntity::getExecuteAt))
			.as("Update task start date unchanged")
			.returns(task.getStartAt(), from(CloudDatumStreamPollTaskEntity::getStartAt))
			.as("Error message saved")
			.returns("Error executing poll task.", from(CloudDatumStreamPollTaskEntity::getMessage))
			.as("Service properties saved with exception message")
			.returns(Map.of(
					"message", httpClientErrorExceptionMessage,
					"errorCount", 1L),
				from(CloudDatumStreamPollTaskEntity::getServiceProperties))
			;

		and.thenThrownBy(() -> {
				result.get(1, TimeUnit.MINUTES);
			}, "ExecutionException thrown")
			.isInstanceOf(ExecutionException.class)
			.cause()
			.isSameAs(remoteServiceException)
			;

		// @formatter:on
	}

	@Test
	public void executeTask_rakeConflict() throws Exception {
		// GIVEN
		// submit task
		var future = new CompletableFuture<CloudDatumStreamPollTaskEntity>();
		given(executor.submit(argThat((Callable<CloudDatumStreamPollTaskEntity> call) -> {
			try {
				future.complete(call.call());
			} catch ( Exception e ) {
				future.completeExceptionally(e);
			}
			return true;
		}))).willReturn(future);

		final Instant hour = clock.instant().truncatedTo(ChronoUnit.HOURS);

		final CloudDatumStreamConfiguration datumStream = new CloudDatumStreamConfiguration(TEST_USER_ID,
				randomLong(), now(), randomString(), TEST_DATUM_STREAM_SERVICE_IDENTIFIER,
				ObjectDatumKind.Node);
		datumStream.setDatumStreamMappingId(randomLong());
		datumStream.setSchedule("0 0/5 * * * *");
		datumStream.setObjectId(randomLong());
		datumStream.setSourceId(randomString());

		// look up datum stream associated with task
		given(datumStreamDao.get(datumStream.getId())).willReturn(datumStream);

		// resolve datum stream settings
		given(datumStreamSettingsDao.resolveSettings(TEST_USER_ID, datumStream.getConfigId(),
				DEFAULT_DATUM_STREAM_SETTINGS)).willReturn(DEFAULT_DATUM_STREAM_SETTINGS);

		// verify node ownership
		final var nodeOwner = new BasicSolarNodeOwnership(datumStream.getObjectId(), TEST_USER_ID, "NZ",
				UTC, true, false);
		given(nodeOwnershipDao.ownershipForNodeId(datumStream.getObjectId())).willReturn(nodeOwner);

		// verify rake task
		final CloudDatumStreamRakeTaskEntity rakeTask = new CloudDatumStreamRakeTaskEntity(TEST_USER_ID,
				randomLong(), hour, datumStream.getConfigId(), Executing, hour, Period.ofDays(3));
		given(rakeTaskDao.findFiltered(any())).willReturn(new BasicFilterResults<>(List.of(rakeTask)));

		// update task details back to Queued with error data
		given(taskDao.updateTask(any(), eq(Claimed))).willReturn(true);

		// WHEN
		var task = new CloudDatumStreamPollTaskEntity(datumStream.getId(), Claimed, hour,
				hour.minusSeconds(300));

		Future<CloudDatumStreamPollTaskEntity> result = service.executeTask(task);
		CloudDatumStreamPollTaskEntity resultTask = result.get(1, TimeUnit.MINUTES);

		// THEN
		// @formatter:off
		then(rakeTaskDao).should().findFiltered(rakeTaskFilterCaptor.capture());
		and.then(rakeTaskFilterCaptor.getValue())
			.as("Search rake tasks include user ID criteria")
			.returns(datumStream.getUserId(), from(CloudDatumStreamRakeTaskFilter::getUserId))
			.as("Search rake tasks for given datum stream")
			.returns(datumStream.getConfigId(), from(CloudDatumStreamRakeTaskFilter::getDatumStreamId))
			.as("Search rake tasks for active state")
			.returns(new BasicClaimableJobState[] { BasicClaimableJobState.Claimed, BasicClaimableJobState.Executing },
					from(CloudDatumStreamRakeTaskFilter::getClaimableJobStates));
			;

		then(taskDao).should().updateTask(taskCaptor.capture(), eq(Claimed));
		and.then(taskCaptor.getValue())
			.as("Task to update is copy of given task")
			.isNotSameAs(task)
			.as("Task to update has same ID as given task")
			.isEqualTo(task)
			.as("Update task state to Queued to run again")
			.returns(Queued, from(CloudDatumStreamPollTaskEntity::getState))
			.as("Task start date is unchanged")
			.returns(task.getStartAt(), from(CloudDatumStreamPollTaskEntity::getStartAt))
			.as("Error detail service properties generated with rake task details")
			.returns(Map.of(
						CONFIG_SUB_ID_DATA_KEY, rakeTask.getConfigId(),
						DATE_OFFSET_DATA_KEY, rakeTask.getOffset().toString()),
					from(CloudDatumStreamPollTaskEntity::getServiceProperties))
			.satisfies(t -> {
				and.then(t.getExecuteAt())
					.as("Update task execute date to +1min")
					.isCloseTo(clock.instant().plus(service.getFastRescheduleAmount()), within(1, ChronoUnit.MINUTES))
					;
				and.then(t.getMessage())
					.as("Message generated about rake conflict")
					.containsIgnoringCase("rake task active")
					;
			})
			;

		then(userEventAppenderBiz).should(times(1)).addEvent(eq(TEST_USER_ID), logEventCaptor.capture());
		and.then(logEventCaptor.getAllValues())
			.as("Event for reset generated")
			.hasSize(1)
			.satisfies(events -> {
				and.then(events).element(0)
					.as("Task reset event generated")
					.isNotNull()
					.as("Error poll tags provided in event")
					.returns(INTEGRATION_POLL_ERROR_TAGS.toArray(String[]::new), from(LogEventInfo::getTags))
					.extracting(e -> JsonUtils.getStringMap(e.getData()), map(String.class, Object.class))
					.as("Rake task details provided in event data")
					.containsExactlyInAnyOrderEntriesOf(Map.of(
							CONFIG_ID_DATA_KEY, datumStream.getConfigId(),
							CONFIG_SUB_ID_DATA_KEY, rakeTask.getConfigId(),
							DATE_OFFSET_DATA_KEY, rakeTask.getOffset().toString()
						)
					)
					;
			})
			;

		and.then(resultTask)
			.as("Result task is same as passed to DAO for update")
			.isSameAs(taskCaptor.getValue())
			;

		// @formatter:on
	}

}
