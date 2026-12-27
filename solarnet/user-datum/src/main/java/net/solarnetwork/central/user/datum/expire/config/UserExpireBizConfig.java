/* ==================================================================
 * UserExpireBizConfig.java - 21/10/2021 9:02:10 AM
 * 
 * Copyright 2021 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.datum.expire.config;

import java.time.Clock;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.core.task.SimpleAsyncTaskExecutor;
import org.springframework.scheduling.TaskScheduler;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.datum.v2.dao.DatumMaintenanceDao;
import net.solarnetwork.central.user.dao.UserAuthTokenDao;
import net.solarnetwork.central.user.dao.UserNodeDao;
import net.solarnetwork.central.user.datum.expire.biz.dao.DaoUserDatumDeleteBiz;
import net.solarnetwork.central.user.datum.expire.biz.dao.DaoUserExpireBiz;
import net.solarnetwork.central.user.datum.expire.dao.ExpireUserDataConfigurationDao;
import net.solarnetwork.central.user.datum.expire.dao.UserDatumDeleteJobInfoDao;
import net.solarnetwork.domain.datum.Aggregation;
import net.solarnetwork.event.AppEventPublisher;
import net.solarnetwork.support.PrefixedMessageSource;

/**
 * Configuration for user datum expire services.
 * 
 * @author matt
 * @version 1.3
 */
@Configuration(proxyBeanMethods = false)
public class UserExpireBizConfig {

	@Autowired
	private TaskScheduler taskScheduler;

	@Autowired
	private UserNodeDao userNodeDao;

	@Autowired
	private UserAuthTokenDao userAuthTokenDao;

	@Autowired
	private DatumMaintenanceDao datumDao;

	@Autowired
	private UserDatumDeleteJobInfoDao jobInfoDao;

	@Autowired
	private ExpireUserDataConfigurationDao userDataConfigurationDao;

	@Autowired
	private AppEventPublisher eventPublisher;

	@Autowired
	private UserEventAppenderBiz userEventAppenderBiz;

	@Value("${app.user.datum.delete.parallelism:1}")
	private int deleteTaskParallelism = 1;

	@Bean
	@ConfigurationProperties(prefix = "app.user.datum.delete")
	public DaoUserDatumDeleteBiz userDatumDeleteBiz() {
		// we don't care about thread-reuse here as delete tasks are infrequent
		SimpleAsyncTaskExecutor taskExecutor = new SimpleAsyncTaskExecutor("UserDatumDelete-");
		if ( deleteTaskParallelism > 0 ) {
			taskExecutor.setConcurrencyLimit(deleteTaskParallelism);
		}

		DaoUserDatumDeleteBiz biz = new DaoUserDatumDeleteBiz(Clock.systemUTC(), userEventAppenderBiz,
				taskExecutor, userNodeDao, datumDao, jobInfoDao);
		biz.setScheduler(taskScheduler);
		biz.setEventPublisher(eventPublisher);
		return biz;
	}

	@Bean
	public DaoUserExpireBiz userExpireBiz() {
		DaoUserExpireBiz biz = new DaoUserExpireBiz(Clock.systemUTC(), userDataConfigurationDao,
				userAuthTokenDao);

		ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
		messageSource.setBasenames(Aggregation.class.getName());
		PrefixedMessageSource prefixedMessageSource = new PrefixedMessageSource();
		prefixedMessageSource.setDelegates(Map.of("aggregation.", messageSource));
		biz.setMessageSource(prefixedMessageSource);

		return biz;
	}

}
