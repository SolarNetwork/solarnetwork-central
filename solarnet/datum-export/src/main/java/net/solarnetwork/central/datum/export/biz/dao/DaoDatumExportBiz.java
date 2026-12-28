/* ==================================================================
 * DaoDatumExportBiz.java - 18/04/2018 5:57:03 AM
 *
 * Copyright 2018 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.datum.export.biz.dao;

import static java.util.Collections.singleton;
import static java.util.Collections.singletonMap;
import static java.util.stream.Collectors.toUnmodifiableMap;
import static net.solarnetwork.central.datum.v2.support.DatumUtils.criteriaFromFilter;
import static net.solarnetwork.central.domain.CommonUserEvents.eventForUserRelatedKey;
import static net.solarnetwork.util.NumberUtils.down;
import static net.solarnetwork.util.ObjectUtils.nonnull;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.io.IOException;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.TransactionTemplate;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.datum.biz.QueryAuditor;
import net.solarnetwork.central.datum.domain.AggregateGeneralNodeDatumFilter;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumFilterMatch;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumPK;
import net.solarnetwork.central.datum.export.biz.DatumExportBiz;
import net.solarnetwork.central.datum.export.biz.DatumExportDestinationService;
import net.solarnetwork.central.datum.export.biz.DatumExportOutputFormatService;
import net.solarnetwork.central.datum.export.biz.DatumExportService;
import net.solarnetwork.central.datum.export.dao.DatumExportTaskInfoDao;
import net.solarnetwork.central.datum.export.domain.BasicConfiguration;
import net.solarnetwork.central.datum.export.domain.BasicDatumExportResult;
import net.solarnetwork.central.datum.export.domain.BasicDestinationConfiguration;
import net.solarnetwork.central.datum.export.domain.BasicOutputConfiguration;
import net.solarnetwork.central.datum.export.domain.Configuration;
import net.solarnetwork.central.datum.export.domain.DatumExportRequest;
import net.solarnetwork.central.datum.export.domain.DatumExportResource;
import net.solarnetwork.central.datum.export.domain.DatumExportResult;
import net.solarnetwork.central.datum.export.domain.DatumExportState;
import net.solarnetwork.central.datum.export.domain.DatumExportStatus;
import net.solarnetwork.central.datum.export.domain.DatumExportTaskInfo;
import net.solarnetwork.central.datum.export.domain.DatumExportUserEvents;
import net.solarnetwork.central.datum.export.domain.OutputConfiguration;
import net.solarnetwork.central.datum.export.domain.ScheduleType;
import net.solarnetwork.central.datum.export.support.DatumExportException;
import net.solarnetwork.central.datum.v2.dao.BasicDatumCriteria;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.domain.LogEventInfo;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.dao.BasicBulkExportOptions;
import net.solarnetwork.dao.BulkExportingDao.ExportCallback;
import net.solarnetwork.dao.BulkExportingDao.ExportCallbackAction;
import net.solarnetwork.domain.BasicIdentifiableConfiguration;
import net.solarnetwork.domain.Identity;
import net.solarnetwork.event.AppEventPublisher;
import net.solarnetwork.service.IdentifiableConfiguration;
import net.solarnetwork.service.ProgressListener;
import net.solarnetwork.service.ServiceLifecycleObserver;
import net.solarnetwork.settings.SettingSpecifierProvider;
import net.solarnetwork.settings.support.SettingUtils;
import net.solarnetwork.util.CountTracker;
import net.solarnetwork.util.StringLongMapping;

/**
 * DAO-based implementation of {@link DatumExportBiz}.
 *
 * @author matt
 * @version 2.6
 */
public class DaoDatumExportBiz
		implements DatumExportBiz, ServiceLifecycleObserver, DatumExportUserEvents {

	/** The datum export task name. */
	public static final String DATUM_EXPORT_NAME = "datum-export";

	/** The default query page size. */
	public static final int DEFAULT_QUERY_PAGE_SIZE = 1000;

	/** The reason a user event gives for an internal error. */
	private static final String INTERNAL_ERROR_MESSAGE = "The datum could not be exported because of an internal error.";

	private final ConcurrentMap<String, DatumExportTask> taskMap = new ConcurrentHashMap<>(16);
	private final Logger log = LoggerFactory.getLogger(getClass());

	private final InstantSource clock;
	private final UserEventAppenderBiz userEventAppenderBiz;
	private final DatumExportTaskInfoDao taskDao;
	private final DatumEntityDao datumDao;
	private final TaskScheduler scheduler;
	private final AsyncTaskExecutor executor;
	private final @Nullable TransactionTemplate transactionTemplate;
	private final TextEncryptor textEncryptor;

	private final List<DatumExportOutputFormatService> outputFormatServices;
	private final List<DatumExportDestinationService> destinationServices;
	private final Map<String, Set<String>> serviceSecureKeys;

	private @Nullable AppEventPublisher eventPublisher;
	private long completedTaskMinimumCacheTime = TimeUnit.HOURS.toMillis(4);

	private volatile boolean shutdown;
	private @Nullable ScheduledFuture<?> taskPurgerTask;
	private @Nullable QueryAuditor queryAuditor;

	/**
	 * Constructor.
	 *
	 * @param clock
	 *        the clock to use
	 * @param userEventAppenderBiz
	 *        the event appender
	 * @param taskDao
	 *        the task DAO
	 * @param datumDao
	 *        the datum DAO
	 * @param scheduler
	 *        the scheduler
	 * @param executor
	 *        the executor
	 * @param textEncryptor
	 *        the encryptor to handle sensitive properties with
	 * @param outputFormatServices
	 *        the output format services
	 * @param destinationServices
	 *        the destination services
	 * @param transactionTemplate
	 *        an optional transaction template
	 * @throws IllegalArgumentException
	 *         if any argument other than {@code transactionTemplate} is
	 *         {@code null}
	 */
	public DaoDatumExportBiz(InstantSource clock, UserEventAppenderBiz userEventAppenderBiz,
			DatumExportTaskInfoDao taskDao, DatumEntityDao datumDao, TaskScheduler scheduler,
			AsyncTaskExecutor executor, TextEncryptor textEncryptor,
			List<DatumExportOutputFormatService> outputFormatServices,
			List<DatumExportDestinationService> destinationServices,
			@Nullable TransactionTemplate transactionTemplate) {
		super();
		this.clock = requireNonNullArgument(clock, "clock");
		this.userEventAppenderBiz = requireNonNullArgument(userEventAppenderBiz, "userEventAppenderBiz");
		this.taskDao = requireNonNullArgument(taskDao, "taskDao");
		this.datumDao = requireNonNullArgument(datumDao, "datumDao");
		this.scheduler = requireNonNullArgument(scheduler, "scheduler");
		this.executor = requireNonNullArgument(executor, "executor");
		this.textEncryptor = requireNonNullArgument(textEncryptor, "textEncryptor");
		this.outputFormatServices = requireNonNullArgument(outputFormatServices, "outputFormatServices");
		this.destinationServices = requireNonNullArgument(destinationServices, "destinationServices");

		this.transactionTemplate = transactionTemplate;

		// create a map of all services to their corresponding secure keys
		// we assume here that all integration and datum stream identifiers are globally unique
		this.serviceSecureKeys = Stream.of(outputFormatServices, destinationServices)
				.flatMap(Collection::stream).map(SettingSpecifierProvider.class::cast)
				.collect(toUnmodifiableMap(SettingSpecifierProvider::getSettingUid,
						s -> SettingUtils.secureKeys(s.getSettingSpecifiers())));
	}

	/**
	 * Initialize after properties configured.
	 *
	 * <p>
	 * Call this method once all properties have been configured on the
	 * instance.
	 * </p>
	 *
	 * @since 2.0
	 */
	@Override
	public void serviceDidStartup() {
		if ( taskPurgerTask != null ) {
			return;
		}
		if ( scheduler != null ) {
			// purge completed tasks every hour
			this.taskPurgerTask = scheduler.scheduleWithFixedDelay(new TaskPurger(),
					clock.instant().plus(1, ChronoUnit.HOURS), Duration.ofHours(1));
		}
	}

	/**
	 * Shutdown after the service is no longer needed.
	 *
	 * <p>
	 * Exports that have not started yet are put back in the queue, so that they
	 * can be claimed again. No more exports are accepted.
	 * </p>
	 *
	 * @since 1.1
	 */
	@Override
	public void serviceDidShutdown() {
		shutdown = true;
		if ( taskPurgerTask != null ) {
			taskPurgerTask.cancel(true);
		}
		int count = 0;
		for ( DatumExportTask task : taskMap.values() ) {
			try {
				if ( task.returnToQueue() ) {
					count++;
				}
			} catch ( RuntimeException e ) {
				log.warn("Error returning datum export task {} to queue: {}", task.getJobId(),
						e.toString());
			}
		}
		if ( count > 0 ) {
			log.info("Returned {} datum export tasks to queue", count);
		}
	}

	private final class TaskPurger implements Runnable {

		@Override
		public void run() {
			for ( Iterator<DatumExportTask> itr = taskMap.values().iterator(); itr.hasNext(); ) {
				DatumExportTask status = itr.next();
				long completeDate = status.getCompletionDate();
				if ( status.isDone()
						&& completeDate + completedTaskMinimumCacheTime < System.currentTimeMillis() ) {
					log.info("Purging status for completed export task {}: {}", status.getJobId(),
							status.getJobState());
					itr.remove();
				}
			}
		}

	}

	public <T extends BasicIdentifiableConfiguration> T unmaskSensitiveInformation(T config) {
		Set<String> secureKeys = serviceSecureKeys.get(config.getServiceIdentifier());
		if ( secureKeys != null && !secureKeys.isEmpty() ) {
			config.setServiceProps(
					SecurityUtils.decryptedMap(config.getServiceProps(), secureKeys, textEncryptor));
		}
		return config;
	}

	private final class DatumExportTask implements Callable<DatumExportResult>, DatumExportStatus,
			ProgressListener<DatumExportService> {

		private static final int COUNT_UNKNOWN = -1;

		private final DatumExportTaskInfo info;
		private final LogEventInfo startEvent;
		private final Configuration config;

		/** Set by whichever is first: starting, or returning to the queue. */
		private final AtomicBoolean handled = new AtomicBoolean();

		private final CountTracker countTracker;
		private DatumExportState jobState;
		private double percentComplete;
		private long datumCount;
		private @Nullable Future<DatumExportResult> delegate;
		private int lastPercentCompleteEvent;
		private boolean resourcesGenerated;

		/**
		 * Construct from a task info.
		 *
		 * <p>
		 * Once this task has been submitted to an executor, call
		 * {@link #setDelegate(Future)} with the resulting {@code Future}.
		 * </p>
		 *
		 * @param info
		 *        the info
		 * @param startEvent
		 *        the user event to add when the export starts
		 */
		private DatumExportTask(DatumExportTaskInfo info, LogEventInfo startEvent) {
			super();
			this.info = info;
			this.startEvent = startEvent;
			this.jobState = DatumExportState.Claimed;
			this.config = requireNonNullArgument(info.getConfiguration(), "info.configuration");
			this.countTracker = new StringLongMapping();
		}

		/**
		 * Set the delegate {@code Future}.
		 *
		 * @param delegate
		 *        the delegate
		 */
		private void setDelegate(@Nullable Future<DatumExportResult> delegate) {
			this.delegate = delegate;
		}

		/**
		 * Return this task to the queue, if it has not started yet.
		 *
		 * @return {@code true} if the task was returned to the queue
		 */
		private boolean returnToQueue() {
			if ( !handled.compareAndSet(false, true) ) {
				return false;
			}
			cancel(false);
			updateTaskStatus(DatumExportState.Queued);
			return true;
		}

		@Override
		public DatumExportResult call() throws Exception {
			if ( !handled.compareAndSet(false, true) ) {
				// back in the queue already
				return new BasicDatumExportResult(info);
			}

			percentComplete = 0;

			userEventAppenderBiz.addEvent(info.userId(), startEvent);

			// update status to indicate we've started
			updateTaskStatus(DatumExportState.Executing);

			try {
				// first step: export to resources
				Iterable<DatumExportResource> resources = exportToResources();

				// second step: upload the resources to the destination
				if ( resources != null ) {
					uploadToDestination(resources);
				}

				updateTaskStatus(DatumExportState.Completed, Boolean.TRUE, null, clock.instant());
				userEventAppenderBiz.addEvent(info.userId(),
						eventForUserRelatedKey(new UserUuidPK(info.userId(), info.id()),
								DATUM_EXPORT_TAGS, "Export datum end",
								Map.of(DATUM_COUNT_DATA_KEY, datumCount, DATUM_COUNT_BY_SOURCE_DATA_KEY,
										countTracker.toMap())));
			} catch ( Exception e ) {
				log.warn("Error exporting datum for task {}: {}", this, e.getMessage());
				Throwable root = e;
				while ( root.getCause() != null ) {
					root = root.getCause();
				}
				final String msg;
				if ( root.getMessage() == null ) {
					msg = root.getClass().getSimpleName();
				} else if ( root instanceof DatumExportException ) {
					msg = root.getMessage();
				} else {
					msg = root.getClass().getSimpleName() + ": " + root.getMessage();
				}
				if ( !(root instanceof DatumExportException) ) {
					log.warn("Task {} root cause", this, root);
				}
				updateTaskStatus(DatumExportState.Completed, Boolean.FALSE, msg, clock.instant());
				// do not show the details of a database error to the user
				addFailedUserEvent(info, isDatabaseError(e) ? INTERNAL_ERROR_MESSAGE : msg);
			} finally {
				if ( info.getStatus() != DatumExportState.Completed ) {
					updateTaskStatus(DatumExportState.Completed);
				}
			}
			return new BasicDatumExportResult(info);
		}

		private void updateTaskStatus(DatumExportState state) {
			updateTaskStatus(state, null, null, null);
		}

		private void updateTaskStatus(DatumExportState state, @Nullable Boolean success,
				@Nullable String message, @Nullable Instant completionDate) {
			log.info("Datum export job {} transitioned to state {} with success {}", info.getId(), state,
					success);
			this.jobState = state;
			doWithinOptionalTransaction(() -> {
				info.setStatus(state);
				if ( success != null ) {
					info.setTaskSuccess(success);
				}
				if ( message != null ) {
					info.setMessage(message);
				}
				if ( completionDate != null ) {
					info.setCompleted(completionDate);
				}
				taskDao.save(info);
				return null;
			});
			postJobStatusChangedEvent(this);
		}

		private Iterable<DatumExportResource> exportToResources() {
			AggregateGeneralNodeDatumFilter datumFilter = (config.getDataConfiguration() != null
					? config.getDataConfiguration().getDatumFilter()
					: null);
			if ( datumFilter == null ) {
				throw new DatumExportException(info.id(), "No datum filter available", null);
			}
			ScheduleType schedule = config.getSchedule();
			if ( schedule == null ) {
				schedule = ScheduleType.Daily;
			}
			if ( info.getExportDate() == null ) {
				throw new DatumExportException(info.id(), "No export date available", null);
			}

			final DatumExportOutputFormatService outputService = optionalService(outputFormatServices,
					config.getOutputConfiguration());
			if ( outputService == null ) {
				String serviceId = (config.getOutputConfiguration() != null
						? config.getOutputConfiguration().getServiceIdentifier()
						: null);
				throw new DatumExportException(info.id(),
						"No output service available for identifier [" + serviceId + "]", null);
			}

			final ZoneId zone = (config.getTimeZoneId() != null ? ZoneId.of(config.getTimeZoneId())
					: ZoneOffset.UTC);

			// validate export criteria
			final BasicDatumCriteria filter = nonnull(criteriaFromFilter(datumFilter), "Datum filter");
			filter.setTokenId(info.getTokenId()); // restrict to token if available
			filter.setUserId(info.getUserId()); // restrict to user if available
			if ( !filter.hasStreamAliasCriteria() ) {
				// default to supporting stream aliases
				filter.setIncludeStreamAliases(true);
			}
			if ( schedule == ScheduleType.Adhoc ) {
				if ( !(filter.hasLocalDateRange() || filter.hasDateRange()) ) {
					throw new DatumExportException(info.id(),
							"Adhoc export missing start or end date in data configuration", null);
				}
			} else {
				final Instant exportDate = nonnull(info.getExportDate(), "Export date");
				filter.setStartDate(exportDate);
				filter.setEndDate(
						schedule.nextExportDate(exportDate.atZone(ZoneId.of(zone.getId()))).toInstant());
			}

			final OutputConfiguration outputConfig = nonnull(config.getOutputConfiguration(),
					"Output configuration");

			return doWithinOptionalTransaction(() -> {
				try (DatumExportOutputFormatService.ExportContext exportContext = outputService
						.createExportContext(outputConfig)) {

					BasicBulkExportOptions options = new BasicBulkExportOptions(DATUM_EXPORT_NAME,
							singletonMap(DatumEntityDao.EXPORT_PARAMETER_DATUM_CRITERIA, filter));

					final QueryAuditor auditor = queryAuditor;
					if ( auditor != null ) {
						auditor.resetCurrentAuditResults();
					}

					// all exported data will be audited on the hour we start the export at
					final Instant auditDate = clock.instant().truncatedTo(ChronoUnit.HOURS);

					datumDao.bulkExport(new ExportCallback<>() {

						@Override
						public void didBegin(@Nullable Long totalResultCountEstimate) {
							try {
								exportContext.start(
										totalResultCountEstimate != null ? totalResultCountEstimate
												: COUNT_UNKNOWN);
							} catch ( IOException e ) {
								throw new DatumExportException(info.id(), e.getMessage(), e);
							}
						}

						@Override
						public ExportCallbackAction handle(GeneralNodeDatumFilterMatch d) {
							if ( d != null && d.getId() != null && auditor != null ) {
								final var pk = new GeneralNodeDatumPK(d.getId().getNodeId(), auditDate,
										d.getId().getSourceId());
								auditor.addNodeDatumAuditResults(singletonMap(pk, 1));
							}
							datumCount++;
							if ( d != null && d.getId() != null ) {
								countTracker.incrementCount(d.getId().getSourceId());
							}
							try {
								exportContext.appendDatumMatch(singleton(d), DatumExportTask.this);
							} catch ( IOException e ) {
								throw new DatumExportException(info.id(), e.getMessage(), e);
							}
							return ExportCallbackAction.CONTINUE;
						}
					}, options);

					return exportContext.finish();
				} catch ( IOException e ) {
					throw new DatumExportException(info.id(), e.getMessage(), e);
				}
			});
		}

		private void uploadToDestination(Iterable<DatumExportResource> resources) throws IOException {
			DatumExportDestinationService destService = optionalService(destinationServices,
					config.getDestinationConfiguration());
			if ( destService == null ) {
				String serviceId = (config.getDestinationConfiguration() != null
						? config.getDestinationConfiguration().getServiceIdentifier()
						: null);
				throw new DatumExportException(info.id(),
						"No destination service available for identifier [" + serviceId + "]", null);
			}
			DatumExportOutputFormatService outputService = optionalService(outputFormatServices,
					config.getOutputConfiguration());
			DateTimeFormatter dateFormatter = config.createDateTimeFormatterForSchedule();
			Map<String, Object> runtimeProps = config.createRuntimeProperties(info, dateFormatter,
					outputService);
			log.info("Uploading datum export job {} resources to {}: {}", info.getId(),
					config.getOutputConfiguration(), resources);
			resourcesGenerated = true;
			destService.export(config, resources, runtimeProps, this);
		}

		@Override
		public void progressChanged(@Nullable DatumExportService context, double amountComplete) {
			// each progress here counts for 50% of overall progress, split between
			// resource generation and then upload to destination
			this.percentComplete = (amountComplete / 2.0) + (resourcesGenerated ? 0.5 : 0.0);
			final int eventBucket = nonnull(down((int) (this.percentComplete * 100), 10),
					"Amount complete").intValue();
			if ( eventBucket > lastPercentCompleteEvent ) {
				lastPercentCompleteEvent = eventBucket;
				userEventAppenderBiz.addEvent(info.userId(),
						eventForUserRelatedKey(new UserUuidPK(info.userId(), info.id()),
								DATUM_EXPORT_PROGRESS_TAGS, null, Map.of(PERCENT_COMPLETE_DATA_KEY,
										amountComplete, DATUM_COUNT_DATA_KEY, datumCount)));
			}
			postJobStatusChangedEvent(this);
		}

		@Override
		public String getJobId() {
			return info.id().toString();
		}

		@Override
		public DatumExportState getJobState() {
			return jobState;
		}

		@Override
		public double getPercentComplete() {
			return percentComplete;
		}

		@Override
		public long getCompletionDate() {
			Instant ts = (info != null ? info.getCompletionDate() : null);
			return (ts != null ? ts.toEpochMilli() : 0L);
		}

		@Override
		public boolean cancel(boolean mayInterruptIfRunning) {
			final var delegate = this.delegate;
			return (delegate != null ? delegate.cancel(mayInterruptIfRunning) : false);
		}

		@Override
		public boolean isCancelled() {
			final var delegate = this.delegate;
			return (delegate != null ? delegate.isCancelled() : false);
		}

		@Override
		public boolean isDone() {
			final var delegate = this.delegate;
			return (delegate != null ? delegate.isDone() : false);
		}

		@Override
		public DatumExportResult get() throws InterruptedException, ExecutionException {
			final var delegate = nonnull(this.delegate, "Task future");
			return delegate.get();
		}

		@Override
		public DatumExportResult get(long timeout, TimeUnit unit)
				throws InterruptedException, ExecutionException, TimeoutException {
			final var delegate = nonnull(this.delegate, "Task future");
			return delegate.get(timeout, unit);
		}

		@Override
		public String toString() {
			return "DatumExportTask{jobId=" + getJobId() + ",config="
					+ (info != null ? info.getConfig() : null) + ",jobState=" + jobState
					+ ",percentComplete=" + percentComplete + ",completionDate="
					+ (info != null ? info.getCompletionDate() : null) + "}";
		}

	}

	@Override
	public DatumExportStatus performExport(DatumExportRequest info) {
		if ( info == null ) {
			throw new IllegalArgumentException("The task info argument is required.");
		}
		if ( !info.hasId() ) {
			throw new IllegalArgumentException("The task info must have an ID.");
		}
		if ( info.getConfiguration() == null ) {
			throw new IllegalArgumentException("The configuration argument is required.");
		}

		if ( shutdown ) {
			throw new TaskRejectedException("The datum export service is shutting down.");
		}

		try {
			return submitExport(info, info.getConfiguration());
		} catch ( RejectedExecutionException e ) {
			// not failed, as the caller can try again
			throw e;
		} catch ( RuntimeException e ) {
			addFailedUserEvent(info, INTERNAL_ERROR_MESSAGE);
			throw e;
		}
	}

	private DatumExportStatus submitExport(DatumExportRequest info, Configuration configuration) {
		// create this before decrypting any settings
		final LogEventInfo startEvent = eventForUserRelatedKey(new UserUuidPK(info.userId(), info.id()),
				DATUM_EXPORT_TAGS, "Export datum", exportDatumUserEventData(info));

		// copy configs and decrypt
		var config = new BasicConfiguration(configuration);
		if ( config.getOutputConfiguration() != null ) {
			config.setOutputConfiguration(unmaskSensitiveInformation(
					new BasicOutputConfiguration(config.getOutputConfiguration())));
		}
		if ( config.getDestinationConfiguration() != null ) {
			config.setDestinationConfiguration(unmaskSensitiveInformation(
					new BasicDestinationConfiguration(config.getDestinationConfiguration())));
		}

		DatumExportTaskInfo taskInfo = new DatumExportTaskInfo(info.id());
		taskInfo.setConfig(config);
		taskInfo.setExportDate(info.getExportDate());
		taskInfo.setCreated(clock.instant());
		taskInfo.setStatus(DatumExportState.Claimed);
		taskInfo.setTokenId(info.getTokenId());
		taskInfo.setUserId(info.getUserId());
		DatumExportTask task = new DatumExportTask(taskInfo, startEvent);
		taskMap.put(task.getJobId(), task);
		try {
			task.setDelegate(executor.submit(task));
		} catch ( RuntimeException e ) {
			taskMap.remove(task.getJobId(), task);
			throw e;
		}
		if ( shutdown ) {
			// shut down since checking above, which might have missed this task
			task.returnToQueue();
		}
		return task;
	}

	private void addFailedUserEvent(DatumExportRequest info, String message) {
		final Map<String, Object> data = new LinkedHashMap<>(4);
		if ( info.getTokenId() != null ) {
			data.put(TOKEN_ID_DATA_KEY, info.getTokenId());
		}
		data.put(MESSAGE_DATA_KEY, message);
		userEventAppenderBiz.addEvent(info.userId(),
				eventForUserRelatedKey(new UserUuidPK(info.userId(), info.id()), DATUM_EXPORT_ERROR_TAGS,
						"Export datum failed", data));
	}

	private static boolean isDatabaseError(Throwable e) {
		for ( Throwable t = e; t != null; t = t.getCause() ) {
			if ( t instanceof DataAccessException || t instanceof TransactionException
					|| t instanceof SQLException ) {
				return true;
			}
		}
		return false;
	}

	private Map<String, Object> exportDatumUserEventData(DatumExportRequest info) {
		Map<String, Object> data = new LinkedHashMap<>(4);
		data.put(CONFIGURATION_DATA_KEY, JsonUtils.getStringMapFromObject(info.getConfiguration()));
		if ( info.getTokenId() != null ) {
			data.put(TOKEN_ID_DATA_KEY, info.getTokenId());
		}
		return data;
	}

	@Override
	public @Nullable DatumExportStatus statusForJob(String jobId) {
		return taskMap.get(jobId);
	}

	private void postJobStatusChangedEvent(DatumExportTask task) {
		if ( task == null ) {
			return;
		}
		final AppEventPublisher ea = this.eventPublisher;
		if ( ea == null ) {
			return;
		}
		ea.postEvent(task.asJobStatusChangedEvent(task.info));
	}

	private <T> T doWithinOptionalTransaction(Supplier<T> supplier) {
		if ( transactionTemplate != null ) {
			return transactionTemplate.execute(_ -> supplier.get());
		} else {
			return supplier.get();
		}
	}

	private <T extends Identity<String>> @Nullable T optionalService(@Nullable List<T> collection,
			@Nullable IdentifiableConfiguration config) {
		if ( collection == null || config == null ) {
			return null;
		}
		String id = config.getServiceIdentifier();
		if ( id == null ) {
			return null;
		}
		for ( T service : collection ) {
			if ( id.equals(service.getId()) ) {
				return service;
			}
		}
		return null;
	}

	/**
	 * The minimum amount of time to maintain completed export tasks for the
	 * purposes of returning their status in {@link #statusForJob(String)}.
	 *
	 * @param completedTaskMinimumCacheTime
	 *        the cache time, in milliseconds; defaults to 4 hours
	 */
	public final void setCompletedTaskMinimumCacheTime(long completedTaskMinimumCacheTime) {
		this.completedTaskMinimumCacheTime = completedTaskMinimumCacheTime;
	}

	/**
	 * Configure a service for posting status events.
	 *
	 * @param eventPublisher
	 *        the optional event admin service
	 */
	public final void setEventPublisher(@Nullable AppEventPublisher eventPublisher) {
		this.eventPublisher = eventPublisher;
	}

	/**
	 * Configure an auditor for export results.
	 *
	 * @param queryAuditor
	 *        the auditor
	 * @since 1.2
	 */
	public final void setQueryAuditor(@Nullable QueryAuditor queryAuditor) {
		this.queryAuditor = queryAuditor;
	}

}
