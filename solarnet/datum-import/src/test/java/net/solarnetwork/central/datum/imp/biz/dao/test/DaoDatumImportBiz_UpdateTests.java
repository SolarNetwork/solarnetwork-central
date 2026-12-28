/* ==================================================================
 * DaoDatumImportBiz_UpdateTests.java - 28/12/2026 9:30:00 am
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
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.scheduling.TaskScheduler;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.dao.SecurityTokenDao;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.imp.biz.dao.DaoDatumImportBiz;
import net.solarnetwork.central.datum.imp.dao.DatumImportJobInfoDao;
import net.solarnetwork.central.datum.imp.domain.BasicConfiguration;
import net.solarnetwork.central.datum.imp.domain.BasicInputConfiguration;
import net.solarnetwork.central.datum.imp.domain.DatumImportJobInfo;
import net.solarnetwork.central.datum.imp.domain.DatumImportStatus;
import net.solarnetwork.central.datum.imp.standard.BasicCsvDatumImportInputFormatService;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.central.test.tenant.SecurityContextExtension;
import net.solarnetwork.central.test.tenant.TestActor;
import net.solarnetwork.central.test.tenant.TestTenant;
import net.solarnetwork.central.test.tenant.TestTenants;

/**
 * Test cases for updating jobs with the {@link DaoDatumImportBiz} class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith({ MockitoExtension.class, SecurityContextExtension.class })
public class DaoDatumImportBiz_UpdateTests {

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

	private TestTenant a;
	private DaoDatumImportBiz biz;

	@BeforeEach
	public void setup() {
		a = new TestTenants().a();
		biz = new DaoDatumImportBiz(Clock.systemUTC(), userEventAppenderBiz, scheduler, executor,
				nodeOwnershipDao, securityTokenDao, jobInfoDao, datumDao);
		biz.setInputServices(List.of(new BasicCsvDatumImportInputFormatService()));
	}

	private void updateConfiguration(TestActor actor, String expectedTokenId) {
		// GIVEN
		final var id = new UserUuidPK(a.userId(), UUID.randomUUID());
		final var input = new BasicInputConfiguration(a.userId());
		input.setServiceIdentifier(new BasicCsvDatumImportInputFormatService().getId());
		input.setTimeZoneId("UTC");
		final var config = new BasicConfiguration("Test", true);
		config.setInputConfiguration(input);
		final var info = new DatumImportJobInfo(id, Instant.now());
		info.setConfig(config);
		info.setTokenId(expectedTokenId);
		given(jobInfoDao.get(id)).willReturn(info);

		// WHEN
		actor.become();
		final DatumImportStatus result = biz.updateDatumImportJobConfigurationForUser(a.userId(),
				id.getUuid().toString(), config);

		// THEN
		then(jobInfoDao).should().updateJobConfiguration(id, config, expectedTokenId);
		and.then(result).as("Job returned").isNotNull();
	}

	@Test
	public void updateConfiguration_token() {
		updateConfiguration(a.restrictedTokenActor(), a.restrictedUserToken().tokenId());
	}

	@Test
	public void updateConfiguration_user_noToken() {
		updateConfiguration(a.userActor(), null);
	}

}
