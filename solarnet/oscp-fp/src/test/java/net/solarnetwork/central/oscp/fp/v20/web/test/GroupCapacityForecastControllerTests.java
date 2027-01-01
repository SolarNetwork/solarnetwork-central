/* ==================================================================
 * GroupCapacityForecastControllerTests.java - 1/01/2027 9:30:00 pm
 *
 * Copyright 2027 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.oscp.fp.v20.web.test;

import static java.time.Instant.now;
import static net.solarnetwork.central.oscp.fp.test.FlexibilityProviderTestUtils.newCapacityOptimizer;
import static net.solarnetwork.central.oscp.fp.test.FlexibilityProviderTestUtils.newCapacityProvider;
import static net.solarnetwork.central.oscp.fp.test.FlexibilityProviderTestUtils.saveUserAndFlexibilityProviderAuthIdForCurrentActor;
import static net.solarnetwork.central.oscp.web.OscpWebUtils.REQUEST_ID_HEADER;
import static net.solarnetwork.central.oscp.web.OscpWebUtils.UrlPaths_20.ADJUST_GROUP_CAPACITY_FORECAST_URL_PATH;
import static net.solarnetwork.central.oscp.web.OscpWebUtils.UrlPaths_20.UPDATE_GROUP_CAPACITY_FORECAST_URL_PATH;
import static net.solarnetwork.central.oscp.web.OscpWebUtils.UrlPaths_20.fpUrlPath;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.oscp.dao.CapacityGroupConfigurationDao;
import net.solarnetwork.central.oscp.dao.CapacityOptimizerConfigurationDao;
import net.solarnetwork.central.oscp.dao.CapacityProviderConfigurationDao;
import net.solarnetwork.central.oscp.domain.CapacityForecast;
import net.solarnetwork.central.oscp.domain.CapacityGroupConfiguration;
import net.solarnetwork.central.oscp.domain.ForecastType;
import net.solarnetwork.central.oscp.domain.MeasurementPeriod;
import net.solarnetwork.central.oscp.domain.MeasurementUnit;
import net.solarnetwork.central.oscp.domain.Phase;
import net.solarnetwork.central.oscp.domain.TimeBlockAmount;
import net.solarnetwork.central.oscp.fp.test.WithMockAuthenticatedToken;
import net.solarnetwork.central.oscp.fp.v20.web.AdjustGroupCapacityForecastController;
import net.solarnetwork.central.oscp.fp.v20.web.UpdateGroupCapacityForecastController;
import net.solarnetwork.central.oscp.security.OscpSecurityUtils;
import tools.jackson.databind.ObjectMapper;

/**
 * Test cases for the {@link UpdateGroupCapacityForecastController} and
 * {@link AdjustGroupCapacityForecastController} classes.
 *
 * @author matt
 * @version 1.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Rollback
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("logging-user-event-appender")
public class GroupCapacityForecastControllerTests {

	@Autowired
	private MockMvc mvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private CapacityProviderConfigurationDao capacityProviderDao;

	@Autowired
	private CapacityOptimizerConfigurationDao capacityOptimizerDao;

	@Autowired
	private CapacityGroupConfigurationDao capacityGroupDao;

	/**
	 * Save a group that is not enabled, for the current actor.
	 *
	 * @return the identifier of the group
	 */
	private String saveGroupNotEnabled(boolean provider) {
		final Long actorId = OscpSecurityUtils.authRoleInfo().id().getEntityId();
		final UserLongCompositePK fpId = saveUserAndFlexibilityProviderAuthIdForCurrentActor(
				jdbcTemplate);
		final Long userId = fpId.getUserId();
		final Long providerId = (provider ? actorId : randomLong());
		final Long optimizerId = (provider ? randomLong() : actorId);
		capacityProviderDao.create(userId,
				newCapacityProvider(userId, providerId, fpId.getEntityId(), now()));
		capacityOptimizerDao.create(userId,
				newCapacityOptimizer(userId, optimizerId, fpId.getEntityId(), now()));
		final var group = new CapacityGroupConfiguration(
				UserLongCompositePK.unassignedEntityIdKey(userId), now(), "Group", randomString(),
				providerId, optimizerId, MeasurementPeriod.TenMinute, MeasurementPeriod.TenMinute);
		group.setEnabled(false);
		capacityGroupDao.create(userId, group);
		return group.getIdentifier();
	}

	private static CapacityForecast forecast() {
		final Instant start = Instant.parse("2027-01-01T00:00:00Z");
		return new CapacityForecast(ForecastType.Consumption, List.of(new TimeBlockAmount(start,
				start.plusSeconds(3600), Phase.All, BigDecimal.ONE, MeasurementUnit.kW)));
	}

	private void thenForbidden(String path, Object input) throws Exception {
		// @formatter:off
		mvc.perform(post(fpUrlPath(path))
				.header(REQUEST_ID_HEADER, randomString())
				.accept(MediaType.APPLICATION_JSON)
				.contentType(MediaType.APPLICATION_JSON)
				.content(objectMapper.writeValueAsString(input))
				)
			.andExpect(status().isForbidden())
			;
		// @formatter:on
	}

	@Test
	@WithMockAuthenticatedToken(role = "cp")
	public void update_groupNotEnabled() throws Exception {
		// GIVEN
		final String groupIdentifier = saveGroupNotEnabled(true);

		// THEN
		thenForbidden(UPDATE_GROUP_CAPACITY_FORECAST_URL_PATH,
				forecast().toOscp20UpdateGroupCapacityValue(groupIdentifier));
	}

	@Test
	@WithMockAuthenticatedToken(role = "co")
	public void adjust_groupNotEnabled() throws Exception {
		// GIVEN
		final String groupIdentifier = saveGroupNotEnabled(false);

		// THEN
		thenForbidden(ADJUST_GROUP_CAPACITY_FORECAST_URL_PATH,
				forecast().toOscp20AdjustGroupCapacityValue(groupIdentifier));
	}

}
