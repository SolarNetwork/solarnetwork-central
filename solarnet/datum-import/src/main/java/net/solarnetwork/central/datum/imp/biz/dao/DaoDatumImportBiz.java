/* ==================================================================
 * DaoDatumImportBiz.java - 11/11/2018 7:13:56 AM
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

package net.solarnetwork.central.datum.imp.biz.dao;

import static java.util.stream.Collectors.joining;
import static java.util.stream.Collectors.toCollection;
import static java.util.stream.Collectors.toList;
import static net.solarnetwork.central.datum.imp.domain.DatumImportState.Claimed;
import static net.solarnetwork.central.datum.imp.domain.DatumImportState.Executing;
import static net.solarnetwork.central.domain.CommonUserEvents.eventForUserRelatedKey;
import static net.solarnetwork.util.NumberUtils.down;
import static net.solarnetwork.util.ObjectUtils.nonnull;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.FileCopyUtils;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.dao.SecurityTokenDao;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.domain.GeneralNodeDatum;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumComponents;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumPK;
import net.solarnetwork.central.datum.domain.ReportingGeneralNodeDatumComponents;
import net.solarnetwork.central.datum.imp.biz.DatumImportBiz;
import net.solarnetwork.central.datum.imp.biz.DatumImportException;
import net.solarnetwork.central.datum.imp.biz.DatumImportInputFormatService;
import net.solarnetwork.central.datum.imp.biz.DatumImportInputFormatService.ImportContext;
import net.solarnetwork.central.datum.imp.biz.DatumImportJobBiz;
import net.solarnetwork.central.datum.imp.biz.DatumImportService;
import net.solarnetwork.central.datum.imp.biz.DatumImportValidationException;
import net.solarnetwork.central.datum.imp.dao.DatumImportJobInfoDao;
import net.solarnetwork.central.datum.imp.domain.BasicConfiguration;
import net.solarnetwork.central.datum.imp.domain.BasicDatumImportReceipt;
import net.solarnetwork.central.datum.imp.domain.BasicInputConfiguration;
import net.solarnetwork.central.datum.imp.domain.Configuration;
import net.solarnetwork.central.datum.imp.domain.DatumImportJobInfo;
import net.solarnetwork.central.datum.imp.domain.DatumImportPreviewRequest;
import net.solarnetwork.central.datum.imp.domain.DatumImportReceipt;
import net.solarnetwork.central.datum.imp.domain.DatumImportRequest;
import net.solarnetwork.central.datum.imp.domain.DatumImportResource;
import net.solarnetwork.central.datum.imp.domain.DatumImportResult;
import net.solarnetwork.central.datum.imp.domain.DatumImportState;
import net.solarnetwork.central.datum.imp.domain.DatumImportStatus;
import net.solarnetwork.central.datum.imp.domain.DatumImportUserEvents;
import net.solarnetwork.central.datum.imp.domain.InputConfiguration;
import net.solarnetwork.central.datum.imp.support.BaseDatumImportBiz;
import net.solarnetwork.central.datum.imp.support.BasicDatumImportResource;
import net.solarnetwork.central.datum.imp.support.BasicDatumImportResult;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.domain.SolarNodeOwnership;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.security.SecurityPolicyEnforcer;
import net.solarnetwork.central.security.SecurityToken;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.codec.jackson.JsonUtils;
import net.solarnetwork.dao.BasicBulkLoadingOptions;
import net.solarnetwork.dao.BasicFilterResults;
import net.solarnetwork.dao.BulkLoadingDao.LoadingContext;
import net.solarnetwork.dao.BulkLoadingDao.LoadingExceptionHandler;
import net.solarnetwork.dao.BulkLoadingDao.LoadingTransactionMode;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.service.ProgressListener;
import net.solarnetwork.service.RemoteServiceException;
import net.solarnetwork.service.ResourceStorageService;
import net.solarnetwork.service.ServiceLifecycleObserver;
import net.solarnetwork.util.ObjectUtils;
import net.solarnetwork.util.StringUtils;

/**
 * DAO based {@link DatumImportBiz}.
 *
 * @author matt
 * @version 2.10
 */
public class DaoDatumImportBiz extends BaseDatumImportBiz
		implements DatumImportJobBiz, ServiceLifecycleObserver, DatumImportUserEvents {

	/** The default value for the {@code maxPreviewCount} property. */
	public static final int DEFAULT_MAX_PREVIEW_COUNT = 200;

	/** The default value for the {@code progressLogCount} property. */
	public static final int DEFAULT_PROGRESS_LOG_COUNT = 25000;

	/** The default value for the {@code resourceStorageWaitMs} property. */
	public static final long DEFAULT_RESOURCE_STORAGE_WAIT_MS = TimeUnit.MINUTES.toMillis(1);

	/** The {@code completedTaskMinimumCacheTime} default value. */
	public static final long DEFAULT_COMPLETED_TASK_MINIMUM_CACHE_TIME = TimeUnit.HOURS.toMillis(4);

	/**
	 * A job metadata key to signal that the job input data resource is empty.
	 *
	 * @since 2.5
	 */
	public static final String EMPTY_INPUT_RESOURCE_META = "emptyInput";

	private final TaskScheduler scheduler;
	private final AsyncTaskExecutor executor;
	private final SolarNodeOwnershipDao nodeOwnershipDao;
	private final DatumImportJobInfoDao jobInfoDao;
	private final DatumEntityDao datumDao;
	private final SecurityTokenDao securityTokenDao;
	private long completedTaskMinimumCacheTime = DEFAULT_COMPLETED_TASK_MINIMUM_CACHE_TIME;
	private @Nullable AsyncTaskExecutor previewExecutor;
	private @Nullable ResourceStorageService resourceStorageService;
	private long resourceStorageWaitMs = DEFAULT_RESOURCE_STORAGE_WAIT_MS;
	private int maxPreviewCount = DEFAULT_MAX_PREVIEW_COUNT;
	private int progressLogCount = DEFAULT_PROGRESS_LOG_COUNT;

	private @Nullable ScheduledFuture<?> taskPurgerTask = null;

	/** The jobs performed by this service; other jobs are not kept here. */
	private final ConcurrentMap<UserUuidPK, DatumImportTask> taskMap = new ConcurrentHashMap<>(16, 0.9f,
			1);

	/**
	 * Constructor.
	 *
	 * @param clock
	 *        the clock to use
	 * @param userEventAppenderBiz
	 *        the event appender
	 * @param scheduler
	 *        the scheduler, to perform periodic cleanup tasks with
	 * @param executor
	 *        the executor, to perform import operations with
	 * @param nodeOwnershipDao
	 *        the user node DAO
	 * @param securityTokenDao
	 *        the security token DAO
	 * @param jobInfoDao
	 *        the job info DAO
	 * @param datumDao
	 *        the datum DAO
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public DaoDatumImportBiz(InstantSource clock, UserEventAppenderBiz userEventAppenderBiz,
			TaskScheduler scheduler, AsyncTaskExecutor executor, SolarNodeOwnershipDao nodeOwnershipDao,
			SecurityTokenDao securityTokenDao, DatumImportJobInfoDao jobInfoDao,
			DatumEntityDao datumDao) {
		super(clock, userEventAppenderBiz);
		this.scheduler = requireNonNullArgument(scheduler, "scheduler");
		this.executor = requireNonNullArgument(executor, "executor");
		this.nodeOwnershipDao = requireNonNullArgument(nodeOwnershipDao, "nodeOwnershipDao");
		this.securityTokenDao = requireNonNullArgument(securityTokenDao, "securityTokenDao");
		this.jobInfoDao = requireNonNullArgument(jobInfoDao, "jobInfoDao");
		this.datumDao = requireNonNullArgument(datumDao, "datumDao");

	}

	/**
	 * Initialize after properties configured.
	 *
	 * <p>
	 * Call this method once all properties have been configured on the
	 * instance.
	 * </p>
	 */
	@Override
	public synchronized void serviceDidStartup() {
		if ( taskPurgerTask != null ) {
			return;
		}
		// purge completed tasks every hour
		if ( scheduler != null ) {
			@SuppressWarnings({ "unchecked", "rawtypes" })
			ConcurrentMap<UserUuidPK, DatumImportStatus> map = (ConcurrentMap) taskMap;
			taskPurgerTask = scheduler.scheduleWithFixedDelay(
					new DatumImportTaskPurger(completedTaskMinimumCacheTime, map), clock.instant(),
					Duration.ofHours(1));
		}
	}

	/**
	 * Shutdown after the service is no longer needed.
	 */
	@Override
	public synchronized void serviceDidShutdown() {
		if ( taskPurgerTask != null ) {
			taskPurgerTask.cancel(true);
		}
	}

	/**
	 * Generate a job group key based on the request user and given group key.
	 *
	 * <p>
	 * If the request does not provide a group key, then a random UUID will be
	 * generated so the group is effectively unique for the request.
	 * </p>
	 *
	 * @param request
	 *        the request to get a derived group key for
	 * @return the group key to use
	 */
	private String groupKeyForRequest(DatumImportRequest request) {
		if ( request.getConfiguration() != null && request.getConfiguration().getGroupKey() != null ) {
			return request.getConfiguration().getGroupKey();
		} else {
			return UUID.randomUUID().toString();
		}
	}

	/**
	 * Verify that an import can work with its input configuration.
	 *
	 * @param userId
	 *        the ID of the user that owns the import job
	 * @param config
	 *        the input configuration
	 * @return the service to import with
	 * @throws ValidationException
	 *         if {@code config} is {@code null}, or does not have a supported
	 *         service, or has settings the service does not support
	 */
	private DatumImportInputFormatService requireSupportedInput(Long userId,
			@Nullable InputConfiguration config) {
		final Errors errors = new BeanPropertyBindingResult(config, "import");
		DatumImportInputFormatService service = null;
		if ( config == null ) {
			errors.reject("error.import.configuration.required", null, "The Input Format is required.");
		} else {
			final String serviceId = config.getServiceIdentifier();
			service = optionalService(getInputServices(), config);
			if ( service != null ) {
				service.validate(new BasicInputConfiguration(userId, config), errors);
			} else if ( serviceId == null || serviceId.isBlank() ) {
				errors.reject("error.import.serviceIdentifier.required", null,
						"The Input Format service ID is required.");
			} else {
				errors.reject("error.import.serviceIdentifier.unsupported", null,
						"The Input Format service ID [%s] is not supported.".formatted(serviceId));
			}
		}
		if ( service == null || errors.hasErrors() ) {
			final String message = errors.getAllErrors().stream()
					.map(DefaultMessageSourceResolvable::getDefaultMessage).collect(joining(" "));
			throw new ValidationException(message, errors, null);
		}
		return service;
	}

	@Override
	public DatumImportReceipt submitDatumImportRequest(DatumImportRequest request,
			DatumImportResource resource) throws IOException {
		requireSupportedInput(request.getUserId(), request.getConfiguration().getInputConfiguration());

		UUID jobId = UUID.randomUUID();
		UserUuidPK id = new UserUuidPK(request.getUserId(), jobId);
		DatumImportJobInfo info = new DatumImportJobInfo(id, request.getImportDate());
		BasicConfiguration config = new BasicConfiguration(request.getConfiguration());
		info.setConfig(config);
		info.setImportState(config.isStage() ? DatumImportState.Staged : DatumImportState.Queued);
		info.setGroupKey(groupKeyForRequest(request));
		info.setTokenId(SecurityUtils.currentTokenId());

		Map<String, Object> meta = new LinkedHashMap<>(2);
		if ( resource.contentLength() < 1 ) {
			meta.put(EMPTY_INPUT_RESOURCE_META, true);
		} else {
			File f = saveToWorkDirectory(resource, id);
			final ResourceStorageService rss = this.resourceStorageService;
			if ( rss != null && rss.isConfigured() ) {
				CompletableFuture<Boolean> saveFuture = saveToResourceStorage(f, id, rss)
						.whenComplete((saved, e) -> {
							if ( e == null && !Boolean.FALSE.equals(saved) ) {
								// a preview or import gets the data from the storage now
								var _ = f.delete();
							}
						});
				if ( this.resourceStorageWaitMs > 0 ) {
					try {
						Boolean result = saveFuture.get(this.resourceStorageWaitMs,
								TimeUnit.MILLISECONDS);
						if ( result != null && !result ) {
							throw new RuntimeException("Failed to save resource.");
						}
					} catch ( TimeoutException e ) {
						log.warn(
								"Timeout waiting {}ms for data import file [{}] to save to resource storage [{}], moving on",
								this.resourceStorageWaitMs, f.getName(), rss.getUid());
					} catch ( InterruptedException e ) {
						log.warn(
								"Interrupted waiting {}ms for data import file [{}] to save to resource storage [{}], moving on",
								this.resourceStorageWaitMs, f.getName(), rss.getUid());
					} catch ( ExecutionException | RuntimeException e ) {
						log.error("Error saving data import file [{}] to resource storage [{}]: {}",
								f.getName(), rss.getUid(), e.getCause(), e);
						Throwable t = e;
						while ( t.getCause() != null ) {
							t = t.getCause();
						}
						// there will be no job for this data
						var _ = f.delete();
						throw new RuntimeException(
								"Failed to save import data to resource storage: " + t.getMessage());
					}
				}
			}
		}

		if ( !meta.isEmpty() ) {
			info.setMetadata(meta);
		}

		jobInfoDao.save(info);

		return new BasicDatumImportReceipt(jobId.toString(),
				info.getImportState() != null ? info.getImportState() : DatumImportState.Unknown,
				info.getGroupKey());
	}

	private CompletableFuture<Boolean> saveToResourceStorage(File f, UserUuidPK id,
			ResourceStorageService rss) {
		final AtomicInteger logCount = new AtomicInteger(0);
		return rss.saveResource(f.getName(), new FileSystemResource(f), true, (_, amount) -> {
			final double percent = amount * 100.0;
			final int now = (int) percent;
			final int prev = logCount.get();
			final int diff = now - prev;
			if ( diff > 10 || now >= 100 ) {
				String msg = String.format(
						"Saved %.1f%% of user %d datum import %s [%s] to resource storage [%s]", percent,
						id.getUserId(), id.getId(), f.getName(), rss.getUid());
				log.info(msg);
				logCount.set(now);
			}
		});
	}

	@Override
	public Future<FilterResults<GeneralNodeDatumComponents, GeneralNodeDatumPK>> previewStagedImportRequest(
			DatumImportPreviewRequest request) {
		UserUuidPK id = new UserUuidPK(request.getUserId(), UUID.fromString(request.getJobId()));
		DatumImportTask task = taskForId(id);

		if ( task.getJobState() != DatumImportState.Staged ) {
			throw new DatumImportValidationException(
					"Cannot preview import request that is not currently staged; current state is "
							+ task.getJobState());
		}

		DatumImportPreview preview = new DatumImportPreview(task.info,
				Math.min(maxPreviewCount, request.getPreviewCount()));
		if ( previewExecutor != null ) {
			return previewExecutor.submit(preview);
		}

		CompletableFuture<FilterResults<GeneralNodeDatumComponents, GeneralNodeDatumPK>> result = new CompletableFuture<>();
		try {
			result.complete(preview.call());
		} catch ( Exception e ) {
			result.completeExceptionally(e);
		}
		return result;
	}

	@Override
	public DatumImportStatus performImport(UserUuidPK id) {
		DatumImportTask task = taskForId(id);

		Future<DatumImportResult> future = executor.submit(task);
		task.setDelegate(future);
		taskMap.put(id, task);

		return task;
	}

	@Override
	public long purgeOldJobs(Instant olderThanDate) {
		return jobInfoDao.purgeOldJobs(olderThanDate);
	}

	@Override
	public @Nullable DatumImportJobInfo claimQueuedJob() {
		return jobInfoDao.claimQueuedJob();
	}

	@Override
	public UserUuidPK saveJobInfo(DatumImportJobInfo jobInfo) {
		return jobInfoDao.save(jobInfo);
	}

	@Override
	public DatumImportStatus datumImportJobStatusForUser(Long userId, String jobId) {
		UserUuidPK id = new UserUuidPK(userId, UUID.fromString(jobId));
		return taskForId(id);
	}

	private DatumImportTask taskForId(UserUuidPK id) {
		DatumImportTask task = taskMap.get(id);
		if ( task != null && task.isExecuting() ) {
			// don't get state from database if we are the one executing the task
			return task;
		}
		DatumImportJobInfo info = jobInfoDao.get(id);
		if ( info == null ) {
			throw new AuthorizationException(Reason.UNKNOWN_OBJECT, id);
		}
		return taskForJobInfo(info);
	}

	private DatumImportTask taskForJobInfo(DatumImportJobInfo info) {
		DatumImportTask task = taskMap.get(info.getId());
		return (task != null && task.isExecuting() ? task : new DatumImportTask(info));
	}

	/**
	 * Create a future for a job that is not performed by this service.
	 *
	 * <p>
	 * The future follows the state of the job: it is done if the job has
	 * completed, and cancelled if the job was retracted. Otherwise, the future
	 * never completes, as this service does not know when the job does.
	 * </p>
	 *
	 * @param info
	 *        the job info
	 * @return the future
	 */
	private static Future<DatumImportResult> futureForJobInfo(DatumImportJobInfo info) {
		CompletableFuture<DatumImportResult> future = new CompletableFuture<>();
		if ( info.getImportState() == DatumImportState.Completed ) {
			future.complete(new BasicDatumImportResult(info));
		} else if ( info.getImportState() == DatumImportState.Retracted ) {
			future.cancel(false);
		}
		return future;
	}

	@Override
	public Collection<DatumImportStatus> datumImportJobStatusesForUser(Long userId,
			@Nullable Set<DatumImportState> states) {
		return jobInfoDao.findForUser(userId, states).stream().map(this::taskForJobInfo)
				.collect(toList());
	}

	@Override
	public @Nullable DatumImportStatus updateDatumImportJobConfigurationForUser(Long userId,
			String jobId, Configuration configuration) {
		requireSupportedInput(userId, configuration.getInputConfiguration());

		UserUuidPK id = new UserUuidPK(userId, UUID.fromString(jobId));
		final boolean updated = jobInfoDao.updateJobConfiguration(id, configuration,
				SecurityUtils.currentTokenId());
		DatumImportJobInfo info = jobInfoDao.get(id);
		if ( info == null ) {
			return null;
		}
		if ( !updated ) {
			throw notStagedException("update", info);
		}
		DatumImportTask task = taskForId(id);
		task.info.setConfig(info.getConfig());
		task.info.setTokenId(info.getTokenId());
		return task;
	}

	@Override
	public @Nullable DatumImportStatus updateDatumImportJobStateForUser(Long userId, String jobId,
			DatumImportState desiredState, @Nullable Set<DatumImportState> expectedStates) {
		UserUuidPK id = new UserUuidPK(userId, UUID.fromString(jobId));
		final boolean updated = jobInfoDao.updateJobState(id, desiredState, expectedStates);
		DatumImportJobInfo info = jobInfoDao.get(id);
		if ( info == null ) {
			return null;
		}
		if ( !updated && desiredState == DatumImportState.Queued ) {
			throw notStagedException("confirm", info);
		}
		DatumImportTask task = taskForId(id);
		task.info.setImportState(
				info.getImportState() != null ? info.getImportState() : DatumImportState.Unknown);
		return task;
	}

	private static DatumImportValidationException notStagedException(String action,
			DatumImportJobInfo info) {
		return new DatumImportValidationException(
				"Cannot %s import job that is not currently staged; current state is %s"
						.formatted(action, info.getImportState() != null ? info.getImportState()
								: DatumImportState.Unknown));
	}

	@Override
	public boolean updateJobState(UserUuidPK id, DatumImportState desiredState,
			@Nullable Set<DatumImportState> expectedStates) {
		return jobInfoDao.updateJobState(id, desiredState, expectedStates);
	}

	@Override
	public Collection<DatumImportStatus> deleteDatumImportJobsForUser(Long userId, Set<String> jobIds) {
		return deleteDatumImportJobsForUser(userId, jobIds, false);
	}

	@Override
	public Collection<DatumImportStatus> deleteDatumImportJobsForUser(Long userId, Set<String> jobIds,
			boolean force) {
		if ( jobIds == null || jobIds.isEmpty() ) {
			return List.of();
		}
		Set<DatumImportState> allowStates = (force ? null
				: EnumSet.complementOf(EnumSet.of(Claimed, Executing)));
		Set<UUID> ids = jobIds.stream().map(UUID::fromString).collect(toCollection(HashSet::new));
		int deleted = jobInfoDao.deleteForUser(userId, ids, allowStates);
		log.debug("Deleted {} import jobs for user {} matching ids {} in states {}", deleted, userId,
				jobIds, allowStates);
		taskMap.entrySet().removeIf(e -> {
			DatumImportTask task = e.getValue();
			boolean remove = userId.equals(task.getUserId()) && jobIds.contains(task.getJobId())
					&& (allowStates == null || allowStates.contains(task.getJobState()));
			if ( remove ) {
				task.cancel(true);
			}
			return remove;
		});
		List<DatumImportJobInfo> notDeleted = jobInfoDao.findForUser(userId, null).stream()
				.filter(job -> userId.equals(job.getUserId()) && ids.contains(job.id().getUuid()))
				.toList();
		notDeleted.forEach(job -> ids.remove(job.id().getUuid()));
		deleteImportDataFiles(userId, ids);
		return notDeleted.stream().map(this::taskForJobInfo).collect(toList());
	}

	/**
	 * Delete the data files of deleted jobs.
	 *
	 * <p>
	 * This does not wait for the resource storage. A problem there is only
	 * logged, as the jobs are deleted already.
	 * </p>
	 *
	 * @param userId
	 *        the ID of the user that owns the jobs
	 * @param jobIds
	 *        the IDs of the deleted jobs
	 */
	private void deleteImportDataFiles(Long userId, Set<UUID> jobIds) {
		if ( jobIds.isEmpty() ) {
			return;
		}
		final List<String> fileNames = new ArrayList<>(jobIds.size());
		for ( UUID jobId : jobIds ) {
			final File dataFile = getImportDataFile(new UserUuidPK(userId, jobId));
			fileNames.add(dataFile.getName());
			var _ = dataFile.delete();
		}
		final ResourceStorageService rss = this.resourceStorageService;
		if ( rss == null || !rss.isConfigured() ) {
			return;
		}
		try {
			var _ = rss.deleteResources(fileNames).whenComplete((failed, e) -> {
				if ( e != null ) {
					log.error("Error deleting files {} of deleted import jobs from storage [{}]: {}",
							fileNames, rss.getUid(), e.toString());
				} else if ( !failed.isEmpty() ) {
					log.warn("Files {} of deleted import jobs were not deleted from storage [{}]",
							failed, rss.getUid());
				} else {
					log.info("Deleted files {} of deleted import jobs from storage [{}]", fileNames,
							rss.getUid());
				}
			});
		} catch ( RuntimeException e ) {
			log.error("Error deleting files {} of deleted import jobs from storage [{}]: {}", fileNames,
					rss.getUid(), e.toString());
		}
	}

	/**
	 * Create an import context for a job.
	 *
	 * @param info
	 *        the job
	 * @param dataFile
	 *        the file with the data of the job; if it does not exist then the
	 *        data is copied there from the resource storage
	 * @param preview
	 *        {@code true} to only preview the data, without changing anything
	 * @param progressListener
	 *        an optional progress listener
	 * @return the context
	 * @throws IOException
	 *         if any IO error occurs
	 */
	private ImportContext createImportContext(DatumImportJobInfo info, File dataFile, boolean preview,
			@Nullable ProgressListener<DatumImportService> progressListener) throws IOException {
		Configuration config = info.getConfiguration();
		InputConfiguration inputConfig = (config != null ? config.getInputConfiguration() : null);
		DatumImportInputFormatService inputService = requireSupportedInput(info.getUserId(),
				inputConfig);

		Resource inputData;
		if ( info.hasMetadataValue(EMPTY_INPUT_RESOURCE_META, true) ) {
			inputData = new ByteArrayResource(new byte[0], info.getUserId() + "-" + info.getUuid());
		} else {
			if ( !dataFile.canRead() ) {
				boolean fetched = fetchImportResource(getImportDataFile(info.id()).getName(), dataFile);
				if ( !fetched || !dataFile.canRead() ) {
					throw new FileNotFoundException(
							"Data file for job " + info.id().getUuid() + " not found");
				}
			}
			inputData = new FileSystemResource(dataFile);
		}

		var basicInput = new BasicInputConfiguration(info.getUserId(), inputConfig);

		var resource = new BasicDatumImportResource(inputData, inputService.getInputContentType());
		return (preview ? inputService.createPreviewContext(basicInput, resource, progressListener)
				: inputService.createImportContext(basicInput, resource, progressListener));
	}

	private boolean fetchImportResource(String resourceName, File dataFile) throws IOException {
		final ResourceStorageService rss = this.resourceStorageService;
		if ( rss != null && rss.isConfigured() ) {
			try {
				CompletableFuture<Iterable<Resource>> resourcesFuture = rss.listResources(resourceName);
				Iterable<Resource> resources = resourcesFuture.get(resourceStorageWaitMs,
						TimeUnit.MILLISECONDS);
				for ( Resource r : resources ) {
					try (FileOutputStream out = new FileOutputStream(dataFile)) {
						FileCopyUtils.copy(r.getInputStream(), out);
					}
					return true;
				}
			} catch ( TimeoutException e ) {
				log.warn(
						"Timeout waiting {}ms to fetch data import file [{}] from resource storage [{}]",
						this.resourceStorageWaitMs, resourceName, rss.getUid());
			} catch ( InterruptedException e ) {
				log.warn(
						"Interrupted waiting {}ms for data import file [{}] to save to resource storage [{}], moving on",
						this.resourceStorageWaitMs, resourceName, rss.getUid());
			} catch ( ExecutionException | RuntimeException e ) {
				Throwable t = e;
				while ( t.getCause() != null ) {
					t = t.getCause();
				}
				log.error("Error fetching data import file [{}] from resource storage [{}]: {}",
						resourceName, rss.getUid(), t.getMessage(), t);
				throw new RuntimeException(
						"Failed to save import data to resource storage: " + t.getMessage());
			}
		}
		return false;
	}

	private void cleanupAfterImportDone(File dataFile) {
		var _ = dataFile.delete();
		final ResourceStorageService rss = this.resourceStorageService;
		if ( rss != null && rss.isConfigured() ) {
			try {
				CompletableFuture<Set<String>> f = rss.deleteResources(List.of(dataFile.getName()));
				f.get(resourceStorageWaitMs, TimeUnit.MILLISECONDS);
				log.info("Deleted completed data import resource from storage [{}]: {}", rss.getUid(),
						dataFile.getName());
			} catch ( TimeoutException e ) {
				log.warn(
						"Timeout waiting {}ms to delete data import file [{}] from resource storage [{}]",
						this.resourceStorageWaitMs, dataFile.getName(), rss.getUid());
			} catch ( InterruptedException e ) {
				log.warn(
						"Interrupted waiting {}ms to delete data import file [{}] from resource storage [{}]",
						this.resourceStorageWaitMs, dataFile.getName(), rss.getUid());
			} catch ( ExecutionException | RuntimeException e ) {
				Throwable t = e;
				while ( t.getCause() != null ) {
					t = t.getCause();
				}
				log.error("Error deleting data import file [{}] from resource storage [{}]: {}",
						dataFile.getName(), rss.getUid(), t.getMessage(), t);
			}
		}
	}

	/**
	 * Verify the source IDs of imported datum with the policy of a token.
	 */
	private static final class SourceIdVerifier {

		private final @Nullable SecurityPolicy policy;
		private final @Nullable String tokenId;
		private final AntPathMatcher sourceIdMatcher = new AntPathMatcher();
		private final Set<String> verifiedSourceIds = new HashSet<>(8);

		private SourceIdVerifier(@Nullable SecurityPolicy policy, @Nullable String tokenId) {
			super();
			this.policy = policy;
			this.tokenId = tokenId;
			sourceIdMatcher.setCachePatterns(false);
			sourceIdMatcher.setCaseSensitive(true);
		}

		private boolean isAllowed(GeneralNodeDatum d) {
			if ( policy == null || policy.getSourceIds() == null || policy.getSourceIds().isEmpty()
					|| verifiedSourceIds.contains(d.getSourceId()) ) {
				return true;
			}
			try {
				new SecurityPolicyEnforcer(policy, tokenId, d, sourceIdMatcher)
						.verifySourceIds(new String[] { d.getSourceId() });
				verifiedSourceIds.add(d.getSourceId());
				return true;
			} catch ( AuthorizationException e ) {
				return false;
			}
		}

	}

	private class DatumImportPreview
			implements Callable<FilterResults<GeneralNodeDatumComponents, GeneralNodeDatumPK>>,
			ProgressListener<DatumImportService> {

		private final DatumImportJobInfo info;
		private final int previewCount;
		private final List<GeneralNodeDatumComponents> results;
		private double percentComplete;

		/**
		 * Construct from a task info.
		 *
		 * @param info
		 *        the info
		 * @param previewCount
		 *        the maximum number of datum to preview
		 */
		private DatumImportPreview(DatumImportJobInfo info, int previewCount) {
			super();
			this.info = info;
			this.previewCount = previewCount;
			results = new ArrayList<>(previewCount);
			this.percentComplete = 0;
		}

		@Override
		public FilterResults<GeneralNodeDatumComponents, GeneralNodeDatumPK> call() throws Exception {
			final SolarNodeOwnership[] ownerships = nodeOwnershipDao
					.ownershipsForUserId(info.getUserId());
			final SecurityPolicy policy = tokenPolicyForId(info.getTokenId());

			final Map<Long, ZoneId> tzMap; // key set represents the allowed node IDs as well
			if ( ownerships != null ) {
				tzMap = new HashMap<>(ownerships.length);
				for ( SolarNodeOwnership ownership : ownerships ) {
					if ( policy == null || policy.getNodeIds() == null || policy.getNodeIds().isEmpty()
							|| policy.getNodeIds().contains(ownership.getNodeId()) ) {
						tzMap.put(ownership.getNodeId(), ownership.getZone());
					}
				}
			} else {
				tzMap = Map.of();
			}

			final SourceIdVerifier sourceIdVerifier = new SourceIdVerifier(policy, info.getTokenId());

			// data from the resource storage is only for this preview, as others might run now
			final File jobFile = getImportDataFile(info.id());
			final File previewFile = (jobFile.canRead() ? null
					: new File(getWorkDirectory(), jobFile.getName() + "-preview-" + UUID.randomUUID()));

			try (ImportContext input = createImportContext(info,
					previewFile != null ? previewFile : jobFile, true, this)) {
				for ( GeneralNodeDatum d : input ) {
					if ( !tzMap.containsKey(d.getNodeId()) ) {
						throw new AuthorizationException(Reason.ACCESS_DENIED, d.getNodeId());
					}
					if ( !sourceIdVerifier.isAllowed(d) ) {
						throw new DatumImportValidationException(
								"Import not allowed for source " + d.getSourceId());
					}
					ReportingGeneralNodeDatumComponents dc = new ReportingGeneralNodeDatumComponents(d);
					ZoneId tz = tzMap.get(d.getNodeId());
					dc.setLocalDateTime(d.getCreated().atZone(tz).toLocalDateTime());
					results.add(dc);
					if ( results.size() >= previewCount ) {
						break;
					}
				}
			} catch ( RuntimeException e ) {
				throw e;
			} catch ( Exception e ) {
				throw new RuntimeException(e);
			} finally {
				if ( previewFile != null ) {
					var _ = previewFile.delete();
				}
			}
			// provide an estimate of the overall results by extrapolating percentComplete
			Long totalCountEstimate = null;
			if ( percentComplete > 0 ) {
				totalCountEstimate = Math.round(results.size() / percentComplete);
			}
			return new BasicFilterResults<>(results, totalCountEstimate, 0L, results.size());
		}

		@Override
		public void progressChanged(@Nullable DatumImportService context, double amountComplete) {
			this.percentComplete = amountComplete;
		}

	}

	private class DatumImportTask implements Callable<DatumImportResult>, DatumImportStatus,
			ProgressListener<DatumImportService>, LoadingExceptionHandler<GeneralNodeDatum> {

		private final DatumImportJobInfo info;
		private Future<DatumImportResult> delegate;
		private @Nullable ExecutorService progressExecutor;
		private int lastPercentCompleteEvent;

		/** Set when the job turns out to be deleted while it is performed. */
		private volatile boolean deleted;

		/**
		 * Construct from a task info.
		 *
		 * <p>
		 * The {@code Future} methods follow the state of the job. Once this
		 * task has been submitted to an executor, call
		 * {@link #setDelegate(Future)} with the resulting {@code Future}.
		 * </p>
		 *
		 * @param info
		 *        the info
		 */
		private DatumImportTask(DatumImportJobInfo info) {
			super();
			this.info = requireNonNullArgument(info, "info");
			this.delegate = futureForJobInfo(info);
		}

		private void setDelegate(Future<DatumImportResult> delegate) {
			this.delegate = delegate;
		}

		/**
		 * Handle the result of an update of the job.
		 *
		 * @param updated
		 *        {@code false} if there was no job to update, because it was
		 *        deleted
		 */
		private void jobUpdated(boolean updated) {
			if ( !updated && !deleted ) {
				log.info("Datum import job {} for user {} was deleted; stopping import",
						info.id().getUuid(), info.getUserId());
				deleted = true;
			}
		}

		private void requireNotDeleted() {
			if ( deleted ) {
				throw new CancellationException("Import cancelled, because the job was deleted.");
			}
		}

		private synchronized boolean isExecuting() {
			return progressExecutor != null;
		}

		private synchronized ExecutorService progressExecutor() {
			ExecutorService s = this.progressExecutor;
			if ( s == null ) {
				s = Executors.newSingleThreadExecutor();
				this.progressExecutor = s;
			}
			return s;
		}

		@Override
		public DatumImportResult call() throws Exception {
			// update status to indicate we've started
			info.setPercentComplete(0);
			info.setStarted(clock.instant());
			updateTaskStatus(DatumImportState.Executing);

			try {
				doImport();
				String msg = "Loaded " + getLoadedCount() + " datum.";
				updateTaskStatus(DatumImportState.Completed, Boolean.TRUE, msg, clock.instant());
			} catch ( Exception e ) {
				if ( e instanceof RemoteServiceException || e instanceof CancellationException ) {
					// don't bother with stack trace
					log.warn("Error importing datum for task {}: {}", this, e.getMessage());
				} else {
					log.warn("Error importing datum for task {}", this, e);
				}
				Throwable root = e;
				while ( root.getCause() != null ) {
					root = root.getCause();
				}
				StringBuilder msg = new StringBuilder();
				if ( e instanceof AuthorizationException ae ) {
					if ( ae.getReason() == Reason.ACCESS_DENIED ) {
						msg.append("Not authorized to load data for ")
								.append(ae.getId() instanceof Long ? "node" : "source").append(" ")
								.append(ae.getId()).append(".");
					} else {
						msg.append(ae.getMessage());
					}
				} else if ( root instanceof InterruptedException ) {
					msg.append("Cancelled.");
				} else {
					if ( root.getMessage() == null && e.getMessage() != null ) {
						msg.append(e.getMessage());
					} else if ( root.getMessage() == null ) {
						msg.append(root.getClass().getSimpleName());
					} else {
						msg.append(root.getMessage());
					}
					if ( e instanceof DatumImportValidationException dive ) {
						if ( dive.getCause() != null && root.getMessage() != null ) {
							msg.insert(0, " ");
							msg.insert(0, dive.getMessage());
						}
						if ( dive.getLineNumber() != null ) {
							msg.append("; line ").append(dive.getLineNumber());
						}
						if ( dive.getLine() != null ) {
							msg.append("; <span class=\"input-line\">").append(dive.getLine())
									.append("</span>");
						}
					}
				}
				updateTaskStatus(DatumImportState.Completed, Boolean.FALSE, msg.toString(),
						clock.instant());
				userEventAppenderBiz.addEvent(info.getUserId(),
						eventForUserRelatedKey(info.getId(), DATUM_IMPORT_ERROR_TAGS, msg.toString(),
								Map.of(DATUM_COUNT_DATA_KEY, info.getLoadedCount())));
			} finally {
				if ( info.getImportState() != DatumImportState.Completed ) {
					updateTaskStatus(DatumImportState.Completed);
				}
				ExecutorService s = progressExecutor();
				if ( !s.isShutdown() ) {
					s.shutdown();
					try {
						var _ = s.awaitTermination(5, TimeUnit.MINUTES);
					} catch ( InterruptedException e ) {
						// ignore this one
					}
				}
			}
			return new BasicDatumImportResult(info);
		}

		private void updateTaskStatus(DatumImportState state) {
			updateTaskStatus(state, null, null, null);
		}

		private void updateTaskStatus(DatumImportState state, @Nullable Boolean success,
				@Nullable String message, @Nullable Instant completionDate) {
			log.info(
					"Datum import job {} for user {} transitioned to state {} with success {}; loaded {} datum",
					info.id().getUuid(), info.getUserId(), state, success, getLoadedCount());
			info.setImportState(state);
			if ( success != null ) {
				info.setJobSuccess(success);
			}
			if ( message != null ) {
				info.setMessage(message);
			}
			if ( completionDate != null ) {
				info.setCompleted(completionDate);
			}
			postJobStatusChangedEvent(this, info);
			var _ = progressExecutor()
					.submit(new StatusUpdater(this, (DatumImportJobInfo) info.clone()));
		}

		@Override
		public void handleLoadingException(Throwable t, LoadingContext<GeneralNodeDatum> context) {
			if ( t instanceof DatumImportValidationException ve ) {
				throw new DatumImportException(
						ve.getMessage() != null ? ve.getMessage() : ve.getClass().getSimpleName(),
						ve.getCause(), ve.getLineNumber(), ve.getLine(), context.getCommittedCount());
			}
			throw new DatumImportException("Error importing datum " + context.getLastLoadedEntity(), t,
					context.getLoadedCount() + 1, null, context.getCommittedCount());
		}

		private void doImport() throws IOException {
			Configuration config = info.getConfiguration();
			if ( config == null ) {
				throw new IllegalArgumentException("Configuration missing for job " + info.id());
			}

			final SolarNodeOwnership[] ownerships = nodeOwnershipDao
					.ownershipsForUserId(info.getUserId());
			final SecurityPolicy policy = tokenPolicyForId(info.getTokenId());

			Set<Long> allowedNodeIds = (ownerships != null
					? Arrays.stream(ownerships).map(SolarNodeOwnership::getNodeId)
							.filter(nodeId -> policy == null || policy.getNodeIds() == null
									|| policy.getNodeIds().isEmpty()
									|| policy.getNodeIds().contains(nodeId))
							.collect(Collectors.toSet())
					: Collections.emptySet());
			final SourceIdVerifier sourceIdVerifier = new SourceIdVerifier(policy, info.getTokenId());

			LoadingTransactionMode txMode = LoadingTransactionMode.SingleTransaction;
			Integer batchSize = null;
			if ( config.getBatchSize() != null ) {
				int bs = config.getBatchSize();
				if ( bs == 1 ) {
					txMode = LoadingTransactionMode.NoTransaction;
				} else if ( bs > 1 ) {
					txMode = LoadingTransactionMode.BatchTransactions;
					batchSize = config.getBatchSize();
				}
			}
			BasicBulkLoadingOptions loadingOptions = new BasicBulkLoadingOptions(config.getName(),
					batchSize, txMode, null);

			log.info(
					"Starting datum import job {} for user {} from resource {} and tx mode {}; configuration: {}",
					info.id().getUuid(), info.getUserId(), getImportDataFile(info.id()), txMode, config);
			userEventAppenderBiz.addEvent(info.getUserId(), eventForUserRelatedKey(info.getId(),
					DATUM_IMPORT_TAGS, "Import datum", importDatumUserEventData(txMode)));

			try (ImportContext input = createImportContext(info, getImportDataFile(info.id()), false,
					this);
					LoadingContext<GeneralNodeDatum> loader = datumDao
							.createBulkLoadingContext(loadingOptions, this)) {
				try {
					for ( GeneralNodeDatum d : input ) {
						requireNotDeleted();
						if ( !allowedNodeIds.contains(d.getNodeId()) ) {
							log.warn(
									"Datum import job {} denied access to node {}; allowed nodes are: {}",
									info.getId(), d.getNodeId(),
									StringUtils.commaDelimitedStringFromCollection(allowedNodeIds));
							throw new AuthorizationException(Reason.ACCESS_DENIED, d.getNodeId());
						}
						if ( !sourceIdVerifier.isAllowed(d) ) {
							log.warn(
									"Datum import job {} denied access to source {}; allowed sources are: {}",
									info.id(), d.getSourceId(),
									StringUtils.commaDelimitedStringFromCollection(
											policy != null ? policy.getSourceIds() : null));
							throw new AuthorizationException(Reason.ACCESS_DENIED, d.getSourceId());
						}
						d.setPosted(info.getImportDate());
						loader.load(d);
						long count = loader.getLoadedCount();
						info.setLoadedCount(count);
						if ( progressLogCount > 0 && count % progressLogCount == 0 ) {
							log.info("Datum import job {} for user {} loaded {} datum with progress {}",
									info.id().getUuid(), info.getUserId(), count,
									info.getPercentComplete());
						}
					}
					requireNotDeleted();
					loader.commit();
					userEventAppenderBiz.addEvent(info.getUserId(),
							eventForUserRelatedKey(info.getId(), DATUM_IMPORT_TAGS, "Import datum end",
									Map.of(DATUM_COUNT_DATA_KEY, loader.getCommittedCount(),
											DATUM_COUNT_BY_SOURCE_DATA_KEY,
											loader.committedCountsPerSource())));
				} catch ( Exception e ) {
					if ( txMode == LoadingTransactionMode.NoTransaction ) {
						try {
							loader.commit();
						} catch ( Exception e2 ) {
							log.warn(
									"Unable to commit datum import job {} statistics for user {} after load exception: {}",
									info.id().getUuid(), info.getUserId(), e2.toString());
						}
					}
					throw e;
				} finally {
					info.setLoadedCount(loader.getCommittedCount());
				}
			} catch ( RuntimeException e ) {
				throw e;
			} catch ( Exception e ) {
				throw new RuntimeException(e);
			} finally {
				if ( !info.hasMetadataValue(EMPTY_INPUT_RESOURCE_META, true) ) {
					cleanupAfterImportDone(getImportDataFile(info.id()));
				}
			}
		}

		private Map<String, Object> importDatumUserEventData(LoadingTransactionMode txMode) {
			Map<String, Object> data = new LinkedHashMap<>(4);
			data.put(CONFIGURATION_DATA_KEY, JsonUtils.getStringMapFromObject(info.getConfig()));
			data.put(RESOURCE_DATA_KEY, getImportDataFile(info.id()).getName());
			data.put(TRANSACTION_MODE_DATA_KEY, txMode.name());
			if ( info.getTokenId() != null ) {
				data.put(TOKEN_ID_DATA_KEY, info.getTokenId());
			}
			return data;
		}

		@Override
		public synchronized void progressChanged(@Nullable DatumImportService context,
				double amountComplete) {
			log.trace("Datum import job {} for user {} progress changed: {}", info.id().getUuid(),
					info.getUserId(), amountComplete);
			// some input makes progress without any datum, so stop here as well
			requireNotDeleted();
			// update progress in different thread, so state updated outside import transaction
			DatumImportJobInfo info = this.info;
			var _ = progressExecutor()
					.submit(new ProgressUpdater(this, amountComplete, getLoadedCount()));
			info.setPercentComplete(amountComplete);
			final int eventBucket = nonnull(down((int) (amountComplete * 100), 10), "Amount complete")
					.intValue();
			if ( eventBucket > lastPercentCompleteEvent ) {
				lastPercentCompleteEvent = eventBucket;
				userEventAppenderBiz.addEvent(info.getUserId(),
						eventForUserRelatedKey(info.getId(), DATUM_IMPORT_PROGRESS_TAGS, null,
								Map.of(PERCENT_COMPLETE_DATA_KEY, amountComplete, DATUM_COUNT_DATA_KEY,
										info.getLoadedCount())));
			}
			postJobStatusChangedEvent(this, info);
		}

		@Override
		public Configuration getConfiguration() {
			return ObjectUtils.nonnull(info.getConfiguration(), "Configuration");
		}

		@Override
		public Long getUserId() {
			return info.getUserId();
		}

		@Override
		public String getJobId() {
			return info.id().getUuid().toString();
		}

		@Override
		public DatumImportState getJobState() {
			return info.getImportState() != null ? info.getImportState() : DatumImportState.Unknown;
		}

		@Override
		public @Nullable String getGroupKey() {
			return info.getGroupKey();
		}

		@Override
		public double getPercentComplete() {
			return info.getPercentComplete();
		}

		@Override
		public long getSubmitDate() {
			Instant d = info.getCreated();
			return (d != null ? d.toEpochMilli() : 0);
		}

		@Override
		public long getImportDate() {
			Instant d = info.getImportDate();
			return (d != null ? d.toEpochMilli() : 0);
		}

		@Override
		public long getStartedDate() {
			Instant d = info.getStarted();
			return (d != null ? d.toEpochMilli() : 0);
		}

		@Override
		public long getCompletionDate() {
			Instant d = info.getCompleted();
			return (d != null ? d.toEpochMilli() : 0);
		}

		@Override
		public boolean cancel(boolean mayInterruptIfRunning) {
			return delegate.cancel(mayInterruptIfRunning);
		}

		@Override
		public boolean isCancelled() {
			return delegate.isCancelled();
		}

		@Override
		public boolean isDone() {
			return delegate.isDone();
		}

		@Override
		public DatumImportResult get() throws InterruptedException, ExecutionException {
			return delegate.get();
		}

		@Override
		public DatumImportResult get(long timeout, TimeUnit unit)
				throws InterruptedException, ExecutionException, TimeoutException {
			return delegate.get(timeout, unit);
		}

		@Override
		public boolean isSuccess() {
			return info.isSuccess();
		}

		@Override
		public @Nullable String getMessage() {
			return info.getMessage();
		}

		@Override
		public long getLoadedCount() {
			return info.getLoadedCount();
		}

		@Override
		public String toString() {
			return "DatumImportTask{userId=" + getUserId() + ",jobId=" + getJobId() + ",config="
					+ (info != null ? info.getConfig() : null) + ",jobState=" + getJobState()
					+ ",percentComplete=" + getPercentComplete() + ",completionDate="
					+ getCompletionDate() + "}";
		}

	}

	private class StatusUpdater implements Runnable {

		private final DatumImportTask task;
		private final DatumImportJobInfo info;

		private StatusUpdater(DatumImportTask task, DatumImportJobInfo info) {
			super();
			this.task = task;
			this.info = info;
		}

		@Override
		public void run() {
			task.jobUpdated(jobInfoDao.updateJobStatus(info));
		}

	}

	private class ProgressUpdater implements Runnable {

		private final DatumImportTask task;
		private final double percentComplete;
		private final long loadedCount;

		private ProgressUpdater(DatumImportTask task, double percentComplete, long loadedCount) {
			super();
			this.task = task;
			this.percentComplete = percentComplete;
			this.loadedCount = loadedCount;
		}

		@Override
		public void run() {
			task.jobUpdated(jobInfoDao.updateJobProgress(task.info.id(), percentComplete, loadedCount));
		}

	}

	/**
	 * Get a {@link SecurityToken} for a given token ID.
	 *
	 * @param tokenId
	 *        the ID of the token to get, or {@code null}
	 * @return the token, or {@code null} if {@code token} is {@code null}
	 * @throws AuthorizationException
	 *         if {@code token} is not {@code null} but a {@link SecurityToken}
	 *         is not found for it
	 */
	private @Nullable SecurityToken tokenForId(@Nullable String tokenId) throws AuthorizationException {
		if ( tokenId == null ) {
			return null;
		}
		SecurityToken token = securityTokenDao.securityTokenForId(tokenId);
		if ( token == null ) {
			throw new AuthorizationException(Reason.ACCESS_DENIED, tokenId);
		}
		return token;
	}

	/**
	 * Get a {@link SecurityPolicy} for a given token ID.
	 *
	 * @param tokenId
	 *        the ID of the token to get, or {@code null}
	 * @return the policy, or {@code null} if {@code token} is {@code null} or
	 *         the token has no policy
	 * @throws AuthorizationException
	 *         if {@code token} is not {@code null} but a {@link SecurityToken}
	 *         is not found for it
	 */
	private @Nullable SecurityPolicy tokenPolicyForId(@Nullable String tokenId)
			throws AuthorizationException {
		SecurityToken token = tokenForId(tokenId);
		return token != null ? token.getPolicy() : null;
	}

	/**
	 * Set the minimum time, in milliseconds, to maintain import job status
	 * information after the job has completed.
	 *
	 * @param completedTaskMinimumCacheTime
	 *        the time in milliseconds to set
	 */
	public final void setCompletedTaskMinimumCacheTime(long completedTaskMinimumCacheTime) {
		this.completedTaskMinimumCacheTime = completedTaskMinimumCacheTime;
	}

	/**
	 * Configure an {@link ExecutorService} to run import preview tasks with.
	 *
	 * <p>
	 * If configured, then all import preview requests via
	 * {@link #previewStagedImportRequest(DatumImportPreviewRequest)} will be
	 * executed via this service. If not configured, import preview requests
	 * will be performed on the calling thread.
	 * </p>
	 *
	 * @param previewExecutor
	 *        the executor to set
	 */
	public final void setPreviewExecutor(@Nullable AsyncTaskExecutor previewExecutor) {
		this.previewExecutor = previewExecutor;
	}

	/**
	 * Set the maximum number of datum to preview in staged import jobs.
	 *
	 * @param maxPreviewCount
	 *        the maximum number of datum to preview; defaults to
	 *        {@link #DEFAULT_MAX_PREVIEW_COUNT}
	 */
	public final void setMaxPreviewCount(int maxPreviewCount) {
		this.maxPreviewCount = maxPreviewCount;
	}

	/**
	 * Set the import progress log frequency.
	 *
	 * <p>
	 * This controls how often a status log will be emitted, based on the number
	 * of datum imported.
	 * </p>
	 *
	 * @param progressLogCount
	 *        the count of datum imported to emit a status log
	 */
	public final void setProgressLogCount(int progressLogCount) {
		this.progressLogCount = progressLogCount;
	}

	/**
	 * Set an optional {@link ResourceStorageService} to store import data files
	 * on.
	 *
	 * <p>
	 * This can be used as shared storage between different applications that
	 * accept the import data file versus later process it. Files will still be
	 * copied to the configured work directory first. If this service is
	 * available, the data file will then be copied to this service so it can be
	 * shared by other applications, and deleted from the work directory. A
	 * preview copies the file from this service to the work directory, for as
	 * long as it takes.
	 * </p>
	 *
	 * @param resourceStorageService
	 *        the storage service to use
	 * @since 1.1
	 */
	public final void setResourceStorageService(
			@Nullable ResourceStorageService resourceStorageService) {
		this.resourceStorageService = resourceStorageService;
	}

	/**
	 * Get the amount of time to wait for saving import data to resource storage
	 * before abandoning waiting for the result.
	 *
	 * @param resourceStorageWaitMs
	 *        the time to wait, in milliseconds; defaults to
	 *        {@link #DEFAULT_RESOURCE_STORAGE_WAIT_MS}
	 * @since 1.1
	 */
	public final void setResourceStorageWaitMs(long resourceStorageWaitMs) {
		this.resourceStorageWaitMs = resourceStorageWaitMs;
	}

}
