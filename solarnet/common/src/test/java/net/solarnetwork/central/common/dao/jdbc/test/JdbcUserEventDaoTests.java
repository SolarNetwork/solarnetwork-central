/* ==================================================================
 * JdbcUserEventDaoTests.java - 3/08/2022 11:37:27 am
 * 
 * Copyright 2022 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.common.dao.jdbc.test;

import static java.util.stream.Collectors.toSet;
import static net.solarnetwork.codec.jackson.JsonUtils.getStringMap;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasEntry;
import static org.hamcrest.Matchers.hasItemInArray;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import java.io.IOException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.dao.DuplicateKeyException;
import org.threeten.extra.MutableClock;
import net.solarnetwork.central.common.dao.BasicUserEventFilter;
import net.solarnetwork.central.common.dao.jdbc.JdbcUserEventDao;
import net.solarnetwork.central.domain.UserEvent;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.central.support.AbstractFilteredResultsProcessor;
import net.solarnetwork.central.test.AbstractJUnit5JdbcDaoTestSupport;
import net.solarnetwork.central.test.CommonDbTestUtils;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.util.TimeBasedV7UuidGenerator;
import net.solarnetwork.util.UuidGenerator;

/**
 * Test cases for the {@link JdbcUserEventDao} class.
 * 
 * @author matt
 * @version 1.3
 */
public class JdbcUserEventDaoTests extends AbstractJUnit5JdbcDaoTestSupport {

	private MutableClock clock;
	private JdbcUserEventDao dao;
	private Long userId;
	private UuidGenerator uuidGenerator;

	@BeforeEach
	public void setup() {
		clock = MutableClock.of(Instant.now().truncatedTo(ChronoUnit.HOURS), ZoneOffset.UTC);
		dao = new JdbcUserEventDao(jdbcTemplate);
		userId = CommonDbTestUtils.insertUser(jdbcTemplate);
		uuidGenerator = new TimeBasedV7UuidGenerator(new SecureRandom(), clock);
	}

	private List<Map<String, Object>> allUserEventData() {
		List<Map<String, Object>> data = jdbcTemplate
				.queryForList("select * from solaruser.user_event_log ORDER BY user_id, event_id");
		log.debug("solarnet.user_event_log table has {} items: [{}]", data.size(),
				data.stream().map(Object::toString).collect(Collectors.joining("\n\t", "\n\t", "\n")));
		return data;
	}

	@Test
	public void insert() {
		// GIVEN
		UserEvent event = new UserEvent(userId, uuidGenerator.generate(),
				new String[] { "foo", "bar", "bam" }, "Test obj", "{\"foo\":123}");

		// WHEN
		dao.persist(event);

		// THEN
		List<Map<String, Object>> data = allUserEventData();
		assertThat("Table has 1 row", data, hasSize(1));
		Map<String, Object> row = data.get(0);
		assertThat("Row user ID matches", row, hasEntry("user_id", event.getUserId()));
		assertThat("Row event ID matches", row, hasEntry("event_id", event.getEventId()));
		assertThat("Row message matches", row.get("message"), is(equalTo(event.getMessage())));
		assertThat("Row jdata matches", getStringMap(row.get("jdata").toString()),
				is(equalTo(getStringMap(event.getData()))));
	}

	@Test
	public void insert_duplicate() {
		// GIVEN
		UserEvent event = new UserEvent(userId, uuidGenerator.generate(),
				new String[] { "foo", "bar", "bam" }, "Test obj", "{\"foo\":123}");
		dao.persist(event);

		// THEN
		// @formatter:off
		thenExceptionOfType(DuplicateKeyException.class)
			.isThrownBy(() -> {
				dao.persist(event);
			});
		// @formatter:on
	}

	@Test
	public void find_tags() {
		// GIVEN
		final Instant start = clock.instant();
		final int groupSize = 4;
		final int count = groupSize * 4;
		final List<UserEvent> events = new ArrayList<>(count);
		for ( int i = 0; i < count; i++ ) {
			String[] tags;
			switch (i % groupSize) {
				case 0:
					tags = new String[] { "a", "b", "c" };
					break;
				case 1:
					tags = new String[] { "a", "b", "d" };
					break;
				case 2:
					tags = new String[] { "a", "e", "f" };
					break;
				default:
					tags = new String[] { "g", "h", "i" };
					break;
			}
			UserEvent event = new UserEvent(userId, uuidGenerator.generate(), tags, null, null);
			dao.persist(event);
			events.add(event);
			clock.add(1, ChronoUnit.SECONDS);
		}

		allUserEventData();

		// WHEN
		BasicUserEventFilter f = new BasicUserEventFilter();
		f.setUserId(userId);
		f.setStartDate(start.plusSeconds(4));
		f.setEndDate(start.plusSeconds(count - 4));

		f.setTags(new String[] { "a", "b" });
		FilterResults<UserEvent, UserUuidPK> result = dao.findFiltered(f);
		assertThat("Results returned for query", result, is(notNullValue()));
		assertThat("Results with a and b returned", result.getReturnedResultCount(), is(equalTo(4)));
	}

	@Test
	public void find_tags_stream() throws IOException {
		// GIVEN
		final Instant start = clock.instant();
		final int groupSize = 4;
		final int count = groupSize * 4;
		final List<UserEvent> events = new ArrayList<>(count);
		for ( int i = 0; i < count; i++ ) {
			String[] tags;
			switch (i % groupSize) {
				case 0:
					tags = new String[] { "a", "b", "c" };
					break;
				case 1:
					tags = new String[] { "a", "b", "d" };
					break;
				case 2:
					tags = new String[] { "a", "e", "f" };
					break;
				default:
					tags = new String[] { "g", "h", "i" };
					break;
			}
			UserEvent event = new UserEvent(userId, uuidGenerator.generate(), tags, null, null);
			dao.persist(event);
			events.add(event);
			clock.add(1, ChronoUnit.SECONDS);
		}

		allUserEventData();

		// WHEN
		BasicUserEventFilter f = new BasicUserEventFilter();
		f.setUserId(userId);
		f.setStartDate(start.plusSeconds(4));
		f.setEndDate(start.plusSeconds(count - 4));

		f.setTags(new String[] { "a", "b" });
		List<UserEvent> results = new ArrayList<>(4);
		dao.findFilteredStream(f, new AbstractFilteredResultsProcessor<UserEvent>() {

			@Override
			public void handleResultItem(UserEvent resultItem) throws IOException {
				results.add(resultItem);
			}

		});
		assertThat("Results with a and b returned", results, hasSize(4));
		for ( UserEvent event : results ) {
			assertThat("Results has both a and b tags", event.getTags(),
					allOf(hasItemInArray("a"), hasItemInArray("b")));
		}
	}

	@Test
	public void delete_userOlderThan() {
		// GIVEN
		final Instant start = clock.instant();
		final int userCount = 3;
		final int eventCount = 5;
		final int count = userCount * eventCount;
		final List<UserEvent> events = new ArrayList<>(count);
		final Long[] userIds = new Long[userCount];
		for ( int i = 0; i < eventCount; i++ ) {
			for ( int j = 0; j < userCount; j++ ) {
				if ( i == 0 ) {
					userIds[j] = CommonDbTestUtils.insertUser(jdbcTemplate);
				}
				UserEvent event = new UserEvent(userIds[j], uuidGenerator.generate(),
						new String[] { "foo", "bar" }, null, null);
				dao.persist(event);
				events.add(event);
			}
			clock.add(1, ChronoUnit.SECONDS);
		}

		allUserEventData();

		// WHEN
		BasicUserEventFilter f = new BasicUserEventFilter();
		f.setUserId(userIds[0]);
		f.setEndDate(start.plusSeconds(eventCount - 3));
		long result = dao.purgeEvents(f);

		assertThat("Deleted count", result, is(equalTo(2L)));

		UUID[] expectedUuids = events.stream().filter(e -> {
			return (!e.getUserId().equals(userIds[0]) || !e.getCreated().isBefore(f.getEndDate()));
		}).map(UserEvent::getEventId).toArray(UUID[]::new);
		assertThat("Remaining event IDs",
				allUserEventData().stream().map(e -> (UUID) e.get("event_id")).collect(toSet()),
				containsInAnyOrder(expectedUuids));
	}

	@Test
	public void find_searchFilter() {
		// GIVEN
		final int groupSize = 4;
		final int count = groupSize * 4;
		final List<UserEvent> events = new ArrayList<>(count);
		final List<UserEvent> expected = new ArrayList<>(5);
		for ( int i = 0; i < count; i++ ) {
			String[] tags;
			switch (i % groupSize) {
				case 0:
					tags = new String[] { "a", "b", "c" };
					break;
				case 1:
					tags = new String[] { "a", "b", "d" };
					break;
				case 2:
					tags = new String[] { "a", "e", "f" };
					break;
				default:
					tags = new String[] { "g", "h", "i" };
					break;
			}
			UserEvent event = new UserEvent(userId, uuidGenerator.generate(), tags, null,
					"{\"count\":%d}".formatted(i));
			dao.persist(event);
			events.add(event);
			if ( i > 0 && i < 6 ) {
				expected.add(event);
			}
			clock.add(1, ChronoUnit.SECONDS);
		}

		allUserEventData();

		// WHEN
		BasicUserEventFilter f = new BasicUserEventFilter();
		f.setUserId(userId);
		f.setSearchFilter("(&(count>=1)(count<6))");
		FilterResults<UserEvent, UserUuidPK> result = dao.findFiltered(f);
		assertThat("Results returned for query", result, is(notNullValue()));
		assertThat("Results with count 1..5 returned", result.getReturnedResultCount(), is(equalTo(5)));
		assertThat("Results as expected", StreamSupport.stream(result.spliterator(), false).toList(),
				contains(expected.toArray(UserEvent[]::new)));
	}

	@ParameterizedTest
	@CsvSource(delimiter = ';', quoteCharacter = '`', textBlock = """
			# filter                                          ; indexes of the matching events
			(!(&(cp=A)(status=1)))                            ; 1,2,3
			(!(|(cp=B)(status=1)))                            ; 1,3
			(!(!(cp=A)))                                      ; 0,1
			(&(|(status=1)(status=2))(action=Reset))          ; 1
			(|(&(cp=A)(status=1))(&(cp=B)(status=1)))         ; 0,2
			(&(cp=A)(!(|(status=1)(action=Stop))))            ; 1
			(action=*)                                        ; 0,1
			(!(action=*))                                     ; 2,3
			(my-key=x)                                        ; 1
			(1st=y)                                           ; 1
			(hours/M-F=08:00)                                 ; 1
			(path=C:\\new)                                    ; 2
			(path~=^C:\\\\\\w+$)                               ; 2
			(cost=*1.5*)                                      ; 2
			(cost=1*)                                         ; 2,3
			(said=he said "hi")                               ; 3
			""")
	public void find_searchFilter_matches(String searchFilter, String expected) {
		// GIVEN
		final String[] data = new String[] {
		// @formatter:off
				"""
				{"cp":"A","status":1,"action":"Start"}
				""",
				"""
				{"cp":"A","status":2,"action":"Reset","my-key":"x","1st":"y","hours":{"M-F":"08:00"}}
				""",
				"""
				{"cp":"B","status":1,"path":"C:\\\\new","cost":"1.5 dollars"}
				""",
				"""
				{"cost":"1x5","said":"he said \\"hi\\""}
				"""
				// @formatter:on
		};

		// WHEN
		final List<Integer> result = findIndexes(data, searchFilter);

		// THEN
		// @formatter:off
		then(result)
			.as("Events that match %s", searchFilter)
			.isEqualTo(Stream.of(expected.split(",")).map(Integer::valueOf).toList())
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = ';', quoteCharacter = '`', textBlock = """
			# filter                   ; matching events
			(ok=true)                  ; true,"true",[false,true]
			(ok=false)                 ; false,"false",[false,true]
			(ok="true")                ; "true"
			(!(ok=true))               ; false,"false","x",1,null,{},[],
			(!(ok="true"))             ; true,false,"false","x",1,null,{},[],[false,true],
			(ok<>true)                 ; false,"false","x",1,null,{},[false,true]
			(!(ok<>true))              ; true,"true",[],
			(&(ok=true)(!(ok=false)))  ; true,"true"
			(|(ok=true)(ok=1))         ; true,"true",1,[false,true]
			(ok=*)                     ; true,false,"true","false","x",1,null,{},[],[false,true]
			(ok<>"true")               ; true,false,"false","x",1,null,{},[false,true]
			(!(ok=1))                  ; true,false,"true","false","x",null,{},[],[false,true],
			(ok<>1)                    ; true,false,"true","false","x",null,{},[false,true]
			(!(ok<>1))                 ; 1,[],
			(!(!(ok=1)))               ; 1
			(!(ok=x))                  ; true,false,"true","false",1,null,{},[],[false,true],
			(ok<>x)                    ; true,false,"true","false",1,null,{},[false,true]
			(!(ok>0))                  ; true,false,"true","false","x",null,{},[],[false,true],
			(!(ok~=^[tx]))             ; true,false,"false",1,null,{},[],[false,true],
			(!(ok=t*))                 ; true,false,"false","x",1,null,{},[],[false,true],
			(!(ok=*al*))               ; true,false,"true","x",1,null,{},[],[false,true],
			(!(|(ok=1)(ok=x)))         ; true,false,"true","false",null,{},[],[false,true],
			(!(&(ok>0)(ok<5)))         ; true,false,"true","false","x",null,{},[],[false,true],
			(&(ok=*)(!(ok=x))(ok<>1))  ; true,false,"true","false",null,{},[false,true]
			""")
	public void find_searchFilter_valueTypes(String searchFilter, String expected) {
		// GIVEN
		// the last event does not have the property
		final String[] values = new String[] { "true", "false", "\"true\"", "\"false\"", "\"x\"", "1",
				"null", "{}", "[]", "[false,true]", "" };
		final String[] data = Arrays.stream(values)
				.map(v -> v.isEmpty() ? "{\"a\":1}" : "{\"ok\":%s}".formatted(v)).toArray(String[]::new);

		// WHEN
		final List<Integer> result = findIndexes(data, searchFilter);

		// THEN
		// @formatter:off
		then(result.stream().map(i -> values[i]).collect(Collectors.joining(",")))
			.as("Values that match %s", searchFilter)
			.isEqualTo(expected)
			;
		// @formatter:on
	}

	/**
	 * Save events and find those that match a search filter.
	 * 
	 * @param data
	 *        the data of each event to save
	 * @param searchFilter
	 *        the search filter
	 * @return the {@code data} indexes of the events found
	 */
	private List<Integer> findIndexes(String[] data, String searchFilter) {
		final List<UserEvent> events = new ArrayList<>(data.length);
		for ( String d : data ) {
			UserEvent event = new UserEvent(userId, uuidGenerator.generate(), new String[] { "a" }, null,
					d);
			dao.persist(event);
			events.add(event);
			clock.add(1, ChronoUnit.SECONDS);
		}

		BasicUserEventFilter f = new BasicUserEventFilter();
		f.setUserId(userId);
		f.setSearchFilter(searchFilter);
		FilterResults<UserEvent, UserUuidPK> result = dao.findFiltered(f);
		return StreamSupport.stream(result.spliterator(), false).map(events::indexOf).toList();
	}

}
