/* ==================================================================
 * CloudDatumStreamDatumImportInputFormatService_PreviewTests.java - 29/12/2026 6:15:44 pm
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

package net.solarnetwork.central.c2c.biz.impl.test;

import static java.time.Instant.now;
import static net.solarnetwork.central.c2c.biz.impl.CloudDatumStreamDatumImportInputFormatService.DATUM_STREAM_ID_SETTING;
import static net.solarnetwork.central.c2c.biz.impl.CloudDatumStreamDatumImportInputFormatService.END_DATE_SETTING;
import static net.solarnetwork.central.c2c.biz.impl.CloudDatumStreamDatumImportInputFormatService.START_DATE_SETTING;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.c2c.biz.CloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.CloudDatumStreamDatumImportInputFormatService;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamConfigurationDao;
import net.solarnetwork.central.c2c.domain.BasicCloudDatumStreamQueryResult;
import net.solarnetwork.central.c2c.domain.BasicQueryFilter;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.datum.domain.DatumValidationType;
import net.solarnetwork.central.datum.domain.GeneralNodeDatum;
import net.solarnetwork.central.datum.imp.biz.DatumImportInputFormatService.ImportContext;
import net.solarnetwork.central.datum.imp.domain.BasicInputConfiguration;
import net.solarnetwork.central.datum.imp.support.BasicDatumImportResource;
import net.solarnetwork.central.datum.support.DatumUtils;
import net.solarnetwork.central.datum.v2.dao.DatumAuxiliaryEntityDao;
import net.solarnetwork.central.datum.v2.dao.DatumStreamMetadataDao;
import net.solarnetwork.central.datum.v2.domain.DatumAuxiliary;
import net.solarnetwork.central.domain.ObjectDatumStreamMetadataId;
import net.solarnetwork.domain.datum.Datum;
import net.solarnetwork.domain.datum.DatumAuxiliaryRecord;
import net.solarnetwork.domain.datum.DatumId;
import net.solarnetwork.domain.datum.DatumSamples;
import net.solarnetwork.domain.datum.GeneralDatum;
import net.solarnetwork.domain.datum.ObjectDatumKind;

/**
 * Test cases for previews with the
 * {@link CloudDatumStreamDatumImportInputFormatService} class, compared to
 * imports.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class CloudDatumStreamDatumImportInputFormatService_PreviewTests {

	private static final Long TEST_USER_ID = randomLong();
	private static final String TEST_SERVICE_ID = randomString();
	private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");

	@Mock
	private CloudDatumStreamConfigurationDao datumStreamDao;

	@Mock
	private CloudDatumStreamService datumStreamService;

	@Mock
	private DatumAuxiliaryEntityDao datumAuxiliaryDao;

	@Mock
	private UserEventAppenderBiz userEventAppenderBiz;

	@Mock
	private DatumStreamMetadataDao datumStreamMetadataDao;

	private CloudDatumStreamDatumImportInputFormatService service;
	private BasicInputConfiguration config;
	private List<Datum> cloudDatum;

	/**
	 * Setup a stream with two pages of data, that both have generated auxiliary
	 * records, and old generated records to replace.
	 */
	@BeforeEach
	public void setup() {
		service = new CloudDatumStreamDatumImportInputFormatService(userEventAppenderBiz, datumStreamDao,
				datumAuxiliaryDao, datumStreamMetadataDao,
				Map.of(TEST_SERVICE_ID, datumStreamService)::get);

		final var stream = new CloudDatumStreamConfiguration(TEST_USER_ID, randomLong(), now(),
				randomString(), TEST_SERVICE_ID, ObjectDatumKind.Node);
		stream.setDatumStreamMappingId(randomLong());
		stream.setObjectId(randomLong());
		stream.setSourceId(randomString());
		given(datumStreamDao.get(stream.getId())).willReturn(stream);

		final Instant middle = START.plus(Duration.ofDays(1));
		final Instant end = START.plus(Duration.ofDays(2));
		config = new BasicInputConfiguration(TEST_USER_ID);
		config.setServiceProps(Map.of(DATUM_STREAM_ID_SETTING, stream.getConfigId(), START_DATE_SETTING,
				START.toString(), END_DATE_SETTING, end.toString()));

		cloudDatum = List.of(datum(stream, START), datum(stream, middle));
		given(datumStreamService.datum(same(stream), any()))
				.willReturn(new BasicCloudDatumStreamQueryResult(BasicQueryFilter.ofRange(START, middle),
						BasicQueryFilter.ofRange(middle, end), List.of(cloudDatum.get(0)),
						generatedRecords(cloudDatum.get(0))))
				.willReturn(new BasicCloudDatumStreamQueryResult(BasicQueryFilter.ofRange(middle, end),
						null, List.of(cloudDatum.get(1)), generatedRecords(cloudDatum.get(1))));

		// only an import should need these
		lenient().when(datumStreamService.datumStreamSourceIds(stream))
				.thenReturn(Set.of(stream.getSourceId()));
		lenient().when(datumAuxiliaryDao.deleteFiltered(any())).thenReturn(1L);
		lenient().when(datumStreamMetadataDao.findDatumStreamMetadataIds(any()))
				.thenReturn(List.of(new ObjectDatumStreamMetadataId(UUID.randomUUID(),
						ObjectDatumKind.Node, stream.getObjectId(), stream.getSourceId())));
	}

	private static Datum datum(CloudDatumStreamConfiguration stream, Instant ts) {
		return new GeneralDatum(DatumId.nodeId(stream.getObjectId(), stream.getSourceId(), ts),
				new DatumSamples());
	}

	private static List<DatumAuxiliaryRecord> generatedRecords(Datum datum) {
		return DatumAuxiliary.createTimeGapValidationRecords(DatumValidationType.TimeGap.getKey(),
				"/foo/bar/prop/val", null, null, datum.getTimestamp().minus(Duration.ofDays(2)),
				Duration.ofDays(1), ((GeneralDatum) datum).datumIdent());
	}

	private static List<GeneralNodeDatum> read(ImportContext context) throws IOException {
		final var result = new ArrayList<GeneralNodeDatum>(2);
		try (context) {
			context.forEach(result::add);
		}
		return result;
	}

	private static BasicDatumImportResource emptyResource() {
		return new BasicDatumImportResource(new ByteArrayResource(new byte[0]),
				"application/octet-stream");
	}

	private void thenAllDatum(List<GeneralNodeDatum> result) {
		// @formatter:off
		and.then(result)
			.as("Datum of all pages returned")
			.isEqualTo(cloudDatum.stream().map(DatumUtils::convertGeneralDatum).toList())
			;
		// @formatter:on
	}

	@Test
	public void preview_noSideEffects() throws IOException {
		// GIVEN
		final var progress = new ArrayList<Double>(4);

		// WHEN
		final List<GeneralNodeDatum> result = read(service.createPreviewContext(config, emptyResource(),
				(_, amountComplete) -> progress.add(amountComplete)));

		// THEN
		thenAllDatum(result);
		and.then(progress).as("Progress reported, for the estimated count").containsExactly(0.5, 1.0);

		then(datumAuxiliaryDao).shouldHaveNoInteractions();
		then(datumStreamMetadataDao).shouldHaveNoInteractions();
		then(userEventAppenderBiz).shouldHaveNoInteractions();
	}

	@Test
	public void import_replacesGeneratedRecords() throws IOException {
		// WHEN
		final List<GeneralNodeDatum> result = read(
				service.createImportContext(config, emptyResource(), null));

		// THEN
		thenAllDatum(result);

		// one time per page
		then(datumAuxiliaryDao).should(times(2)).deleteFiltered(any());
		then(userEventAppenderBiz).should(times(2)).addEvent(any(), any());

		// two records per page
		then(datumAuxiliaryDao).should(times(4)).save(any());
	}

}
