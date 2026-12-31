/* ==================================================================
 * UserNodeEventTaskProcessorJobTests.java - 10/06/2020 9:06:59 am
 * 
 * Copyright 2020 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.datum.event.jobs.test;

import static java.time.Instant.now;
import static java.util.Arrays.asList;
import static java.util.UUID.randomUUID;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.user.datum.event.jobs.UserNodeEventTaskProcessorJob.DEFAULT_TOPIC;
import static org.easymock.EasyMock.expect;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.cache.Cache;
import javax.cache.CacheManager;
import javax.cache.Caching;
import javax.cache.expiry.Duration;
import org.easymock.EasyMock;
import org.easymock.IAnswer;
import org.ehcache.core.config.DefaultConfiguration;
import org.ehcache.impl.config.persistence.DefaultPersistenceConfiguration;
import org.ehcache.jsr107.EhcacheCachingProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import net.solarnetwork.central.RepeatableTaskException;
import net.solarnetwork.central.support.JCacheFactoryBean;
import net.solarnetwork.central.user.datum.event.biz.UserNodeEventHookService;
import net.solarnetwork.central.user.datum.event.dao.UserNodeEventTaskDao;
import net.solarnetwork.central.user.datum.event.domain.UserNodeEvent;
import net.solarnetwork.central.user.datum.event.domain.UserNodeEventHookConfiguration;
import net.solarnetwork.central.user.datum.event.domain.UserNodeEventTask;
import net.solarnetwork.central.user.datum.event.domain.UserNodeEventTaskState;
import net.solarnetwork.central.user.datum.event.jobs.UserNodeEventTaskProcessorJob;

/**
 * Test cases for the {@link UserNodeEventTaskProcessorJob} class.
 * 
 * @author matt
 * @version 2.1
 */
public class UserNodeEventTaskProcessorJobTests {

	private static final String TEST_SERVICE_CACHE_NAME = "Test UserNodeEventHookService";
	private static final Long TEST_USER_ID = -1L;
	private static final String TEST_SERVICE_ID = "test.service";

	private PlatformTransactionManager txManager;
	private UserNodeEventTaskDao taskDao;
	private UserNodeEventHookService hookService;
	private CacheManager cacheManager;
	private Cache<String, UserNodeEventHookService> serviceCache;
	private TestJob job;

	private static class TestJob extends UserNodeEventTaskProcessorJob {

		public TestJob(TransactionTemplate transactionTemplate, UserNodeEventTaskDao taskDao,
				List<UserNodeEventHookService> hookServices) {
			super(transactionTemplate, taskDao, hookServices);
			ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
			executor.setCorePoolSize(2);
			executor.setAllowCoreThreadTimeOut(true);
			executor.initialize();
			setParallelTaskExecutor(executor);
		}

	}

	@BeforeEach
	public void setup() throws Exception {
		txManager = EasyMock.createMock(PlatformTransactionManager.class);
		taskDao = EasyMock.createMock(UserNodeEventTaskDao.class);
		hookService = EasyMock.createMock(UserNodeEventHookService.class);

		cacheManager = createCacheManager();

		JCacheFactoryBean<String, UserNodeEventHookService> factory = new JCacheFactoryBean<>(
				cacheManager, String.class, UserNodeEventHookService.class);
		factory.setName(TEST_SERVICE_CACHE_NAME);
		factory.setHeapMaxEntries(100);
		factory.setExpiryPolicy(JCacheFactoryBean.ExpiryPolicy.Created);
		factory.setExpiryDuration(new Duration(TimeUnit.SECONDS, 2));
		factory.afterPropertiesSet();
		serviceCache = factory.getObject();

		job = new TestJob(new TransactionTemplate(txManager), taskDao, asList(hookService));
	}

	public static CacheManager createCacheManager() {
		try {
			File path = Files.createTempDirectory("net.solarnetwork.central.user.datum.event.jobs.test")
					.toFile();
			path.deleteOnExit();
			EhcacheCachingProvider cachingProvider = (EhcacheCachingProvider) Caching
					.getCachingProvider("org.ehcache.jsr107.EhcacheCachingProvider");
			DefaultConfiguration configuration = new DefaultConfiguration(
					cachingProvider.getDefaultClassLoader(), new DefaultPersistenceConfiguration(path));
			return cachingProvider.getCacheManager(cachingProvider.getDefaultURI(), configuration);
		} catch ( IOException e ) {
			throw new RuntimeException(e);
		}
	}

	private void replayAll(Object... mocks) {
		EasyMock.replay(txManager, taskDao, hookService);
		if ( mocks != null ) {
			EasyMock.replay(mocks);
		}
	}

	@AfterEach
	public void teardown() {
		if ( serviceCache != null ) {
			serviceCache.close();
		}
		cacheManager.destroyCache(TEST_SERVICE_CACHE_NAME);
		EasyMock.verify(txManager, taskDao, hookService);
	}

	private void assertTaskNotCompleted(UserNodeEventTask task) {
		assertTaskResult(task, false, false);
	}

	private void assertTaskResult(UserNodeEventTask task, boolean completed, boolean success) {
		if ( completed ) {
			assertThat("Task completed", task.getCompleted(), notNullValue());
			assertThat("Task success", task.getSuccess(), equalTo(success));
			assertThat("Task status", task.getStatus(), equalTo(UserNodeEventTaskState.Completed));
		} else {
			assertThat("Task not completed", task.getCompleted(), nullValue());
			assertThat("Task without success", task.getSuccess(), nullValue());
			assertThat("Task without status", task.getStatus(), nullValue());
		}
	}

	@Test
	public void run_singleThread_noTasks() throws Exception {
		// GIVEN
		job.setParallelism(1);
		job.setMaximumWaitMs(5000L);

		TransactionStatus tx = EasyMock.createMock(TransactionStatus.class);
		expect(txManager.getTransaction(EasyMock.anyObject())).andReturn(tx);
		expect(taskDao.claimQueuedTask(DEFAULT_TOPIC)).andReturn(null);
		txManager.commit(tx);

		// WHEN
		replayAll(tx);
		job.run();

		// THEN
	}

	@Test
	public void run_singleThread_oneTask_missingService() throws Exception {
		// GIVEN
		job.setParallelism(1);
		job.setMaximumWaitMs(5000L);

		TransactionStatus tx = EasyMock.createMock(TransactionStatus.class);
		expect(txManager.getTransaction(EasyMock.anyObject())).andReturn(tx);

		var conf = new UserNodeEventHookConfiguration(randomLong(), TEST_USER_ID, now(), "",
				TEST_SERVICE_ID);
		UserNodeEvent event = new UserNodeEvent(randomUUID(), Instant.now());
		UserNodeEventTask task = new UserNodeEventTask(event.getId(), event.getCreated(), randomLong(),
				conf.getConfigurationId());
		event.setTask(task);
		event.setConfig(conf);

		// claim task
		expect(taskDao.claimQueuedTask(DEFAULT_TOPIC)).andReturn(event);

		// execute task
		expect(hookService.getId()).andReturn("this.service.not.found").atLeastOnce();

		// complete task
		taskDao.taskCompleted(task);
		txManager.commit(tx);

		// look for another task to execute
		TransactionStatus tx2 = EasyMock.createMock(TransactionStatus.class);
		expect(txManager.getTransaction(EasyMock.anyObject())).andReturn(tx2);
		expect(taskDao.claimQueuedTask(DEFAULT_TOPIC)).andReturn(null);
		txManager.commit(tx2);

		// WHEN
		replayAll(tx, tx2);
		job.run();

		// THEN
		assertTaskResult(task, true, false);
	}

	@Test
	public void run_singleThread_oneTask() throws Exception {
		// GIVEN
		job.setParallelism(1);
		job.setMaximumWaitMs(5000L);

		TransactionStatus tx = EasyMock.createMock(TransactionStatus.class);
		expect(txManager.getTransaction(EasyMock.anyObject())).andReturn(tx);

		var conf = new UserNodeEventHookConfiguration(randomLong(), TEST_USER_ID, now(), "",
				TEST_SERVICE_ID);
		var event = new UserNodeEvent(randomUUID(), now());
		var task = new UserNodeEventTask(event.getId(), event.getCreated(), randomLong(),
				conf.getConfigurationId());
		event.setTask(task);
		event.setConfig(conf);

		// claim task
		expect(taskDao.claimQueuedTask(DEFAULT_TOPIC)).andReturn(event);

		// execute task
		expect(hookService.getId()).andReturn(TEST_SERVICE_ID).atLeastOnce();
		expect(hookService.processUserNodeEventHook(conf, task)).andReturn(true);

		// complete task
		taskDao.taskCompleted(task);
		txManager.commit(tx);

		// look for another task to execute
		TransactionStatus tx2 = EasyMock.createMock(TransactionStatus.class);
		expect(txManager.getTransaction(EasyMock.anyObject())).andReturn(tx2);
		expect(taskDao.claimQueuedTask(DEFAULT_TOPIC)).andReturn(null);
		txManager.commit(tx2);

		// WHEN
		replayAll(tx, tx2);
		job.run();

		// THEN
		assertTaskResult(task, true, true);
	}

	@Test
	public void run_singleThread_oneTask_TimeoutException() throws Exception {
		// GIVEN
		job.setParallelism(1);
		job.setMaximumWaitMs(5000L);
		job.setServiceTimeout(500L);

		TransactionStatus tx = EasyMock.createMock(TransactionStatus.class);
		expect(txManager.getTransaction(EasyMock.anyObject())).andReturn(tx);

		var conf = new UserNodeEventHookConfiguration(randomLong(), TEST_USER_ID, now(), "",
				TEST_SERVICE_ID);
		var event = new UserNodeEvent(randomUUID(), now());
		var task = new UserNodeEventTask(event.getId(), event.getCreated(), randomLong(),
				conf.getConfigurationId());
		event.setTask(task);
		event.setConfig(conf);

		// claim task
		expect(taskDao.claimQueuedTask(DEFAULT_TOPIC)).andReturn(event);

		// execute task, but never return
		final CountDownLatch latch = new CountDownLatch(1);
		expect(hookService.getId()).andReturn(TEST_SERVICE_ID).atLeastOnce();
		expect(hookService.processUserNodeEventHook(conf, task)).andAnswer(new IAnswer<Boolean>() {

			@Override
			public Boolean answer() throws Throwable {
				latch.await();
				return true;
			}
		});

		// rollback
		txManager.rollback(tx);

		// look for another task to execute
		TransactionStatus tx2 = EasyMock.createMock(TransactionStatus.class);
		expect(txManager.getTransaction(EasyMock.anyObject())).andReturn(tx2);
		expect(taskDao.claimQueuedTask(DEFAULT_TOPIC)).andReturn(null);
		txManager.commit(tx2);

		// WHEN
		replayAll(tx, tx2);
		job.run();
		latch.countDown();

		// THEN
		assertTaskNotCompleted(task);
	}

	@Test
	public void run_singleThread_oneTask_RepeatableTaskException() throws Exception {
		// GIVEN
		job.setParallelism(1);
		job.setMaximumWaitMs(5000L);
		job.setServiceTimeout(500L);

		TransactionStatus tx = EasyMock.createMock(TransactionStatus.class);
		expect(txManager.getTransaction(EasyMock.anyObject())).andReturn(tx);

		var conf = new UserNodeEventHookConfiguration(randomLong(), TEST_USER_ID, now(), "",
				TEST_SERVICE_ID);
		var event = new UserNodeEvent(randomUUID(), now());
		var task = new UserNodeEventTask(event.getId(), event.getCreated(), randomLong(),
				conf.getConfigurationId());
		event.setTask(task);
		event.setConfig(conf);

		// claim task
		expect(taskDao.claimQueuedTask(DEFAULT_TOPIC)).andReturn(event);

		// execute task, but never return
		expect(hookService.getId()).andReturn(TEST_SERVICE_ID).atLeastOnce();
		expect(hookService.processUserNodeEventHook(conf, task))
				.andThrow(new RepeatableTaskException("Test"));

		// rollback
		txManager.rollback(tx);

		// look for another task to execute
		TransactionStatus tx2 = EasyMock.createMock(TransactionStatus.class);
		expect(txManager.getTransaction(EasyMock.anyObject())).andReturn(tx2);
		expect(taskDao.claimQueuedTask(DEFAULT_TOPIC)).andReturn(null);
		txManager.commit(tx2);

		// WHEN
		replayAll(tx, tx2);
		job.run();

		// THEN
		assertTaskNotCompleted(task);
	}

	/**
	 * A task the executor does not accept, because it is shutting down, goes
	 * back to the queue, and nothing more is claimed.
	 */
	@Test
	public void run_singleThread_rejected() throws Exception {
		// GIVEN
		job.setParallelism(1);

		final var executor = new ThreadPoolTaskExecutor();
		executor.initialize();
		executor.shutdown();
		job.setParallelTaskExecutor(executor);

		TransactionStatus tx = EasyMock.createMock(TransactionStatus.class);
		expect(txManager.getTransaction(EasyMock.anyObject())).andReturn(tx);

		var conf = new UserNodeEventHookConfiguration(randomLong(), TEST_USER_ID, now(), "",
				TEST_SERVICE_ID);
		var event = new UserNodeEvent(randomUUID(), now());
		var task = new UserNodeEventTask(event.getId(), event.getCreated(), randomLong(),
				conf.getConfigurationId());
		event.setTask(task);
		event.setConfig(conf);

		// claim task, once only
		expect(taskDao.claimQueuedTask(DEFAULT_TOPIC)).andReturn(event);
		expect(hookService.getId()).andReturn(TEST_SERVICE_ID).atLeastOnce();

		// rollback, to return task to queue
		txManager.rollback(tx);

		// WHEN
		replayAll(tx);
		job.run();

		// THEN
		assertTaskNotCompleted(task);
	}

	/**
	 * A task the executor accepted, but had not started before it was shut
	 * down, goes back to the queue, and nothing more is claimed.
	 */
	@Test
	public void run_singleThread_cancelledBeforeStarting() throws Exception {
		// GIVEN
		job.setParallelism(1);

		final var executor = new ThreadPoolTaskExecutor();
		executor.setCorePoolSize(1);
		executor.initialize();
		job.setParallelTaskExecutor(executor);

		// keep the only thread busy, so the hook task has to wait
		executor.execute(() -> {
			try {
				new CountDownLatch(1).await();
			} catch ( InterruptedException e ) {
				// shut down
			}
		});

		TransactionStatus tx = EasyMock.createMock(TransactionStatus.class);
		expect(txManager.getTransaction(EasyMock.anyObject())).andReturn(tx);

		var conf = new UserNodeEventHookConfiguration(randomLong(), TEST_USER_ID, now(), "",
				TEST_SERVICE_ID);
		var event = new UserNodeEvent(randomUUID(), now());
		var task = new UserNodeEventTask(event.getId(), event.getCreated(), randomLong(),
				conf.getConfigurationId());
		event.setTask(task);
		event.setConfig(conf);

		// claim task, once only
		expect(taskDao.claimQueuedTask(DEFAULT_TOPIC)).andReturn(event);
		expect(hookService.getId()).andReturn(TEST_SERVICE_ID).atLeastOnce();

		// rollback, to return task to queue
		txManager.rollback(tx);

		// WHEN
		replayAll(tx);
		final var execution = CompletableFuture.runAsync(job);
		final long expires = System.currentTimeMillis() + 5000L;
		while ( executor.getQueueSize() < 1 && System.currentTimeMillis() < expires ) {
			Thread.sleep(5);
		}
		executor.shutdown();
		execution.get(10, TimeUnit.SECONDS);

		// THEN
		assertTaskNotCompleted(task);
	}

}
