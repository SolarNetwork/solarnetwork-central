/* ==================================================================
 * DaoQueryBiz_StreamTests.java - 29/12/2026 3:10:00 pm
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

package net.solarnetwork.central.query.biz.dao.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.aop.TransactionalProxies.transactionalProxy;
import static org.assertj.core.api.BDDAssertions.and;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willAnswer;
import static org.springframework.transaction.support.TransactionSynchronizationManager.isActualTransactionActive;
import static org.springframework.transaction.support.TransactionSynchronizationManager.isCurrentTransactionReadOnly;
import java.time.Instant;
import java.time.Period;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.stubbing.Answer;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.domain.StreamDatumFilterCommand;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.datum.v2.dao.DatumStreamMetadataDao;
import net.solarnetwork.central.datum.v2.dao.ReadingDatumDao;
import net.solarnetwork.central.query.biz.dao.DaoQueryBiz;
import net.solarnetwork.dao.StreamDatumFilteredResultsProcessor;
import net.solarnetwork.domain.datum.DatumReadingType;
import net.solarnetwork.domain.datum.ObjectDatumKind;

/**
 * Test cases for the transactions the {@link DaoQueryBiz} streams results in.
 *
 * <p>
 * Outside a transaction the database driver reads all results into memory,
 * before the first one is processed.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoQueryBiz_StreamTests {

	@Mock
	private DatumEntityDao datumDao;

	@Mock
	private DatumStreamMetadataDao metaDao;

	@Mock
	private ReadingDatumDao readingDao;

	@Mock
	private SolarNodeOwnershipDao nodeOwnershipDao;

	@Mock
	private StreamDatumFilteredResultsProcessor processor;

	private List<String> transactions;
	private DaoQueryBiz biz;

	@BeforeEach
	public void setup() {
		transactions = new ArrayList<>(1);
		biz = transactionalProxy(new DaoQueryBiz(datumDao, metaDao, readingDao, nodeOwnershipDao));
	}

	private Answer<Void> recordTransaction() {
		return _ -> {
			transactions.add("active=%s, readOnly=%s".formatted(isActualTransactionActive(),
					isCurrentTransactionReadOnly()));
			return null;
		};
	}

	private static StreamDatumFilterCommand streamFilter() {
		final var filter = new StreamDatumFilterCommand();
		filter.setKind(ObjectDatumKind.Node);
		filter.setNodeId(randomLong());
		filter.setSourceId("test");
		filter.setEndDate(Instant.now().truncatedTo(ChronoUnit.HOURS));
		filter.setStartDate(filter.getEndDate().minus(1, ChronoUnit.HOURS));
		return filter;
	}

	@Test
	public void findFilteredStreamDatum_inTransaction() throws Exception {
		// GIVEN
		willAnswer(recordTransaction()).given(datumDao).findFilteredStream(any(), same(processor), any(),
				any(), any());

		// WHEN
		biz.findFilteredStreamDatum(streamFilter(), processor, null, null, null);

		// THEN
		then(datumDao).should().findFilteredStream(any(), same(processor), isNull(), isNull(), isNull());
		// @formatter:off
		and.then(transactions)
			.as("Datum streamed in a read-only transaction")
			.containsExactly("active=true, readOnly=true")
			;
		// @formatter:on
	}

	@Test
	public void findFilteredStreamReadings_inTransaction() throws Exception {
		// GIVEN
		willAnswer(recordTransaction()).given(readingDao).findFilteredStream(any(), same(processor),
				any(), any(), any());

		// WHEN
		biz.findFilteredStreamReadings(streamFilter(), DatumReadingType.DifferenceWithin,
				Period.ofMonths(1), processor, null, null, null);

		// THEN
		then(readingDao).should().findFilteredStream(any(), same(processor), isNull(), isNull(),
				isNull());
		// @formatter:off
		and.then(transactions)
			.as("Readings streamed in a read-only transaction")
			.containsExactly("active=true, readOnly=true")
			;
		// @formatter:on
	}

}
