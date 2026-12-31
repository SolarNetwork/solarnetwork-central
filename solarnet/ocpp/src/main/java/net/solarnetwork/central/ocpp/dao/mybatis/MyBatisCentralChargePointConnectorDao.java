/* ==================================================================
 * MyBatisCentralChargePointConnectorDao.java - 26/02/2020 8:43:16 am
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

package net.solarnetwork.central.ocpp.dao.mybatis;

import static java.util.Collections.singletonMap;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.util.Collection;
import org.springframework.dao.DataRetrievalFailureException;
import net.solarnetwork.central.dao.mybatis.support.BaseMyBatisGenericDaoSupport;
import net.solarnetwork.central.ocpp.dao.BasicOcppCriteria;
import net.solarnetwork.central.ocpp.dao.CentralChargePointConnectorDao;
import net.solarnetwork.central.ocpp.domain.CentralChargePointConnector;
import net.solarnetwork.ocpp.domain.ChargePointConnector;
import net.solarnetwork.ocpp.domain.ChargePointConnectorKey;
import net.solarnetwork.ocpp.domain.ChargePointStatus;
import net.solarnetwork.ocpp.domain.StatusNotification;

/**
 * MyBatis implementation of {@link CentralChargePointConnectorDao}.
 *
 * @author matt
 * @version 1.3
 */
public class MyBatisCentralChargePointConnectorDao
		extends BaseMyBatisGenericDaoSupport<ChargePointConnector, ChargePointConnectorKey>
		implements CentralChargePointConnectorDao {

	/** Query name enumeration. */
	public enum QueryName {

		/** Delete a connector for a given user ID and ID. */
		DeleteForUserAndId("delete-CentralChargePointConnector-for-user-and-id"),

		/** Update just the status of charge point connectors. */
		UpdateStatus("update-CentralChargePointConnector-status");

		private final String queryName;

		QueryName(String queryName) {
			this.queryName = queryName;
		}

		/**
		 * Get the query name.
		 *
		 * @return the query name
		 */
		public String getQueryName() {
			return queryName;
		}
	}

	/**
	 * Constructor.
	 */
	public MyBatisCentralChargePointConnectorDao() {
		super(CentralChargePointConnector.class, ChargePointConnectorKey.class);
	}

	@Override
	public ChargePointConnectorKey saveStatusInfo(long chargePointId, StatusNotification info) {
		CentralChargePointConnector cpc = new CentralChargePointConnector(
				new ChargePointConnectorKey(chargePointId, info.getEvseId(), info.getConnectorId()));
		cpc.setInfo(info);
		return save(cpc);
	}

	@Override
	public int updateChargePointStatus(long chargePointId, int connectorId, ChargePointStatus status) {
		return updateChargePointStatus(chargePointId, 0, connectorId, status);
	}

	@Override
	public int updateChargePointStatus(long chargePointId, int evseId, int connectorId,
			ChargePointStatus status) {
		CentralChargePointConnector filter = new CentralChargePointConnector(
				new ChargePointConnectorKey(chargePointId, evseId, connectorId));
		filter.setInfo(StatusNotification.builder().withEvseId(evseId).withConnectorId(connectorId)
				.withStatus(status).build());
		return getSqlSession().update(QueryName.UpdateStatus.getQueryName(), filter);
	}

	@Override
	public Collection<ChargePointConnector> findByChargePointId(long chargePointId) {
		final var filter = new BasicOcppCriteria();
		filter.setChargePointId(chargePointId);
		return selectList(getQueryForAll(), singletonMap(FILTER_PROPERTY, filter), null, null);
	}

	@Override
	public Collection<CentralChargePointConnector> findAllForOwner(Long userId) {
		final var filter = new BasicOcppCriteria();
		filter.setUserId(requireNonNullArgument(userId, "userId"));
		return selectList(getQueryForAll(), singletonMap(FILTER_PROPERTY, filter), null, null);
	}

	@Override
	public Collection<CentralChargePointConnector> findByChargePointId(Long userId, long chargePointId) {
		final var filter = new BasicOcppCriteria();
		filter.setUserId(requireNonNullArgument(userId, "userId"));
		filter.setChargePointId(chargePointId);
		return selectList(getQueryForAll(), singletonMap(FILTER_PROPERTY, filter), null, null);
	}

	@Override
	public CentralChargePointConnector get(Long userId, ChargePointConnectorKey id) {
		final var filter = new BasicOcppCriteria();
		filter.setUserId(requireNonNullArgument(userId, "userId"));
		filter.setChargePointId(id.getChargePointId());
		filter.setEvseId(id.getEvseId());
		filter.setConnectorId(id.getConnectorId());
		CentralChargePointConnector result = selectFirst(getQueryForAll(),
				singletonMap(FILTER_PROPERTY, filter));
		if ( result == null ) {
			throw new DataRetrievalFailureException("Entity not found.");
		}
		return result;
	}

	@Override
	public void delete(Long userId, ChargePointConnectorKey id) {
		int count = getLastUpdateCount(
				getSqlSession().delete(QueryName.DeleteForUserAndId.getQueryName(),
						new CentralChargePointConnector(id, userId)));
		if ( count < 1 ) {
			throw new DataRetrievalFailureException("Entity not found.");
		}
	}

}
