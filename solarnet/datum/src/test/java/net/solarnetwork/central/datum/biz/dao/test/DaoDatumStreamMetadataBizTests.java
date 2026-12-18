/* ==================================================================
 * DaoDatumStreamMetadataBizTests.java - 16/12/2026 5:32:41 pm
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

import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.from;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import net.solarnetwork.central.datum.biz.dao.DaoDatumStreamMetadataBiz;
import net.solarnetwork.central.datum.v2.dao.BasicDatumCriteria;
import net.solarnetwork.central.datum.v2.dao.DatumStreamMetadataDao;
import net.solarnetwork.central.datum.v2.dao.ObjectStreamCriteria;
import net.solarnetwork.central.domain.ObjectDatumStreamMetadataId;
import net.solarnetwork.central.security.SecurityUser;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadata;

/**
 * Test cases for the {@link DaoDatumStreamMetadataBiz} class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoDatumStreamMetadataBizTests {

	private static final Long TEST_USER_ID = 1L;
	private static final Long TEST_LOC_ID = 2L;

	@Mock
	private DatumStreamMetadataDao metaDao;

	@Mock
	private SecurityUser user;

	@Captor
	private ArgumentCaptor<ObjectStreamCriteria> criteriaCaptor;

	private DaoDatumStreamMetadataBiz biz;

	@BeforeEach
	public void setup() {
		biz = new DaoDatumStreamMetadataBiz(metaDao);
	}

	@Test
	public void findMetadata_defaultKind() {
		// GIVEN
		given(user.getUserId()).willReturn(TEST_USER_ID);
		final List<ObjectDatumStreamMetadata> daoResults = List.of();
		given(metaDao.findDatumStreamMetadata(any())).willReturn(daoResults);

		// WHEN
		List<ObjectDatumStreamMetadata> results = biz.findDatumStreamMetadata(user,
				new BasicDatumCriteria());

		// THEN
		// @formatter:off
		then(metaDao).should().findDatumStreamMetadata(criteriaCaptor.capture());
		and.then(criteriaCaptor.getValue())
			.as("Node kind used when no kind given")
			.returns(ObjectDatumKind.Node, from(ObjectStreamCriteria::getObjectKind))
			.as("Query restricted to actor's user")
			.returns(TEST_USER_ID, from(ObjectStreamCriteria::getUserId))
			;
		and.then(results)
			.as("DAO results returned")
			.isSameAs(daoResults)
			;
		// @formatter:on
	}

	@Test
	public void findMetadata_location() {
		// GIVEN
		given(metaDao.findDatumStreamMetadata(any())).willReturn(List.of());

		final BasicDatumCriteria criteria = new BasicDatumCriteria();
		criteria.setObjectKind(ObjectDatumKind.Location);
		criteria.setLocationId(TEST_LOC_ID);

		// WHEN
		biz.findDatumStreamMetadata(user, criteria);

		// THEN
		// @formatter:off
		then(metaDao).should().findDatumStreamMetadata(criteriaCaptor.capture());
		and.then(criteriaCaptor.getValue())
			.as("Location kind preserved")
			.returns(ObjectDatumKind.Location, from(ObjectStreamCriteria::getObjectKind))
			.as("Location ID preserved")
			.returns(TEST_LOC_ID, from(ObjectStreamCriteria::getLocationId))
			.as("Location query not restricted to actor's user")
			.returns(null, from(ObjectStreamCriteria::getUserId))
			;
		// @formatter:on
	}

	@Test
	public void findMetadataIds_location() {
		// GIVEN
		final List<ObjectDatumStreamMetadataId> daoResults = List.of();
		given(metaDao.findDatumStreamMetadataIds(any())).willReturn(daoResults);

		final BasicDatumCriteria criteria = new BasicDatumCriteria();
		criteria.setObjectKind(ObjectDatumKind.Location);
		criteria.setLocationId(TEST_LOC_ID);

		// WHEN
		List<ObjectDatumStreamMetadataId> results = biz.findDatumStreamMetadataIds(user, criteria);

		// THEN
		// @formatter:off
		then(metaDao).should().findDatumStreamMetadataIds(criteriaCaptor.capture());
		and.then(criteriaCaptor.getValue())
			.as("Location kind preserved")
			.returns(ObjectDatumKind.Location, from(ObjectStreamCriteria::getObjectKind))
			.as("Location ID preserved")
			.returns(TEST_LOC_ID, from(ObjectStreamCriteria::getLocationId))
			.as("Location query not restricted to actor's user")
			.returns(null, from(ObjectStreamCriteria::getUserId))
			;
		and.then(results)
			.as("DAO results returned")
			.isSameAs(daoResults)
			;
		// @formatter:on
	}

}
