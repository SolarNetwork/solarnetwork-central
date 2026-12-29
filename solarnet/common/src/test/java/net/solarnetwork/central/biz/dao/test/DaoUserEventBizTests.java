/* ==================================================================
 * DaoUserEventBizTests.java - 29/12/2026 2:20:00 pm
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

package net.solarnetwork.central.biz.dao.test;

import static net.solarnetwork.central.test.aop.TransactionalProxies.transactionalProxy;
import static org.assertj.core.api.BDDAssertions.and;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willAnswer;
import static org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive;
import static org.springframework.transaction.support.TransactionSynchronizationManager.isCurrentTransactionReadOnly;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import net.solarnetwork.central.biz.dao.DaoUserEventBiz;
import net.solarnetwork.central.common.dao.BasicUserEventFilter;
import net.solarnetwork.central.common.dao.UserEventDao;
import net.solarnetwork.central.domain.UserEvent;
import net.solarnetwork.dao.FilteredResultsProcessor;

/**
 * Test cases for the {@link DaoUserEventBiz} class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoUserEventBizTests {

	@Mock
	private UserEventDao userEventDao;

	@Mock
	private FilteredResultsProcessor<UserEvent> processor;

	/**
	 * Outside a transaction the database driver reads all results into memory,
	 * before the first one is processed.
	 */
	@Test
	public void findFilteredUserEvents_inTransaction() throws Exception {
		// GIVEN
		final var filter = new BasicUserEventFilter();
		final List<String> transactions = new ArrayList<>(1);
		willAnswer(_ -> {
			transactions.add("active=%s, readOnly=%s".formatted(isActualTransactionActive(),
					isCurrentTransactionReadOnly()));
			return null;
		}).given(userEventDao).findFilteredStream(same(filter), same(processor));

		// WHEN
		transactionalProxy(new DaoUserEventBiz(userEventDao)).findFilteredUserEvents(filter, processor);

		// THEN
		then(userEventDao).should().findFilteredStream(same(filter), same(processor));
		// @formatter:off
		and.then(transactions)
			.as("Results streamed in a read-only transaction")
			.containsExactly("active=true, readOnly=true")
			;
		// @formatter:on
	}

}
