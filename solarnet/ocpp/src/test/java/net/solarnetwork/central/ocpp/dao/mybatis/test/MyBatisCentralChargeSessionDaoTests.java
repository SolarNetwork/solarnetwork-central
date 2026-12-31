/* ==================================================================
 * MyBatisCentralChargeSessionDaoTests.java - 26/02/2020 12:09:29 pm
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

package net.solarnetwork.central.ocpp.dao.mybatis.test;

import static java.lang.Integer.parseInt;
import static java.util.stream.StreamSupport.stream;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenObject;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThan;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import net.solarnetwork.central.ocpp.dao.BasicOcppCriteria;
import net.solarnetwork.central.ocpp.dao.mybatis.MyBatisCentralChargePointDao;
import net.solarnetwork.central.ocpp.dao.mybatis.MyBatisCentralChargeSessionDao;
import net.solarnetwork.central.ocpp.domain.CentralChargePoint;
import net.solarnetwork.central.ocpp.domain.CentralChargeSession;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.ocpp.domain.ChargePoint;
import net.solarnetwork.ocpp.domain.ChargePointInfo;
import net.solarnetwork.ocpp.domain.ChargeSession;
import net.solarnetwork.ocpp.domain.ChargeSessionEndReason;
import net.solarnetwork.ocpp.domain.Location;
import net.solarnetwork.ocpp.domain.Measurand;
import net.solarnetwork.ocpp.domain.ReadingContext;
import net.solarnetwork.ocpp.domain.RegistrationStatus;
import net.solarnetwork.ocpp.domain.SampledValue;
import net.solarnetwork.ocpp.domain.UnitOfMeasure;

/**
 * Test cases for the {@link MyBatisCentralChargeSessionDao} class.
 * 
 * @author matt
 * @version 2.5
 */
public class MyBatisCentralChargeSessionDaoTests extends AbstractMyBatisDaoTestSupport {

	private MyBatisCentralChargePointDao chargePointDao;
	private MyBatisCentralChargeSessionDao dao;

	private Long userId;
	private Long nodeId;
	private CentralChargeSession last;

	@BeforeEach
	public void setUp() throws Exception {
		chargePointDao = new MyBatisCentralChargePointDao();
		chargePointDao.setSqlSessionTemplate(getSqlSessionTemplate());

		dao = new MyBatisCentralChargeSessionDao();
		dao.setSqlSessionTemplate(getSqlSessionTemplate());
		last = null;
		UUID uuid = UUID.randomUUID();
		userId = uuid.getMostSignificantBits();
		nodeId = uuid.getLeastSignificantBits();
		setupTestUser(userId);
		setupTestLocation();
		setupTestNode(nodeId);
		setupTestUserNode(userId, nodeId);
	}

	private CentralChargePoint createAndSaveTestChargePoint(String vendor, String model) {
		CentralChargePoint cp = createTestChargePoint(vendor, model);
		return (CentralChargePoint) chargePointDao.get(chargePointDao.save(cp));
	}

	private CentralChargePoint createTestChargePoint(String vendor, String model) {
		ChargePointInfo info = new ChargePointInfo(UUID.randomUUID().toString());
		info.setChargePointVendor(vendor);
		info.setChargePointModel(model);
		CentralChargePoint cp = new CentralChargePoint(null, userId, nodeId,
				Instant.ofEpochMilli(System.currentTimeMillis()), info);
		cp.setEnabled(true);
		cp.setRegistrationStatus(RegistrationStatus.Accepted);
		cp.setConnectorCount(2);
		return cp;
	}

	private CentralChargeSession createTestChargeSession(long chargePointId) {
		// a transaction ID is generated for an empty one
		return createTestChargeSession(chargePointId, "");
	}

	private CentralChargeSession createTestChargeSession(long chargePointId, String transactionId) {
		return new CentralChargeSession(UUID.randomUUID(),
				Instant.ofEpochMilli(System.currentTimeMillis()),
				UUID.randomUUID().toString().substring(0, 20), chargePointId, 0, 1, transactionId);
	}

	@Test
	public void insert() {
		// given
		ChargePoint cp = createAndSaveTestChargePoint("foo", "bar");

		// when
		CentralChargeSession sess = createTestChargeSession(cp.getId());
		UUID pk = dao.save(sess);

		// then
		assertThat("PK preserved", pk, equalTo(sess.getId()));
		last = sess;
	}

	/**
	 * OCPP 2 chargers create the transaction IDs, which can be any text.
	 */
	@ParameterizedTest
	@ValueSource(strings = { "1", "0", "-1", "abc", "3f1c0a52-6b1e-4a55-9d53-0c1a7f3e9b10" })
	public void transactionId(String transactionId) {
		// GIVEN
		final ChargePoint cp = createAndSaveTestChargePoint("foo", "bar");
		final var session = createTestChargeSession(cp.getId(), transactionId);
		final var otherSession = createTestChargeSession(cp.getId(), "other");

		// WHEN
		dao.save(session);
		dao.save(otherSession);

		// THEN
		final var filter = new BasicOcppCriteria();
		filter.setUserId(userId);
		filter.setTransactionId(transactionId);

		// @formatter:off
		then(dao.get(session.getId()))
			.as("Transaction ID saved as given")
			.returns(transactionId, from(ChargeSession::getTransactionId))
			;
		then(dao.getIncompleteChargeSessionForTransaction(cp.getId(), transactionId))
			.as("Session found by its transaction ID")
			.returns(session.getId(), from(ChargeSession::getId))
			;
		then(dao.findFiltered(filter))
			.as("Session returned for its transaction ID only")
			.extracting(ChargeSession::getId)
			.containsExactly(session.getId())
			;
		// @formatter:on
	}

	@Test
	public void getByPK() {
		insert();
		ChargeSession entity = dao.get(last.getId());

		assertThat("ID", entity.getId(), equalTo(last.getId()));
		assertThat("Created", entity.getCreated(), equalTo(last.getCreated()));
		assertThat("Auth ID", entity.getAuthId(), equalTo(last.getAuthId()));
		assertThat("Conn ID", entity.getConnectorId(), equalTo(last.getConnectorId()));
		assertThat("Transaction ID generated", parseInt(entity.getTransactionId()), greaterThan(0));
	}

	@Test
	public void getByUserAndId() {
		insert();
		ChargeSession entity = dao.get(last.getId(), userId);

		assertThat("ID", entity.getId(), equalTo(last.getId()));
		assertThat("Created", entity.getCreated(), equalTo(last.getCreated()));
		assertThat("Auth ID", entity.getAuthId(), equalTo(last.getAuthId()));
		assertThat("Conn ID", entity.getConnectorId(), equalTo(last.getConnectorId()));
		assertThat("Transaction ID generated", parseInt(entity.getTransactionId()), greaterThan(0));
	}

	@Test
	public void getByUserAndId_userIdNoMatch() {
		insert();
		ChargeSession entity = dao.get(last.getId(), -1L);

		assertThat("Entity not found for mis-matched userId", entity, nullValue());
	}

	@Test
	public void update() {
		insert();
		ChargeSession sess = dao.get(last.getId());
		sess.setEnded(last.getCreated().plus(1, ChronoUnit.HOURS));
		sess.setEndReason(ChargeSessionEndReason.Local);
		sess.setEndAuthId(last.getAuthId());
		sess.setPosted(last.getCreated().plus(2, ChronoUnit.HOURS));
		UUID pk = dao.save(sess);
		assertThat("PK unchanged", pk, equalTo(sess.getId()));

		ChargeSession entity = dao.get(pk);
		assertThat("Ended updated", entity.getEnded(), equalTo(sess.getEnded()));
		assertThat("Posted updated", entity.getPosted(), equalTo(sess.getPosted()));
	}

	@Test
	public void findIncomplete_tx_none() {
		ChargeSession sess = dao.getIncompleteChargeSessionForTransaction(1L, "1");
		assertThat("No incomplete session found", sess, nullValue());
	}

	@Test
	public void findIncomplete_tx_noMatchingId() {
		insert();
		ChargeSession sess = dao.getIncompleteChargeSessionForTransaction(last.getChargePointId() - 1,
				"1");
		assertThat("No incomplete session found", sess, nullValue());
	}

	@Test
	public void findIncomplete_tx_noMatchingTxId() {
		insert();
		ChargeSession sess = dao.getIncompleteChargeSessionForTransaction(last.getChargePointId(),
				"123");
		assertThat("No incomplete session found", sess, nullValue());
	}

	@Test
	public void findIncomplete_tx_onlyComplete() {
		insert();

		ChargeSession s = dao.get(last.getId());
		s.setEnded(Instant.ofEpochMilli(System.currentTimeMillis()));
		dao.save(s);

		ChargeSession sess = dao.getIncompleteChargeSessionForTransaction(s.getChargePointId(),
				s.getTransactionId());
		assertThat("No incomplete session found", sess, nullValue());
	}

	@Test
	public void findIncomplete_tx() {
		insert();

		ChargeSession s = dao.get(last.getId());

		ChargeSession sess = dao.getIncompleteChargeSessionForTransaction(s.getChargePointId(),
				s.getTransactionId());
		assertThat("Incomplete session found", sess, equalTo(last));
	}

	/**
	 * Some chargers send {@code -1} outside of a transaction, and an OCPP 2 one
	 * could send an empty ID: these must not match the sessions of others.
	 */
	@ParameterizedTest
	@ValueSource(strings = { "-1", "0", "" })
	public void findIncomplete_tx_noWildcard(String transactionId) {
		// GIVEN
		insert();

		// WHEN
		final ChargeSession result = dao
				.getIncompleteChargeSessionForTransaction(last.getChargePointId(), transactionId);

		// THEN
		// @formatter:off
		then(result)
			.as("No session returned for a transaction ID that does not exist")
			.isNull()
			;
		// @formatter:on
	}

	@Test
	public void findIncomplete_conn() {
		insert();

		ChargeSession sess = dao.getIncompleteChargeSessionForConnector(last.getChargePointId(),
				last.getEvseId(), last.getConnectorId());
		assertThat("Incomplete session found", sess, equalTo(last));
	}

	@Test
	public void findIncompletes_conn() {
		insert();

		Collection<ChargeSession> sess = dao.getIncompleteChargeSessionsForConnector(
				last.getChargePointId(), last.getEvseId(), last.getConnectorId());
		assertThat("Incomplete session found", sess, contains(last));
	}

	@Test
	public void findIncomplete_chargePoint_onlyChargePoint() {
		insert();

		// add another for different charge point
		ChargePoint cp2 = createTestChargePoint("vendor 2", "model 2");
		cp2 = chargePointDao.get(chargePointDao.save(cp2));
		ChargeSession s = dao.get(last.getId());
		ChargeSession two = new CentralChargeSession(UUID.randomUUID(),
				Instant.ofEpochMilli(System.currentTimeMillis()), s.getAuthId(), cp2.getId(), 0,
				s.getConnectorId() + 1, s.getTransactionId() + 1);
		dao.save(two);

		Collection<ChargeSession> sess = dao
				.getIncompleteChargeSessionsForChargePoint(s.getChargePointId());
		assertThat("Incomplete session found", sess, contains(s));
	}

	@Test
	public void findIncomplete_chargePoint_onlyComplete() {
		insert();

		// add another for same charge point, but complete
		ChargeSession s = dao.get(last.getId());
		ChargeSession two = new CentralChargeSession(UUID.randomUUID(),
				Instant.ofEpochMilli(System.currentTimeMillis()), s.getAuthId(), s.getChargePointId(), 0,
				s.getConnectorId() + 1, s.getTransactionId() + 1);
		two.setEnded(Instant.ofEpochMilli(System.currentTimeMillis()));
		dao.save(two);

		Collection<ChargeSession> sess = dao
				.getIncompleteChargeSessionsForChargePoint(s.getChargePointId());
		assertThat("Incomplete session found", sess, contains(s));
	}

	@Test
	public void findIncomplete_chargePoint() {
		insert();

		// add another for same charge point, also incomplete
		ChargeSession s = dao.get(last.getId());
		ChargeSession two = new CentralChargeSession(UUID.randomUUID(), s.getCreated().plusSeconds(1),
				s.getAuthId(), s.getChargePointId(), s.getEvseId(), s.getConnectorId() + 1,
				String.valueOf(parseInt(s.getTransactionId()) + 1));
		dao.save(two);

		Collection<ChargeSession> sess = dao
				.getIncompleteChargeSessionsForChargePoint(s.getChargePointId());
		assertThat("Incomplete session found", sess, contains(s, two));
	}

	@Test
	public void findIncomplete_user_chargePoint() {
		insert();

		// add another for same charge point, also incomplete
		ChargeSession s = dao.get(last.getId());
		ChargeSession two = new CentralChargeSession(UUID.randomUUID(), s.getCreated().plusSeconds(1),
				s.getAuthId(), s.getChargePointId(), s.getEvseId(), s.getConnectorId() + 1,
				String.valueOf(parseInt(s.getTransactionId()) + 1));
		dao.save(two);

		Collection<ChargeSession> sess = dao.getIncompleteChargeSessionsForUserForChargePoint(userId,
				s.getChargePointId());
		assertThat("Incomplete sessions found", sess, contains(s, two));
	}

	@Test
	public void findIncomplete_user_chargePoint_userNoMatch() {
		insert();

		// add another for same charge point, also incomplete
		ChargeSession s = dao.get(last.getId());
		ChargeSession two = new CentralChargeSession(UUID.randomUUID(), s.getCreated().plusSeconds(1),
				s.getAuthId(), s.getChargePointId(), s.getEvseId(), s.getConnectorId() + 1,
				String.valueOf(parseInt(s.getTransactionId()) + 1));
		dao.save(two);

		Collection<ChargeSession> sess = dao.getIncompleteChargeSessionsForUserForChargePoint(-1L,
				s.getChargePointId());
		assertThat("No incomplete sessions found because user mis-match", sess, hasSize(0));
	}

	private List<SampledValue> createTestReadings() {
		// @formatter:off
		SampledValue v1 = SampledValue.builder().withSessionId(last.getId())
				.withTimestamp(Instant.ofEpochMilli(System.currentTimeMillis()).minusSeconds(60))
				.withContext(ReadingContext.TransactionBegin)
				.withLocation(Location.Outlet)
				.withMeasurand(Measurand.EnergyActiveImportRegister)
				.withUnit(UnitOfMeasure.Wh)
				.withValue("1234")
				.build();
		SampledValue v2 = SampledValue.builder().withSessionId(last.getId())
				.withTimestamp(Instant.ofEpochMilli(System.currentTimeMillis()))
				.withContext(ReadingContext.TransactionEnd)
				.withLocation(Location.Outlet)
				.withMeasurand(Measurand.EnergyActiveImportRegister)
				.withUnit(UnitOfMeasure.Wh)
				.withValue("4321")
				.build();
		// @formatter:on
		return Arrays.asList(v1, v2);
	}

	@Test
	public void addReadings() {
		insert();
		dao.addReadings(createTestReadings());
		assertThat("Readings persisted", jdbcTemplate.queryForObject(
				"select count(*) from solarev.ocpp_charge_sess_reading", Integer.class), equalTo(2));
	}

	@Test
	public void findReadings() {
		insert();
		List<SampledValue> expected = createTestReadings();
		dao.addReadings(expected);

		List<SampledValue> results = dao.findReadingsForSession(last.getId());
		assertThat("Readings found", results, equalTo(expected));
	}

	@Test
	public void findReadings_none() {
		insert();

		List<SampledValue> results = dao.findReadingsForSession(last.getId());
		assertThat("Readings found", results, hasSize(0));
	}

	@Test
	public void deletePosted() {
		insert();

		ChargeSession s = dao.get(last.getId());
		s.setPosted(Instant.ofEpochMilli(System.currentTimeMillis()));
		dao.save(s);

		int result = lastUpdateCount(dao.deletePostedChargeSessions(s.getPosted().plusSeconds(1)));
		assertThat("Deleted posted", result, equalTo(1));
		assertThat("Table empty", jdbcTemplate.queryForObject(
				"select count(*) from solarev.ocpp_charge_sess", Integer.class), equalTo(0));
	}

	@Test
	public void deletePosted_onlyOlder() {
		insert();

		ChargeSession s = dao.get(last.getId());
		s.setPosted(Instant.ofEpochMilli(System.currentTimeMillis()));
		dao.save(s);

		ChargeSession two = new CentralChargeSession(UUID.randomUUID(), s.getCreated(), s.getAuthId(),
				s.getChargePointId(), s.getEvseId(), s.getConnectorId() + 1,
				String.valueOf(parseInt(s.getTransactionId()) + 1));
		two.setPosted(s.getPosted().minusSeconds(1));
		dao.save(two);

		int result = lastUpdateCount(dao.deletePostedChargeSessions(s.getPosted()));
		assertThat("Deleted posted", result, equalTo(1));
		assertThat("Remaining sessions", dao.getAll(null), contains(s));
	}

	@Test
	public void deletePosted_noIncomplete() {
		insert();

		ChargeSession s = dao.get(last.getId());
		dao.save(s);

		ChargeSession two = new CentralChargeSession(UUID.randomUUID(), s.getCreated(), s.getAuthId(),
				s.getChargePointId(), s.getEvseId(), s.getConnectorId() + 1,
				String.valueOf(parseInt(s.getTransactionId()) + 1));
		dao.save(two);

		getSqlSessionTemplate().flushStatements();

		int result = lastUpdateCount(dao.deletePostedChargeSessions(
				Instant.ofEpochMilli(System.currentTimeMillis()).plusSeconds(1)));
		assertThat("Deleted posted", result, equalTo(0));
		assertThat("Remaining sessions", dao.getAll(null), contains(s, two));
	}

	@Test
	public void findFiltered_sessionId() {
		// GIVEN
		ChargePoint cp = createAndSaveTestChargePoint("foo", "bar");

		final int sessionCount = 3;
		final Instant start = Instant.now().truncatedTo(ChronoUnit.MINUTES);
		final List<ChargeSession> sessions = new ArrayList<>(sessionCount);
		for ( int i = 0; i < sessionCount; i++ ) {
			CentralChargeSession sess = new CentralChargeSession(UUID.randomUUID(), start.plusSeconds(i),
					UUID.randomUUID().toString().substring(0, 20), cp.getId(), 0, 1, "");
			sessions.add(dao.get(dao.save(sess)));
		}

		// WHEN
		BasicOcppCriteria filter = new BasicOcppCriteria();
		filter.setUserId(userId);
		filter.setChargeSessionIds(new UUID[] { sessions.get(0).getId(), sessions.get(1).getId() });
		FilterResults<ChargeSession, UUID> results = dao.findFiltered(filter);

		// THEN
		assertThat("Results returned", results, is(notNullValue()));

		ChargeSession[] expected = new ChargeSession[] { sessions.get(0), sessions.get(1) };
		assertThat("Results", stream(results.spliterator(), false).toList(), contains(expected));
	}

	@Test
	public void findFiltered_active() {
		// GIVEN
		ChargePoint cp = createAndSaveTestChargePoint("foo", "bar");

		final int sessionCount = 3;
		final Instant start = Instant.now().truncatedTo(ChronoUnit.MINUTES);
		final List<ChargeSession> sessions = new ArrayList<>(sessionCount);
		for ( int i = 0; i < sessionCount; i++ ) {
			CentralChargeSession sess = new CentralChargeSession(UUID.randomUUID(), start.plusSeconds(i),
					UUID.randomUUID().toString().substring(0, 20), cp.getId(), 0, 1,
					String.valueOf(i + 1));
			if ( i >= 2 ) {
				sess.setEnded(Instant.now());
			}
			sessions.add(dao.get(dao.save(sess)));
		}

		// WHEN
		BasicOcppCriteria filter = new BasicOcppCriteria();
		filter.setUserId(userId);
		filter.setActive(true);
		FilterResults<ChargeSession, UUID> results = dao.findFiltered(filter);

		// THEN
		assertThat("Results returned", results, is(notNullValue()));

		ChargeSession[] expected = new ChargeSession[] { sessions.get(0), sessions.get(1) };
		assertThat("Results", stream(results.spliterator(), false).toList(), contains(expected));
	}

	@Test
	public void findFiltered_inactive() {
		// GIVEN
		ChargePoint cp = createAndSaveTestChargePoint("foo", "bar");

		final int sessionCount = 3;
		final Instant start = Instant.now().truncatedTo(ChronoUnit.MINUTES);
		final List<ChargeSession> sessions = new ArrayList<>(sessionCount);
		for ( int i = 0; i < sessionCount; i++ ) {
			CentralChargeSession sess = new CentralChargeSession(UUID.randomUUID(), start.plusSeconds(i),
					UUID.randomUUID().toString().substring(0, 20), cp.getId(), 0, 1,
					String.valueOf(i + 1));
			if ( i >= 2 ) {
				sess.setEnded(Instant.now());
			}
			sessions.add(dao.get(dao.save(sess)));
		}

		// WHEN
		BasicOcppCriteria filter = new BasicOcppCriteria();
		filter.setUserId(userId);
		filter.setActive(false);
		FilterResults<ChargeSession, UUID> results = dao.findFiltered(filter);

		// THEN
		assertThat("Results returned", results, is(notNullValue()));

		ChargeSession[] expected = new ChargeSession[] { sessions.get(2) };
		assertThat("Results", stream(results.spliterator(), false).toList(), contains(expected));
	}

	@Test
	public void findFiltered_transactionId() {
		// GIVEN
		ChargePoint cp = createAndSaveTestChargePoint("foo", "bar");

		final int sessionCount = 3;
		final Instant start = Instant.now().truncatedTo(ChronoUnit.MINUTES);
		final List<ChargeSession> sessions = new ArrayList<>(sessionCount);
		for ( int i = 0; i < sessionCount; i++ ) {
			CentralChargeSession sess = new CentralChargeSession(UUID.randomUUID(), start.plusSeconds(i),
					UUID.randomUUID().toString().substring(0, 20), cp.getId(), 0, 1,
					String.valueOf(i + 1));
			sessions.add(dao.get(dao.save(sess)));
		}

		// WHEN
		BasicOcppCriteria filter = new BasicOcppCriteria();
		filter.setUserId(userId);
		filter.setTransactionIds(
				new String[] { sessions.get(0).getTransactionId(), sessions.get(1).getTransactionId() });
		FilterResults<ChargeSession, UUID> results = dao.findFiltered(filter);

		// THEN
		assertThat("Results returned", results, is(notNullValue()));

		ChargeSession[] expected = new ChargeSession[] { sessions.get(0), sessions.get(1) };
		assertThat("Results", stream(results.spliterator(), false).toList(), contains(expected));
	}

	@Test
	public void findFiltered_chargePointIdentifier() {
		// GIVEN
		final List<ChargePoint> cps = new ArrayList<>();
		cps.add(createAndSaveTestChargePoint("foo", "bar"));
		cps.add(createAndSaveTestChargePoint("bim", "bam"));
		cps.add(createAndSaveTestChargePoint("zig", "zag"));

		final int sessionCount = 3;
		final Instant start = Instant.now().truncatedTo(ChronoUnit.MINUTES);
		final List<ChargeSession> sessions = new ArrayList<>(sessionCount);
		for ( int i = 0; i < sessionCount; i++ ) {
			CentralChargeSession sess = new CentralChargeSession(UUID.randomUUID(), start.plusSeconds(i),
					UUID.randomUUID().toString().substring(0, 20), cps.get(i).getId(), 0, 1,
					String.valueOf(i + 1));
			sessions.add(dao.get(dao.save(sess)));
		}

		// WHEN
		BasicOcppCriteria filter = new BasicOcppCriteria();
		filter.setUserId(userId);
		filter.setIdentifiers(
				new String[] { cps.get(0).getInfo().getId(), cps.get(1).getInfo().getId() });
		FilterResults<ChargeSession, UUID> results = dao.findFiltered(filter);

		// THEN
		assertThat("Results returned", results, is(notNullValue()));

		ChargeSession[] expected = new ChargeSession[] { sessions.get(0), sessions.get(1) };
		assertThat("Results", stream(results.spliterator(), false).toList(), contains(expected));
	}

	@Test
	public void findFiltered_user_pagination() {
		// GIVEN
		ChargePoint cp = createAndSaveTestChargePoint("foo", "bar");

		final int sessionCount = 3;
		final Instant start = Instant.now().truncatedTo(ChronoUnit.MINUTES);
		final List<ChargeSession> sessions = new ArrayList<>(sessionCount);
		for ( int i = 0; i < sessionCount; i++ ) {
			CentralChargeSession sess = new CentralChargeSession(UUID.randomUUID(), start.plusSeconds(i),
					UUID.randomUUID().toString().substring(0, 20), cp.getId(), 0, 1,
					String.valueOf(i + 1));
			sessions.add(dao.get(dao.save(sess)));
		}

		// WHEN
		BasicOcppCriteria filter = new BasicOcppCriteria();
		filter.setUserId(userId);
		filter.setMax(2);
		FilterResults<ChargeSession, UUID> results1 = dao.findFiltered(filter);
		filter.setOffset(2L);
		FilterResults<ChargeSession, UUID> results2 = dao.findFiltered(filter);

		// THEN
		assertThat("Results 1 returned", results1, is(notNullValue()));

		ChargeSession[] expected = new ChargeSession[] { sessions.get(0), sessions.get(1) };
		assertThat("Results 1", stream(results1.spliterator(), false).toList(), contains(expected));

		expected = new ChargeSession[] { sessions.get(2) };
		assertThat("Results 2", stream(results2.spliterator(), false).toList(), contains(expected));
	}

	/**
	 * Sort keys work in upper and lower case, and unknown ones are ignored. The
	 * default order is used for sessions that are equal otherwise.
	 */
	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			                       | b,a,c,d
			CHARGER                | b,a,c,d
			charger                | b,a,c,d
			charger~               | c,d,b,a
			EVSE                   | b,c,a,d
			evse~                  | a,d,b,c
			CONNECTOR              | a,c,b,d
			connector~             | d,b,a,c
			DATE                   | c,d,a,b
			date                   | c,d,a,b
			Date~                  | b,a,d,c
			ID                     | d,a,c,b
			id~                    | b,c,a,d
			foo                    | b,a,c,d
			foo~                   | b,a,c,d
			foo~,date              | c,d,a,b
			date,foo~              | c,d,a,b
			foo,evse,bar~,connector~ | b,c,d,a
			""")
	public void findFiltered_sort(@Nullable String orderBy, String expected) {
		// GIVEN
		final ChargePoint cp1 = createAndSaveTestChargePoint("foo", "bar");
		final ChargePoint cp2 = createAndSaveTestChargePoint("foo", "bar");
		final long idPrefix = UUID.randomUUID().getLeastSignificantBits();
		final Map<UUID, String> names = new LinkedHashMap<>(4);
		names.put(saveSession(idPrefix, 2, cp1, 2, 1, 3), "a");
		names.put(saveSession(idPrefix, 4, cp1, 1, 2, 4), "b");
		names.put(saveSession(idPrefix, 3, cp2, 1, 1, 1), "c");
		names.put(saveSession(idPrefix, 1, cp2, 2, 3, 2), "d");

		final BasicOcppCriteria filter = new BasicOcppCriteria();
		filter.setUserId(userId);
		if ( orderBy != null ) {
			filter.setOrderBy(List.of(orderBy.split(",")));
		}

		// WHEN
		final FilterResults<ChargeSession, UUID> results = dao.findFiltered(filter);

		// THEN
		// @formatter:off
		then(results)
			.as("Sessions sorted by %s", orderBy)
			.extracting(s -> names.get(s.getId()))
			.containsExactly(expected.split(","))
			;
		// @formatter:on
	}

	private UUID saveSession(long idPrefix, long idSuffix, ChargePoint cp, int evseId, int connectorId,
			int day) {
		return dao.save(new CentralChargeSession(new UUID(idPrefix, idSuffix),
				Instant.parse("2026-01-01T00:00:00Z").plus(day, ChronoUnit.DAYS), "abc", cp.getId(),
				evseId, connectorId, ""));
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			  |   | 0 | 3
			2 |   | 0 | 2
			2 | 0 | 0 | 2
			2 | 2 | 2 | 1
			  | 1 | 1 | 2
			2 | 5 | 5 | 0
			""")
	public void findFiltered_startingOffset(@Nullable Integer max, @Nullable Long offset,
			long expectedOffset, int expectedCount) {
		// GIVEN
		final ChargePoint cp = createAndSaveTestChargePoint("foo", "bar");
		final long idPrefix = UUID.randomUUID().getLeastSignificantBits();
		for ( int i = 1; i <= 3; i++ ) {
			saveSession(idPrefix, i, cp, 0, 1, i);
		}

		final BasicOcppCriteria filter = new BasicOcppCriteria();
		filter.setUserId(userId);
		filter.setMax(max);
		filter.setOffset(offset);

		// WHEN
		final FilterResults<ChargeSession, UUID> results = dao.findFiltered(filter);

		// THEN
		// @formatter:off
		thenObject(results)
			.as("Offset of the page returned")
			.returns(expectedOffset, from(FilterResults::getStartingOffset))
			.as("Count of the page returned")
			.returns(expectedCount, from(FilterResults::getReturnedResultCount))
			;
		// @formatter:on
	}

	@Test
	public void findFiltered_endReason() {
		// GIVEN
		ChargePoint cp = createAndSaveTestChargePoint("foo", "bar");

		final int sessionCount = 3;
		final Instant start = Instant.now().truncatedTo(ChronoUnit.MINUTES);
		final List<ChargeSession> sessions = new ArrayList<>(sessionCount);
		for ( int i = 0; i < sessionCount; i++ ) {
			CentralChargeSession sess = new CentralChargeSession(UUID.randomUUID(), start.plusSeconds(i),
					UUID.randomUUID().toString().substring(0, 20), cp.getId(), 0, 1,
					String.valueOf(i + 1));
			sess.setEnded(Instant.now());
			sess.setEndReason(ChargeSessionEndReason.forCode(i));
			sessions.add(dao.get(dao.save(sess)));
		}

		// WHEN
		BasicOcppCriteria filter = new BasicOcppCriteria();
		filter.setUserId(userId);
		filter.setEndReason(ChargeSessionEndReason.EmergencyStop);
		FilterResults<ChargeSession, UUID> results = dao.findFiltered(filter);

		// THEN
		assertThat("Results returned", results, is(notNullValue()));

		ChargeSession[] expected = new ChargeSession[] { sessions.get(1) };
		assertThat("Results", stream(results.spliterator(), false).toList(), contains(expected));
	}

	@Test
	public void endSession() {
		// GIVEN
		ChargePoint cp = createAndSaveTestChargePoint("foo", "bar");
		ChargeSession sess = dao.get(dao.save(createTestChargeSession(cp.getId())));

		// WHEN
		boolean result = dao.endSession(userId, sess.getId(), ChargeSessionEndReason.Other, null);
		ChargeSession updated = dao.get(sess.getId());

		// THEN
		assertThat("Session updated", result, is(equalTo(true)));
		assertThat("Updated session end date set", updated.getEnded(), is(notNullValue()));
		assertThat("Updated session end reason", updated.getEndReason(),
				is(equalTo(ChargeSessionEndReason.Other)));
		assertThat("Updated session end auth ID", updated.getEndAuthId(), is(nullValue()));
	}

	@Test
	public void endSession_wrongUserId() {
		// GIVEN
		ChargePoint cp = createAndSaveTestChargePoint("foo", "bar");
		ChargeSession sess = dao.get(dao.save(createTestChargeSession(cp.getId())));

		// WHEN
		boolean result = dao.endSession(userId + 1, sess.getId(), ChargeSessionEndReason.Other, null);

		// THEN
		assertThat("Session updated", result, is(equalTo(false)));
	}

	@Test
	public void endSession_endAuthId() {
		// GIVEN
		ChargePoint cp = createAndSaveTestChargePoint("foo", "bar");
		ChargeSession sess = dao.get(dao.save(createTestChargeSession(cp.getId())));

		// WHEN
		boolean result = dao.endSession(userId, sess.getId(), ChargeSessionEndReason.Other, "yo yo");
		ChargeSession updated = dao.get(sess.getId());

		// THEN
		assertThat("Session updated", result, is(equalTo(true)));
		assertThat("Updated session end date set", updated.getEnded(), is(notNullValue()));
		assertThat("Updated session end reason", updated.getEndReason(),
				is(equalTo(ChargeSessionEndReason.Other)));
		assertThat("Updated session end auth ID", updated.getEndAuthId(), is(equalTo("yo yo")));
	}

	@Test
	public void endSession_alreadyEnded() {
		// GIVEN
		ChargePoint cp = createAndSaveTestChargePoint("foo", "bar");
		ChargeSession sess = createTestChargeSession(cp.getId());
		sess.setEnded(Instant.now());
		sess.setEndReason(ChargeSessionEndReason.EmergencyStop);
		sess.setEndAuthId("foo");
		sess = dao.get(dao.save(sess));

		// WHEN
		boolean result = dao.endSession(userId, sess.getId(), ChargeSessionEndReason.Other, null);
		ChargeSession updated = dao.get(sess.getId());

		// THEN
		assertThat("Session updated", result, is(equalTo(false)));
		assertThat("Fetched session end date unchanged", updated.getEnded(),
				is(equalTo(sess.getEnded())));
		assertThat("Fetched session end reason unchanged", updated.getEndReason(),
				is(equalTo(sess.getEndReason())));
		assertThat("Fetched session end auth ID unchanged", updated.getEndAuthId(),
				is(equalTo(sess.getEndAuthId())));
	}

	@Test
	public void nextTransactionId() {
		// GIVEN
		final int count = 5;

		// WHEN
		Set<Integer> ids = new LinkedHashSet<>(count);
		for ( int i = 0; i < count; i++ ) {
			ids.add(dao.nextTransactionId());
		}

		// THEN
		then(ids).as("Unique IDs generated").hasSize(count);
	}

}
