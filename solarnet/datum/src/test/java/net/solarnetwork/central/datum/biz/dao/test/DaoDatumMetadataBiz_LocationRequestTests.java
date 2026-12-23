/* ==================================================================
 * DaoDatumMetadataBiz_LocationRequestTests.java - 24/12/2026 9:12:40 am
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

package net.solarnetwork.central.datum.biz.dao.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.catchThrowableOfType;
import static org.assertj.core.api.BDDAssertions.from;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.EnumSource.Mode;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import net.solarnetwork.central.common.dao.LocationRequestCriteria;
import net.solarnetwork.central.common.dao.LocationRequestDao;
import net.solarnetwork.central.datum.biz.dao.DaoDatumMetadataBiz;
import net.solarnetwork.central.datum.v2.dao.DatumStreamMetadataDao;
import net.solarnetwork.central.datum.v2.support.DatumJsonUtils;
import net.solarnetwork.central.domain.LocationRequest;
import net.solarnetwork.central.domain.LocationRequestInfo;
import net.solarnetwork.central.domain.LocationRequestStatus;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.domain.BasicLocation;

/**
 * Test cases for the {@link DaoDatumMetadataBiz} location request methods.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoDatumMetadataBiz_LocationRequestTests {

	@Mock
	private DatumStreamMetadataDao metaDao;

	@Mock
	private LocationRequestDao locationRequestDao;

	@Captor
	private ArgumentCaptor<LocationRequestCriteria> criteriaCaptor;

	private Long userId;
	private Long requestId;

	private DaoDatumMetadataBiz biz;

	@BeforeEach
	public void setup() {
		userId = randomLong();
		requestId = randomLong();
		biz = new DaoDatumMetadataBiz(metaDao, locationRequestDao,
				DatumJsonUtils.DATUM_JSON_OBJECT_MAPPER);
	}

	@Test
	public void getLocationRequest() {
		// GIVEN
		final LocationRequest req = new LocationRequest(requestId, Instant.now());
		given(locationRequestDao.find(eq(requestId), any())).willReturn(List.of(req));

		// WHEN
		final LocationRequest result = biz.getLocationRequest(userId, requestId);

		// THEN
		// @formatter:off
		then(locationRequestDao).should().find(eq(requestId), criteriaCaptor.capture());
		and.then(criteriaCaptor.getValue().getUserIds())
			.as("Search restricted to given user")
			.containsExactly(userId)
			;
		and.then(result)
			.as("Request from DAO returned")
			.isSameAs(req)
			;
		// @formatter:on
	}

	@Test
	public void getLocationRequest_unknown() {
		// GIVEN
		given(locationRequestDao.find(eq(requestId), any())).willReturn(List.of());

		// WHEN
		final AuthorizationException ex = catchThrowableOfType(AuthorizationException.class,
				() -> biz.getLocationRequest(userId, requestId));

		// THEN
		// @formatter:off
		and.then(ex)
			.as("Unknown request refused")
			.isNotNull()
			.returns(Reason.UNKNOWN_OBJECT, from(AuthorizationException::getReason))
			.as("Request ID given in exception")
			.returns(requestId, from(AuthorizationException::getId))
			;
		// @formatter:on
	}

	@Test
	public void updateLocationRequest_unknown() {
		// GIVEN
		given(locationRequestDao.find(eq(requestId), any())).willReturn(List.of());

		final LocationRequestInfo info = new LocationRequestInfo();
		info.setSourceId("weather");
		info.setFeatures(Set.of("weather"));
		info.setLocation(new BasicLocation("Foo", "NZ", null, "Welly", "Welly City", null, null, null,
				null, null, "Pacific/Auckland"));

		// WHEN
		final AuthorizationException ex = catchThrowableOfType(AuthorizationException.class,
				() -> biz.updateLocationRequest(userId, requestId, info));

		// THEN
		// @formatter:off
		and.then(ex)
			.as("Unknown request refused")
			.isNotNull()
			.returns(Reason.UNKNOWN_OBJECT, from(AuthorizationException::getReason))
			;
		then(locationRequestDao).should(never()).save(any());
		// @formatter:on
	}

	@Test
	public void removeLocationRequest() {
		// GIVEN
		given(locationRequestDao.delete(eq(requestId), any())).willReturn(1);

		// WHEN
		biz.removeLocationRequest(userId, requestId);

		// THEN
		// @formatter:off
		then(locationRequestDao).should().delete(eq(requestId), criteriaCaptor.capture());
		and.then(criteriaCaptor.getValue().getUserIds())
			.as("Delete restricted to given user")
			.containsExactly(userId)
			;
		and.then(criteriaCaptor.getValue().getRequestStatuses())
			.as("Delete restricted to submitted requests")
			.containsExactly(LocationRequestStatus.Submitted)
			;
		// @formatter:on
	}

	@ParameterizedTest
	@EnumSource(value = LocationRequestStatus.class, names = "Submitted", mode = Mode.EXCLUDE)
	public void removeLocationRequest_processed(LocationRequestStatus status) {
		// GIVEN
		given(locationRequestDao.delete(eq(requestId), any())).willReturn(0);

		final LocationRequest req = new LocationRequest(requestId, Instant.now());
		req.setStatus(status);
		given(locationRequestDao.find(eq(requestId), any())).willReturn(List.of(req));

		// WHEN
		final DataIntegrityViolationException ex = catchThrowableOfType(
				DataIntegrityViolationException.class,
				() -> biz.removeLocationRequest(userId, requestId));

		// THEN
		// @formatter:off
		and.then(ex)
			.as("Delete of processed request refused")
			.isNotNull()
			.hasMessageContaining("Submitted")
			;
		// @formatter:on
	}

	@Test
	public void removeLocationRequest_unknown() {
		// GIVEN
		given(locationRequestDao.delete(eq(requestId), any())).willReturn(0);
		given(locationRequestDao.find(eq(requestId), any())).willReturn(List.of());

		// WHEN
		final AuthorizationException ex = catchThrowableOfType(AuthorizationException.class,
				() -> biz.removeLocationRequest(userId, requestId));

		// THEN
		// @formatter:off
		and.then(ex)
			.as("Unknown request refused")
			.isNotNull()
			.returns(Reason.UNKNOWN_OBJECT, from(AuthorizationException::getReason))
			.as("Request ID given in exception")
			.returns(requestId, from(AuthorizationException::getId))
			;
		// @formatter:on
	}

}
