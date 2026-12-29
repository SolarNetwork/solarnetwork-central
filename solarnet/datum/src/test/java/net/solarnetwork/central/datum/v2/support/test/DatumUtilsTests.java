/* ==================================================================
 * DatumUtilsTests.java - 24/11/2020 3:04:02 pm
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

package net.solarnetwork.central.datum.v2.support.test;

import static net.solarnetwork.central.test.CommonTestUtils.randomInt;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static net.solarnetwork.domain.BasicLocation.locationOf;
import static net.solarnetwork.domain.datum.DatumPropertiesStatistics.emptyStatistics;
import static net.solarnetwork.util.NumberUtils.decimalArray;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenIllegalArgumentException;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.arrayContaining;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasEntry;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.sameInstance;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.security.core.Authentication;
import org.springframework.util.AntPathMatcher;
import net.solarnetwork.central.datum.domain.AuditDatumRecordCounts;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.domain.DatumRecordCounts;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumAuxiliary;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumAuxiliaryFilterMatch;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumAuxiliaryMatch;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumAuxiliaryPK;
import net.solarnetwork.central.datum.domain.NodeSourcePK;
import net.solarnetwork.central.datum.domain.ObjectRecordId;
import net.solarnetwork.central.datum.domain.ReportingGeneralNodeDatum;
import net.solarnetwork.central.datum.domain.StreamDatumFilterCommand;
import net.solarnetwork.central.datum.v2.dao.AggregateDatumEntity;
import net.solarnetwork.central.datum.v2.dao.AuditDatumEntity;
import net.solarnetwork.central.datum.v2.dao.AuditDatumEntityRollup;
import net.solarnetwork.central.datum.v2.dao.BasicDatumCriteria;
import net.solarnetwork.central.datum.v2.dao.CombinedAggregateDatumEntity;
import net.solarnetwork.central.datum.v2.dao.DatumAuxiliaryEntity;
import net.solarnetwork.central.datum.v2.dao.DatumEntity;
import net.solarnetwork.central.datum.v2.dao.ReadingDatumEntity;
import net.solarnetwork.central.datum.v2.domain.AuditDatumRollup;
import net.solarnetwork.central.datum.v2.domain.BasicObjectDatumStreamMetadata;
import net.solarnetwork.central.datum.v2.domain.DatumAuxiliaryPK;
import net.solarnetwork.central.datum.v2.domain.DatumPK;
import net.solarnetwork.central.datum.v2.support.DatumUtils;
import net.solarnetwork.central.domain.Filter;
import net.solarnetwork.central.domain.SolarLocation;
import net.solarnetwork.central.security.SecurityPolicyEnforcer;
import net.solarnetwork.central.security.SecurityPolicyMetadataType;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.dao.BasicFilterResults;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.BasicSecurityPolicy;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.domain.SortDescriptor;
import net.solarnetwork.domain.datum.Aggregation;
import net.solarnetwork.domain.datum.DatumAuxiliaryType;
import net.solarnetwork.domain.datum.DatumProperties;
import net.solarnetwork.domain.datum.DatumPropertiesStatistics;
import net.solarnetwork.domain.datum.DatumSamples;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;
import net.solarnetwork.domain.datum.ObjectDatumKind;
import net.solarnetwork.domain.datum.ObjectDatumStreamMetadata;
import net.solarnetwork.util.DateUtils;

/**
 * Test cases for the {@link DatumUtils} class.
 *
 * @author matt
 * @version 1.5
 */
public class DatumUtilsTests {

	private ObjectDatumStreamMetadata newNodeMeta() {
		return new BasicObjectDatumStreamMetadata(UUID.randomUUID(), "Pacific/Auckland",
				ObjectDatumKind.Node, 1L, "a", new String[] { "a", "b", "c", "d" },
				new String[] { "e", "f", "g" }, new String[] { "h", "i" });
	}

	private DatumProperties newProps() {
		return DatumProperties.propertiesOf(decimalArray("1.1", "1.2", "1.3", "1.4"),
				decimalArray("2.1", "2.2", "2.3"), new String[] { "a", "b" }, new String[] { "t" });
	}

	private DatumPropertiesStatistics newStats() {
		return DatumPropertiesStatistics.statisticsOf(
		// @formatter:off
				new BigDecimal[][] {
						decimalArray("60", "1.0", "2.0"),
						decimalArray("61", "2.0", "3.0"),
						decimalArray("62", "3.0", "4.0"),
						decimalArray("63", "4.0", "5.0") },
				new BigDecimal[][] {
						decimalArray("10", "0", "10"),
						decimalArray("20", "10", "30"),
						decimalArray("30", "30", "60") }
				// @formatter:on
		);
	}

	private void assertGeneralDatumSamples(DatumSamples s) {
		assertThat("Instantaneous keys copied", s.getInstantaneous().keySet(),
				containsInAnyOrder("a", "b", "c", "d"));

		assertThat("Accumulating keys copied", s.getAccumulating().keySet(),
				containsInAnyOrder("e", "f", "g"));

		assertThat("Status keys copied", s.getStatus().keySet(), containsInAnyOrder("h", "i"));

		assertThat("Tags copied", s.getTags(), containsInAnyOrder("t"));
	}

	private void assertAggregateGeneralDatumSamples(DatumSamples s) {
		assertThat("Instantaneous keys copied with stats", s.getInstantaneous().keySet(),
				containsInAnyOrder("a", "a_min", "a_max", "b", "b_min", "b_max", "c", "c_min", "c_max",
						"d", "d_min", "d_max"));

		// @formatter:off
		assertThat("Instantaneous prop 'a' with stats", s.getI(), allOf(
				hasEntry("a", new BigDecimal("1.1")),
				hasEntry("a_min", new BigDecimal("1.0")),
				hasEntry("a_max", new BigDecimal("2.0"))));
		assertThat("Instantaneous prop 'd' with stats", s.getI(), allOf(
				hasEntry("d", new BigDecimal("1.4")),
				hasEntry("d_min", new BigDecimal("4.0")),
				hasEntry("d_max", new BigDecimal("5.0"))));
		// @formatter:on

		assertThat("Accumulating keys copied", s.getAccumulating().keySet(),
				containsInAnyOrder("e", "f", "g"));

		// @formatter:off
		assertThat("Accumluating values from props", s.getA(), allOf(
				hasEntry("e", new BigDecimal("2.1")),
				hasEntry("f", new BigDecimal("2.2")),
				hasEntry("g", new BigDecimal("2.3"))));
		// @formatter:on

		assertThat("Status keys copied", s.getStatus().keySet(), containsInAnyOrder("h", "i"));

		assertThat("Tags copied", s.getTags(), containsInAnyOrder("t"));
	}

	private void assertReadingGeneralDatumSamples(DatumSamples s) {
		assertReadingGeneralDatumSamples(s, null);
	}

	private void assertReadingGeneralDatumSamples(DatumSamples s, ZonedDateTime endDate) {
		assertThat("Instantaneous keys copied with stats along with accumualting stat keys",
				s.getInstantaneous().keySet(),
				containsInAnyOrder("a", "a_min", "a_max", "b", "b_min", "b_max", "c", "c_min", "c_max",
						"d", "d_min", "d_max", "e_start", "e_end", "f_start", "f_end", "g_start",
						"g_end"));

		// @formatter:off
		assertThat("Instantaneous prop 'a' with stats", s.getI(), allOf(
				hasEntry("a", new BigDecimal("1.1")),
				hasEntry("a_min", new BigDecimal("1.0")),
				hasEntry("a_max", new BigDecimal("2.0"))));
		assertThat("Instantaneous prop 'd' with stats", s.getI(), allOf(
				hasEntry("d", new BigDecimal("1.4")),
				hasEntry("d_min", new BigDecimal("4.0")),
				hasEntry("d_max", new BigDecimal("5.0"))));
		assertThat("Accumluating prop 'e' stats", s.getI(), allOf(
				hasEntry("e_start", new BigDecimal("0")),
				hasEntry("e_end", new BigDecimal("10"))));
		assertThat("Accumluating prop 'g' stats", s.getI(), allOf(
				hasEntry("g_start", new BigDecimal("30")),
				hasEntry("g_end", new BigDecimal("60"))));
		// @formatter:on

		assertThat("Accumulating keys copied", s.getAccumulating().keySet(),
				containsInAnyOrder("e", "f", "g"));

		// @formatter:off
		assertThat("Accumluating values from stats", s.getA(), allOf(
				hasEntry("e", new BigDecimal("10")),
				hasEntry("f", new BigDecimal("20")),
				hasEntry("g", new BigDecimal("30"))));
		// @formatter:on

		if ( endDate != null ) {
			assertThat("Status keys copied", s.getStatus().keySet(),
					containsInAnyOrder("h", "i", "timeZone", "endDate", "localEndDate"));
			assertThat("Time zone", s.getStatusSampleString("timeZone"),
					equalTo(endDate.getZone().getId()));
			assertThat("End date as formatted string", s.getStatusSampleString("endDate"),
					equalTo(DateUtils.ISO_DATE_TIME_ALT_UTC.format(endDate)));
			assertThat("Local end date as formatted string", s.getStatusSampleString("localEndDate"),
					equalTo(DateUtils.ISO_DATE_TIME_ALT_UTC.format(endDate.toLocalDateTime())));
		} else {
			assertThat("Status keys copied", s.getStatus().keySet(), containsInAnyOrder("h", "i"));
		}

		assertThat("Tags copied", s.getTags(), containsInAnyOrder("t"));
	}

	@Test
	public void populateGeneralDatumSamples_typical() {
		// GIVEN
		DatumProperties props = newProps();

		// WHEN
		DatumSamples s = new DatumSamples();
		DatumUtils.populateGeneralDatumSamples(s, props, newNodeMeta());

		// THEN
		assertGeneralDatumSamples(s);
	}

	@Test
	public void toGeneralNodeDatum_typical() {
		// GIVEN
		DatumProperties props = newProps();
		DatumEntity datum = new DatumEntity(UUID.randomUUID(),
				Instant.now().truncatedTo(ChronoUnit.SECONDS), Instant.now(), props);
		ObjectDatumStreamMetadata meta = newNodeMeta();

		// WHEN
		ReportingGeneralNodeDatum d = DatumUtils.toGeneralNodeDatum(datum, meta);

		// THEN
		assertThat("Node ID copied from meta", d.getNodeId(), equalTo(meta.getObjectId()));
		assertThat("Source ID copied from meta", d.getSourceId(), equalTo(meta.getSourceId()));
		assertThat("Timestamp copied from datum and meta time zone", d.getCreated(),
				sameInstance(datum.getTimestamp()));
		assertThat("Local date copied from datum and meta time zone", d.getLocalDateTime(),
				equalTo(datum.getTimestamp().atZone(ZoneId.of(meta.getTimeZoneId())).toLocalDateTime()));
		assertThat("Received date NOT copied from datum (not part of Datum API)", d.getPosted(),
				nullValue());
		assertGeneralDatumSamples(d.getSamples());
	}

	@Test
	public void toGeneralNodeDatum_combined() {
		// GIVEN
		final Set<NodeSourcePK> contributors = Set.of(new NodeSourcePK(1L, "a"),
				new NodeSourcePK(2L, "b"));
		CombinedAggregateDatumEntity datum = new CombinedAggregateDatumEntity(UUID.randomUUID(),
				Instant.now(), Aggregation.Hour, newProps(), newStats(), contributors);

		// WHEN
		ReportingGeneralNodeDatum d = DatumUtils.toGeneralNodeDatum(datum, newNodeMeta());

		// THEN
		assertThat("Class unchanged, because the class name appears in XML responses", d.getClass(),
				equalTo(ReportingGeneralNodeDatum.class));
		assertThat("Contributors copied", d.contributors(), equalTo(contributors));
	}

	@Test
	public void toGeneralNodeDatum_notCombined() {
		// GIVEN
		AggregateDatumEntity datum = new AggregateDatumEntity(UUID.randomUUID(), Instant.now(),
				Aggregation.Hour, newProps(), newStats());

		// WHEN
		ReportingGeneralNodeDatum d = DatumUtils.toGeneralNodeDatum(datum, newNodeMeta());

		// THEN
		assertThat("No contributors", d.contributors(), nullValue());
	}

	@Test
	public void toGeneralNodeDatum_aggregate() {
		// GIVEN
		DatumProperties props = newProps();
		DatumPropertiesStatistics stats = newStats();
		AggregateDatumEntity datum = new AggregateDatumEntity(UUID.randomUUID(),
				Instant.now().truncatedTo(ChronoUnit.HOURS), Aggregation.Hour, props, stats);
		ObjectDatumStreamMetadata meta = newNodeMeta();

		// WHEN
		ReportingGeneralNodeDatum d = DatumUtils.toGeneralNodeDatum(datum, meta);

		// THEN
		assertThat("Node ID copied from meta", d.getNodeId(), equalTo(meta.getObjectId()));
		assertThat("Source ID copied from meta", d.getSourceId(), equalTo(meta.getSourceId()));
		assertThat("Timestamp copied from datum and meta time zone", d.getCreated(),
				sameInstance(datum.getTimestamp()));
		assertThat("Local date copied from datum and meta time zone", d.getLocalDateTime(),
				equalTo(datum.getTimestamp().atZone(ZoneId.of(meta.getTimeZoneId())).toLocalDateTime()));
		assertThat("Received date NOT copied from datum (not part of Datum API)", d.getPosted(),
				nullValue());
		assertAggregateGeneralDatumSamples(d.getSamples());
	}

	@Test
	public void toGeneralNodeDatum_reading() {
		// GIVEN
		DatumProperties props = newProps();
		DatumPropertiesStatistics stats = newStats();
		ReadingDatumEntity datum = new ReadingDatumEntity(UUID.randomUUID(),
				Instant.now().truncatedTo(ChronoUnit.HOURS), Aggregation.Hour, null, props, stats);
		ObjectDatumStreamMetadata meta = newNodeMeta();

		// WHEN
		ReportingGeneralNodeDatum d = DatumUtils.toGeneralNodeDatum(datum, meta);

		// THEN
		assertThat("Node ID copied from meta", d.getNodeId(), equalTo(meta.getObjectId()));
		assertThat("Source ID copied from meta", d.getSourceId(), equalTo(meta.getSourceId()));
		assertThat("Timestamp copied from datum and meta time zone", d.getCreated(),
				sameInstance(datum.getTimestamp()));
		assertThat("Local date copied from datum and meta time zone", d.getLocalDateTime(),
				equalTo(datum.getTimestamp().atZone(ZoneId.of(meta.getTimeZoneId())).toLocalDateTime()));
		assertThat("Received date NOT copied from datum (not part of Datum API)", d.getPosted(),
				nullValue());
		assertReadingGeneralDatumSamples(d.getSamples());
	}

	@Test
	public void toGeneralNodeDatum_readingWithEndTimestamp() {
		// GIVEN
		DatumProperties props = newProps();
		DatumPropertiesStatistics stats = newStats();
		ReadingDatumEntity datum = new ReadingDatumEntity(UUID.randomUUID(),
				Instant.now().truncatedTo(ChronoUnit.HOURS).plusMillis(123L), Aggregation.Hour,
				Instant.now().truncatedTo(ChronoUnit.HOURS).plusSeconds(3600).plusMillis(234L), props,
				stats);
		ObjectDatumStreamMetadata meta = newNodeMeta();

		// WHEN
		ReportingGeneralNodeDatum d = DatumUtils.toGeneralNodeDatum(datum, meta);

		// THEN
		assertThat("Node ID copied from meta", d.getNodeId(), equalTo(meta.getObjectId()));
		assertThat("Source ID copied from meta", d.getSourceId(), equalTo(meta.getSourceId()));
		assertThat("Timestamp copied from datum and meta time zone", d.getCreated(),
				sameInstance(datum.getTimestamp()));
		assertThat("Local date copied from datum and meta time zone", d.getLocalDateTime(),
				equalTo(datum.getTimestamp().atZone(ZoneId.of(meta.getTimeZoneId())).toLocalDateTime()));
		assertThat("Received date NOT copied from datum (not part of Datum API)", d.getPosted(),
				nullValue());
		assertReadingGeneralDatumSamples(d.getSamples(),
				datum.getEndTimestamp().atZone(ZoneId.of(meta.getTimeZoneId())));
	}

	@Test
	public void toGeneralNodeDatum_readingWithoutStats() {
		// GIVEN
		DatumProperties props = newProps();
		ReadingDatumEntity datum = new ReadingDatumEntity(UUID.randomUUID(),
				Instant.now().truncatedTo(ChronoUnit.HOURS), Aggregation.Hour, null, props,
				emptyStatistics());
		ObjectDatumStreamMetadata meta = newNodeMeta();

		// WHEN
		ReportingGeneralNodeDatum d = DatumUtils.toGeneralNodeDatum(datum, meta);

		// THEN
		assertThat("Node ID copied from meta", d.getNodeId(), equalTo(meta.getObjectId()));
		assertThat("Source ID copied from meta", d.getSourceId(), equalTo(meta.getSourceId()));
		assertThat("Timestamp copied from datum and meta time zone", d.getCreated(),
				sameInstance(datum.getTimestamp()));
		assertThat("Local date copied from datum and meta time zone", d.getLocalDateTime(),
				equalTo(datum.getTimestamp().atZone(ZoneId.of(meta.getTimeZoneId())).toLocalDateTime()));
		assertThat("Received date NOT copied from datum (not part of Datum API)", d.getPosted(),
				nullValue());

		// without stats, we treat like a Datum, not ReadingDatum; used with CalculatedAt query
		assertGeneralDatumSamples(d.getSamples());
	}

	@Test
	public void toGeneralNodeDatum_moreAccumulatingPropNamesThanStatValues() {
		// GIVEN
		DatumProperties props = newProps();
		DatumPropertiesStatistics stats = newStats();
		ReadingDatumEntity datum = new ReadingDatumEntity(UUID.randomUUID(),
				Instant.now().truncatedTo(ChronoUnit.HOURS).plusMillis(123L), Aggregation.Hour,
				Instant.now().truncatedTo(ChronoUnit.HOURS).plusSeconds(3600).plusMillis(234L), props,
				stats);
		ObjectDatumStreamMetadata meta = new BasicObjectDatumStreamMetadata(UUID.randomUUID(),
				"Pacific/Auckland", ObjectDatumKind.Node, 1L, "a", new String[] { "a", "b", "c", "d" },
				new String[] { "e", "f", "g", "gg", "ggg" }, new String[] { "h", "i" });

		// WHEN
		ReportingGeneralNodeDatum d = DatumUtils.toGeneralNodeDatum(datum, meta);

		// THEN
		assertThat("Node ID copied from meta", d.getNodeId(), equalTo(meta.getObjectId()));
		assertThat("Source ID copied from meta", d.getSourceId(), equalTo(meta.getSourceId()));
		assertThat("Timestamp is creation date", d.getCreated(), sameInstance(datum.getTimestamp()));
		assertThat("Local date copied from datum and meta time zone", d.getLocalDateTime(),
				equalTo(datum.getTimestamp().atZone(ZoneId.of(meta.getTimeZoneId())).toLocalDateTime()));
		assertThat("Received date NOT copied from datum (not part of Datum API)", d.getPosted(),
				nullValue());
		assertReadingGeneralDatumSamples(d.getSamples(),
				datum.getEndTimestamp().atZone(ZoneId.of(meta.getTimeZoneId())));
	}

	@Test
	public void criteriaFromFilter_datumFilterCommand_aggNodeSourceDateRange() {
		// GIVEN
		DatumFilterCommand f = new DatumFilterCommand();
		f.setAggregate(Aggregation.Hour);
		f.setNodeIds(new Long[] { 1L, 2L });
		f.setSourceIds(new String[] { "a", "b" });
		f.setStartDate(Instant.now().truncatedTo(ChronoUnit.DAYS));
		f.setEndDate(Instant.now());

		// WHEN
		BasicDatumCriteria c = DatumUtils.criteriaFromFilter(f);

		// THEN
		assertThat("Agg copied", c.getAggregation(), equalTo(f.getAggregation()));
		assertThat("Node IDs copied", c.getNodeIds(), arrayContaining(f.getNodeIds()));
		assertThat("Source IDs copied", c.getSourceIds(), arrayContaining(f.getSourceIds()));
		assertThat("Start date copied", c.getStartDate(), equalTo(f.getStartDate()));
		assertThat("End date copied", c.getEndDate(), equalTo(f.getEndDate()));
	}

	@Test
	public void criteriaFromFilter_datumFilterCommand_localDateRange() {
		// GIVEN
		DatumFilterCommand f = new DatumFilterCommand();
		f.setLocalStartDate(
				LocalDateTime.of(2020, 1, 2, 12, 34, 56, (int) TimeUnit.MILLISECONDS.toNanos(789)));
		f.setLocalEndDate(f.getLocalStartDate().plusDays(1));

		// WHEN
		BasicDatumCriteria c = DatumUtils.criteriaFromFilter(f);

		// THEN
		assertThat("Local start date copied", c.getLocalStartDate(), equalTo(
				LocalDateTime.of(2020, 1, 2, 12, 34, 56, (int) TimeUnit.MILLISECONDS.toNanos(789))));
		assertThat("Local end date copied", c.getLocalEndDate(), equalTo(
				LocalDateTime.of(2020, 1, 3, 12, 34, 56, (int) TimeUnit.MILLISECONDS.toNanos(789))));
	}

	@Test
	public void criteriaFromFilter_datumFilterCommand_paginationFromFilter() {
		// GIVEN
		DatumFilterCommand f = new DatumFilterCommand();
		f.setMax(1);
		f.setOffset(2L);

		// WHEN
		BasicDatumCriteria c = DatumUtils.criteriaFromFilter(f);

		// THEN
		assertThat("Max copied from filter", c.getMax(), equalTo(1));
		assertThat("Offset copied from filter", c.getOffset(), equalTo(2L));
	}

	@Test
	public void criteriaFromFilter_datumFilterCommand_paginationFromArgs() {
		// GIVEN
		DatumFilterCommand f = new DatumFilterCommand();
		f.setMax(1);
		f.setOffset(2L);

		// WHEN
		BasicDatumCriteria c = DatumUtils.criteriaFromFilter(f, null, 4L, 3);

		// THEN
		assertThat("Max copied from args", c.getMax(), equalTo(3));
		assertThat("Offset copied from args", c.getOffset(), equalTo(4L));
	}

	@Test
	public void criteriaFromFilter_datumFilterCommand_sortsFromFilter() {
		// GIVEN
		DatumFilterCommand f = new DatumFilterCommand();
		List<net.solarnetwork.domain.MutableSortDescriptor> msds = new ArrayList<>();
		net.solarnetwork.domain.MutableSortDescriptor msd = new net.solarnetwork.domain.MutableSortDescriptor();
		msd.setSortKey("a");
		msd.setDescending(true);
		msds.add(msd);
		f.setSorts(msds);

		// WHEN
		BasicDatumCriteria c = DatumUtils.criteriaFromFilter(f);

		// THEN
		assertThat("Sorts copied from filter", c.getSorts(), hasSize(1));
		SortDescriptor sort = c.getSorts().get(0);
		assertThat("Sort key copied", sort.getSortKey(), equalTo(msd.getSortKey()));
		assertThat("Sort order copied", sort.isDescending(), equalTo(msd.isDescending()));
	}

	@Test
	public void criteriaFromFilter_datumFilterCommand_sortsFromArgs() {
		// GIVEN
		DatumFilterCommand f = new DatumFilterCommand();
		List<net.solarnetwork.domain.MutableSortDescriptor> msds = new ArrayList<>();
		net.solarnetwork.domain.MutableSortDescriptor msd = new net.solarnetwork.domain.MutableSortDescriptor();
		msd.setSortKey("a");
		msd.setDescending(true);
		msds.add(msd);
		f.setSorts(msds);

		List<net.solarnetwork.domain.SortDescriptor> msds2 = new ArrayList<>();
		net.solarnetwork.domain.MutableSortDescriptor msd2 = new net.solarnetwork.domain.MutableSortDescriptor();
		msd2.setSortKey("a");
		msd2.setDescending(true);
		msds2.add(msd);

		// WHEN
		BasicDatumCriteria c = DatumUtils.criteriaFromFilter(f, msds2, null, null);

		// THEN
		assertThat("Sorts copied from filter", c.getSorts(), hasSize(1));
		SortDescriptor sort = c.getSorts().get(0);
		assertThat("Sort key copied", sort.getSortKey(), equalTo(msd2.getSortKey()));
		assertThat("Sort order copied", sort.isDescending(), equalTo(msd2.isDescending()));
	}

	@Test
	public void criteriaFromFilter_datumFilterCommand_location() {
		// GIVEN
		SolarLocation sl = new SolarLocation();
		sl.setCountry("NZ");
		sl.setRegion("Wellington");
		sl.setTimeZoneId("Pacific/Auckland");
		DatumFilterCommand f = new DatumFilterCommand(sl);

		// WHEN
		BasicDatumCriteria c = DatumUtils.criteriaFromFilter(f);

		// THEN
		assertThat("Location converted from filter", c.getLocation(),
				equalTo(locationOf(sl.getCountry(), sl.getRegion(), sl.getTimeZoneId())));
	}

	@Test
	public void criteriaFromFilter_datumFilterCommand_location_emptyRemoved() {
		// GIVEN
		SolarLocation sl = new SolarLocation();
		sl.setCountry("");
		sl.setRegion("     ");
		sl.setTimeZoneId("");
		DatumFilterCommand f = new DatumFilterCommand(sl);

		// WHEN
		BasicDatumCriteria c = DatumUtils.criteriaFromFilter(f);

		// THEN
		assertThat("Location not converted from filter because has only empty values", c.getLocation(),
				nullValue());
	}

	@Test
	public void criteriaFromFilter_datumFilterCommand_tag() {
		// GIVEN
		DatumFilterCommand f = new DatumFilterCommand();
		f.setTag("foo");

		// WHEN
		BasicDatumCriteria c = DatumUtils.criteriaFromFilter(f);

		// THEN
		assertThat("Tag converted to search filter", c.getSearchFilter(), equalTo("(/t=foo)"));
	}

	@Test
	public void criteriaFromFilter_datumFilterCommand_tags() {
		// GIVEN
		DatumFilterCommand f = new DatumFilterCommand();
		f.setTags(new String[] { "foo", "bar" });

		// WHEN
		BasicDatumCriteria c = DatumUtils.criteriaFromFilter(f);

		// THEN
		assertThat("Tags converted to search filter", c.getSearchFilter(),
				equalTo("(|(/t=foo)(/t=bar))"));
	}

	@Test
	public void criteriaFromFilter_datumFilterCommand_propertyNames() {
		// GIVEN
		DatumFilterCommand f = new DatumFilterCommand();
		f.setPropertyNames(new String[] { "a", "b" });
		f.setInstantaneousPropertyNames(new String[] { "c", "d" });
		f.setAccumulatingPropertyNames(new String[] { "e", "f" });
		f.setStatusPropertyNames(new String[] { "g", "h" });

		// WHEN
		BasicDatumCriteria c = DatumUtils.criteriaFromFilter(f);

		// THEN
		assertThat("Property names converted to search filter", c.getPropertyNames(),
				arrayContaining(f.getPropertyNames()));
		assertThat("Instantaneous roperty names converted to search filter",
				c.getInstantaneousPropertyNames(), arrayContaining(f.getInstantaneousPropertyNames()));
		assertThat("Accumulating roperty names converted to search filter",
				c.getAccumulatingPropertyNames(), arrayContaining(f.getAccumulatingPropertyNames()));
		assertThat("Status property names converted to search filter", c.getStatusPropertyNames(),
				arrayContaining(f.getStatusPropertyNames()));
	}

	@Test
	public void criteriaFromFilter_datumFilterCommand_tags_proxy() {
		// GIVEN
		DatumFilterCommand f = new DatumFilterCommand();
		f.setTags(new String[] { "foo", "bar" });

		Filter proxy = filterProxy(f);

		// WHEN
		BasicDatumCriteria c = DatumUtils.criteriaFromFilter(proxy);

		// THEN
		assertThat("Tags converted to search filter", c.getSearchFilter(),
				equalTo("(|(/t=foo)(/t=bar))"));
	}

	@Test
	public void criteriaFromFilter_streamDatumFilterCommand_nodesAndSources() {
		// GIVEN
		StreamDatumFilterCommand f = new StreamDatumFilterCommand();
		f.setNodeIds(new Long[] { 1L, 2L });
		f.setSourceIds(new String[] { "a", "b" });

		// WHEN
		BasicDatumCriteria c = DatumUtils.criteriaFromFilter(f);

		// THEN
		assertThat("Node IDs copied", c.getNodeIds(), is(arrayContaining(1L, 2L)));
		assertThat("Source IDs copied", c.getSourceIds(), is(arrayContaining("a", "b")));
	}

	@Test
	public void criteriaFromFilter_streamDatumFilterCommand_nodesAndSources_proxy() {
		// GIVEN
		StreamDatumFilterCommand f = new StreamDatumFilterCommand();
		f.setNodeIds(new Long[] { 1L, 2L });
		f.setSourceIds(new String[] { "a", "b" });

		Filter proxy = filterProxy(f);

		// WHEN
		BasicDatumCriteria c = DatumUtils.criteriaFromFilter(proxy);

		// THEN
		assertThat("Node IDs copied", c.getNodeIds(), is(arrayContaining(1L, 2L)));
		assertThat("Source IDs copied", c.getSourceIds(), is(arrayContaining("a", "b")));
	}

	@Test
	public void criteriaFromFilter_streamDatumFilterCommand_mostRecent() {
		// GIVEN
		StreamDatumFilterCommand f = new StreamDatumFilterCommand();
		f.setMostRecent(true);

		// WHEN
		BasicDatumCriteria c = DatumUtils.criteriaFromFilter(f);

		// THEN
		assertThat("Most recent copied", c.isMostRecent(), is(equalTo(true)));
	}

	@Test
	public void criteriaFromFilter_streamDatumFilterCommand_includeStreamAliases() {
		// GIVEN
		StreamDatumFilterCommand f = new StreamDatumFilterCommand();
		f.setIncludeStreamAliases(true);

		// WHEN
		BasicDatumCriteria c = DatumUtils.criteriaFromFilter(f);

		// THEN
		then(c.getIncludeStreamAliases()).as("Include flag copied").isEqualTo(true);
	}

	@Test
	public void criteriaFromFilter_streamDatumFilterCommand_mostRecent_proxy() {
		// GIVEN
		StreamDatumFilterCommand f = new StreamDatumFilterCommand();
		f.setMostRecent(true);

		Filter proxy = filterProxy(f);

		// WHEN
		BasicDatumCriteria c = DatumUtils.criteriaFromFilter(proxy);

		// THEN
		assertThat("Most recent copied", c.isMostRecent(), is(equalTo(true)));
	}

	private Filter filterProxy(Object filterToProxy) {
		SecurityPolicy policy = BasicSecurityPolicy.builder().build();
		SecurityUtils.becomeToken("test", SecurityTokenType.ReadNodeData, 1L, policy);
		Authentication auth = SecurityUtils.getCurrentAuthentication();
		return filterProxy(auth, policy, filterToProxy);
	}

	private Filter filterProxy(Authentication authentication, SecurityPolicy policy,
			Object filterToProxy) {
		SecurityPolicyEnforcer enforcer = new SecurityPolicyEnforcer(policy,
				(authentication != null ? authentication.getPrincipal() : null), filterToProxy,
				new AntPathMatcher(), SecurityPolicyMetadataType.Datum);
		return SecurityPolicyEnforcer.createSecurityPolicyProxy(enforcer);

	}

	@Test
	public void truncateDate_local_hour() {
		// WHEN
		LocalDateTime result = DatumUtils.truncateDate(LocalDateTime.of(2020, 2, 3, 4, 5, 6),
				Aggregation.Hour);

		// THEN
		assertThat("Truncated to hour", result, equalTo(LocalDateTime.of(2020, 2, 3, 4, 0, 0)));
	}

	@Test
	public void truncateDate_local_day() {
		// WHEN
		LocalDateTime result = DatumUtils.truncateDate(LocalDateTime.of(2020, 2, 3, 4, 5, 6),
				Aggregation.Day);

		// THEN
		assertThat("Truncated to hour", result, equalTo(LocalDateTime.of(2020, 2, 3, 0, 0, 0)));
	}

	@Test
	public void truncateDate_local_month() {
		// WHEN
		LocalDateTime result = DatumUtils.truncateDate(LocalDateTime.of(2020, 2, 3, 4, 5, 6),
				Aggregation.Month);

		// THEN
		assertThat("Truncated to hour", result, equalTo(LocalDateTime.of(2020, 2, 1, 0, 0, 0)));
	}

	@Test
	public void truncateDate_local_year() {
		// WHEN
		LocalDateTime result = DatumUtils.truncateDate(LocalDateTime.of(2020, 2, 3, 4, 5, 6),
				Aggregation.Year);

		// THEN
		assertThat("Truncated to hour", result, equalTo(LocalDateTime.of(2020, 1, 1, 0, 0, 0)));
	}

	@Test
	public void truncateDate_local_other() {
		for ( Aggregation agg : EnumSet.complementOf(
				EnumSet.of(Aggregation.Hour, Aggregation.Day, Aggregation.Month, Aggregation.Year)) ) {
			thenIllegalArgumentException()
					.as("Should have thrown IllegalArgumentException for aggregation %s", agg)
					.isThrownBy(
							() -> DatumUtils.truncateDate(LocalDateTime.of(2020, 2, 3, 4, 5, 6), agg));
		}
	}

	@Test
	public void virtualStreamId_1() {
		// WHEN
		UUID id = DatumUtils.virtualStreamId(-1L, "V");

		// THEN
		assertThat("Virtual ID created", id,
				equalTo(UUID.fromString("edeee74b-6334-5692-b280-869bab52d02e")));
	}

	@Test
	public void virtualStreamId_2() {
		// WHEN
		UUID id = DatumUtils.virtualStreamId(123456789L, "A");

		// THEN
		assertThat("Virtual ID created", id,
				equalTo(UUID.fromString("175f1f02-53c5-5984-b5ba-003a90b4ccd0")));
	}

	@Test
	public void virtualStreamId_null() {
		UUID id = DatumUtils.virtualStreamId(0L, "");

		assertThat("Virtual ID created", id,
				equalTo(UUID.fromString("56018153-e1ca-5212-85b6-20b141a3bbf2")));
	}

	@Test
	public void criteriaFromFilter_datumFilterCommand_includeStreamAliases() {
		// GIVEN
		DatumFilterCommand f = new DatumFilterCommand();
		f.setIncludeStreamAliases(true);

		// WHEN
		BasicDatumCriteria c = DatumUtils.criteriaFromFilter(f);

		// THEN
		then(c.getIncludeStreamAliases()).as("Include flag copied").isEqualTo(true);
	}

	@Test
	public void toGeneralNodeDatumAuxiliary_typical() {
		// GIVEN
		final DatumSamples sFinal = new DatumSamples();
		sFinal.putAccumulatingSampleValue("foo", randomInt());
		final DatumSamples sStart = new DatumSamples();
		sStart.putAccumulatingSampleValue("foo", randomInt());
		final GeneralDatumMetadata meta = new GeneralDatumMetadata();
		meta.putInfoValue("foo", randomString());
		final String notes = randomString();
		final DatumAuxiliaryEntity aux = new DatumAuxiliaryEntity(
				new DatumAuxiliaryPK(UUID.randomUUID(), Instant.now(), DatumAuxiliaryType.Reset),
				Instant.now().plusSeconds(1), sFinal, sStart, notes, meta);
		final ObjectDatumStreamMetadata streamMeta = newNodeMeta();

		// WHEN
		final GeneralNodeDatumAuxiliary result = DatumUtils.toGeneralNodeDatumAuxiliary(aux, streamMeta);

		// THEN
		// @formatter:off
		then(result)
			.as("Instance returned")
			.isNotNull()
			.as("PK assigned from stream metadata")
			.returns(new GeneralNodeDatumAuxiliaryPK(streamMeta.getObjectId(), aux.getCreated(), streamMeta.getSourceId(), aux.getType()),
					from(GeneralNodeDatumAuxiliary::getId))
			.as("Notes copied")
			.returns(notes, from(GeneralNodeDatumAuxiliary::getNotes))
			.as("Samples final copied")
			.returns(sFinal, from(GeneralNodeDatumAuxiliary::getSamplesFinal))
			.as("Samples start copied")
			.returns(sStart, from(GeneralNodeDatumAuxiliary::getSamplesStart))
			.as("Metadata copied")
			.returns(meta, from(GeneralNodeDatumAuxiliary::getMeta))
			;
		// @formatter:on
	}

	@Test
	public void toGeneralNodeDatumAuxiliaryFilterMatch_typical() {
		// GIVEN
		final DatumSamples sFinal = new DatumSamples();
		sFinal.putAccumulatingSampleValue("foo", randomInt());
		final DatumSamples sStart = new DatumSamples();
		sStart.putAccumulatingSampleValue("foo", randomInt());
		final GeneralDatumMetadata meta = new GeneralDatumMetadata();
		meta.putInfoValue("foo", randomString());
		final String notes = randomString();
		final DatumAuxiliaryEntity aux = new DatumAuxiliaryEntity(
				new DatumAuxiliaryPK(UUID.randomUUID(), Instant.now(), DatumAuxiliaryType.Reset),
				Instant.now().plusSeconds(1), sFinal, sStart, notes, meta);
		final ObjectDatumStreamMetadata streamMeta = newNodeMeta();
		final ZoneId streamZone = ZoneId.of(streamMeta.getTimeZoneId());

		// WHEN
		final GeneralNodeDatumAuxiliaryFilterMatch result = DatumUtils
				.toGeneralNodeDatumAuxiliaryFilterMatch(aux, streamMeta);

		// THEN
		// @formatter:off
		then(result)
			.as("Instance returned")
			.isNotNull()
			.as("PK assigned from stream metadata")
			.returns(new GeneralNodeDatumAuxiliaryPK(streamMeta.getObjectId(), aux.getCreated(), streamMeta.getSourceId(), aux.getType()),
					from(GeneralNodeDatumAuxiliaryFilterMatch::getId))
			.as("Local date assigned based on stream meta time zone")
			.returns(aux.getCreated().atZone(streamZone).toLocalDate(), from(GeneralNodeDatumAuxiliaryFilterMatch::getLocalDate))
			.as("Local time assigned based on stream meta time zone")
			.returns(aux.getCreated().atZone(streamZone).toLocalTime(), from(GeneralNodeDatumAuxiliaryFilterMatch::getLocalTime))
			.as("Samples final copied")
			.returns(sFinal.getSampleData(), from(GeneralNodeDatumAuxiliaryFilterMatch::getSampleDataFinal))
			.as("Samples start copied")
			.returns(sStart.getSampleData(), from(GeneralNodeDatumAuxiliaryFilterMatch::getSampleDataStart))
			.asInstanceOf(type(GeneralNodeDatumAuxiliaryMatch.class))
			.as("Metadata copied")
			.returns(meta, from(GeneralNodeDatumAuxiliaryMatch::getMeta))
			;
		// @formatter:on
	}

	@Test
	public void toRecordCounts_fifteenMinute() {
		// GIVEN
		final Instant ts = Instant.now().truncatedTo(ChronoUnit.SECONDS);
		final var counts = AuditDatumEntity.datumRecordCounts(ts, 1L, 2L, 3, 4, 5L);

		// WHEN
		DatumRecordCounts result = DatumUtils.toRecordCounts(counts);

		// THEN
		// @formatter:off
		then(result)
			.as("Counts converted")
			.isNotNull()
			.as("Date copied")
			.returns(ts, from(DatumRecordCounts::getDate))
			.as("15 minute count copied")
			.returns(5L, from(DatumRecordCounts::getDatumFifteenMinuteCount))
			.as("Total count includes every level")
			.returns(15L, from(DatumRecordCounts::getDatumTotalCount))
			;
		// @formatter:on
	}

	@Test
	public void toAuditDatumRecordCountsFilterResults_fifteenMinute() {
		// GIVEN
		final Instant ts = Instant.now().truncatedTo(ChronoUnit.SECONDS);
		final AuditDatumRollup rollup = AuditDatumEntityRollup.dailyAuditDatumRollup(1L, "a", ts, 1L, 2L,
				3, 4L, 5L, 6L, 7L, 8L);
		final FilterResults<AuditDatumRollup, DatumPK> results = new BasicFilterResults<>(
				List.of(rollup));

		// WHEN
		FilterResults<AuditDatumRecordCounts, ObjectRecordId> result = DatumUtils
				.toAuditDatumRecordCountsFilterResults(results);

		// THEN
		// @formatter:off
		then(result)
			.as("Results converted")
			.isNotNull()
			.hasSize(1)
			.element(0)
			.as("ID from the rollup")
			.returns(new ObjectRecordId(1L, "a", ts), from(AuditDatumRecordCounts::getId))
			.as("15 minute count copied")
			.returns(8L, from(AuditDatumRecordCounts::getDatumFifteenMinuteCount))
			.as("Total count of the stored levels")
			.returns(1L + 2L + 3L + 8L, from(AuditDatumRecordCounts::getDatumTotalCount))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = ';', nullValues = "null", textBlock = """
			a     ; (/t=a)
			a,b   ; (|(/t=a)(/t=b))
			a,,b  ; (|(/t=a)(/t=b))
			a,    ; (/t=a)
			,     ; null
			' '   ; null
			null  ; null
			""")
	public void generateTagsSearchFilter(@Nullable String tags, @Nullable String expected) {
		// WHEN
		String result = DatumUtils.generateTagsSearchFilter(tags != null ? tags.split(",", -1) : null);

		// THEN
		then(result).as("Filter for the tags that are not blank").isEqualTo(expected);
	}

}
