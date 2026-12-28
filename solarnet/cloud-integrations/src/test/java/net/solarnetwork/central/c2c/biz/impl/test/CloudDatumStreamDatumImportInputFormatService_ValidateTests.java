/* ==================================================================
 * CloudDatumStreamDatumImportInputFormatService_ValidateTests.java - 29/12/2026 9:10:27 am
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

import static net.solarnetwork.central.c2c.biz.impl.CloudDatumStreamDatumImportInputFormatService.DATUM_STREAM_ID_SETTING;
import static net.solarnetwork.central.c2c.biz.impl.CloudDatumStreamDatumImportInputFormatService.END_DATE_SETTING;
import static net.solarnetwork.central.c2c.biz.impl.CloudDatumStreamDatumImportInputFormatService.RETRY_COUNT_SETTING;
import static net.solarnetwork.central.c2c.biz.impl.CloudDatumStreamDatumImportInputFormatService.START_DATE_SETTING;
import static org.assertj.core.api.BDDAssertions.and;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.lenient;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.c2c.biz.CloudDatumStreamService;
import net.solarnetwork.central.c2c.biz.impl.CloudDatumStreamDatumImportInputFormatService;
import net.solarnetwork.central.c2c.dao.CloudDatumStreamConfigurationDao;
import net.solarnetwork.central.c2c.domain.CloudDatumStreamConfiguration;
import net.solarnetwork.central.datum.imp.domain.BasicInputConfiguration;
import net.solarnetwork.central.datum.imp.support.BasicDatumImportResource;
import net.solarnetwork.central.datum.v2.dao.DatumAuxiliaryEntityDao;
import net.solarnetwork.central.datum.v2.dao.DatumStreamMetadataDao;
import net.solarnetwork.domain.datum.ObjectDatumKind;

/**
 * Test cases for the validation of the settings of the
 * {@link CloudDatumStreamDatumImportInputFormatService} class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class CloudDatumStreamDatumImportInputFormatService_ValidateTests {

	private static final Long TEST_USER_ID = 1L;
	private static final Long TEST_DATUM_STREAM_ID = 2L;
	private static final String TEST_SERVICE_ID = "test.service";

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

	@BeforeEach
	public void setup() {
		service = new CloudDatumStreamDatumImportInputFormatService(userEventAppenderBiz, datumStreamDao,
				datumAuxiliaryDao, datumStreamMetadataDao,
				Map.of(TEST_SERVICE_ID, datumStreamService)::get);
	}

	private CloudDatumStreamConfiguration givenDatumStream(ObjectDatumKind kind, String serviceId) {
		final var result = new CloudDatumStreamConfiguration(TEST_USER_ID, TEST_DATUM_STREAM_ID,
				Instant.now(), "Test", serviceId, kind);
		result.setDatumStreamMappingId(3L);
		result.setObjectId(4L);
		result.setSourceId("source");
		// sometimes not used by the reading of data
		lenient().when(datumStreamDao.get(result.getId())).thenReturn(result);
		return result;
	}

	private static BasicInputConfiguration config(@Nullable String key, @Nullable Object value) {
		final Map<String, Object> props = new HashMap<>(4);
		props.put(DATUM_STREAM_ID_SETTING, TEST_DATUM_STREAM_ID.toString());
		props.put(START_DATE_SETTING, "2026-12-01T00:00:00Z");
		props.put(END_DATE_SETTING, "2026-12-02T00:00:00Z");
		if ( key != null ) {
			props.put(key, value);
		}
		final var result = new BasicInputConfiguration(TEST_USER_ID);
		result.setServiceProps(props);
		return result;
	}

	private List<String> validate(BasicInputConfiguration config) {
		final Errors errors = new BeanPropertyBindingResult(config, "import");
		service.validate(config, errors);
		return errors.getAllErrors().stream().map(DefaultMessageSourceResolvable::getDefaultMessage)
				.toList();
	}

	private void thenImportFails(BasicInputConfiguration config) {
		and.thenThrownBy(() -> service.createImportContext(config,
				new BasicDatumImportResource(new ByteArrayResource(new byte[0]), "text/plain"), null))
				.as("Import does not work with the setting").isInstanceOf(RuntimeException.class);
	}

	@Test
	public void valid() {
		// GIVEN
		givenDatumStream(ObjectDatumKind.Node, TEST_SERVICE_ID);

		// THEN
		and.then(validate(config(null, null))).as("Settings supported").isEmpty();
		and.then(validate(config(DATUM_STREAM_ID_SETTING, 2))).as("Number supported").isEmpty();
		and.then(validate(config(RETRY_COUNT_SETTING, "99"))).as("Limited by import").isEmpty();
		and.then(validate(config(RETRY_COUNT_SETTING, ""))).as("Default used").isEmpty();

		// the data source must not be read
		then(datumStreamService).shouldHaveNoInteractions();
		then(datumAuxiliaryDao).shouldHaveNoInteractions();
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`', nullValues = "-",
			textBlock = """
					datumStreamId | -          | The Datum Stream ID setting is required.
					datumStreamId | ``         | The Datum Stream ID setting is required.
					datumStreamId | abc        | The Datum Stream ID setting [abc] is not valid.
					startDate     | -          | The Start Date setting is required.
					startDate     | ``         | The Start Date setting is required.
					startDate     | 2026-12-01 | The Start Date setting [2026-12-01] is not valid. It must be a timestamp such as 2026-01-31T00:00:00Z.
					endDate       | -          | The End Date setting is required.
					endDate       | tomorrow   | The End Date setting [tomorrow] is not valid. It must be a timestamp such as 2026-01-31T00:00:00Z.
					""")
	public void invalid(String key, @Nullable String value, String expected) {
		// GIVEN
		givenDatumStream(ObjectDatumKind.Node, TEST_SERVICE_ID);
		final var config = config(key, value);

		// THEN
		and.then(validate(config)).as("Setting rejected").containsExactly(expected);
		thenImportFails(config);
	}

	@ParameterizedTest
	@CsvSource(textBlock = """
			2026-12-01T00:00:00Z
			2026-11-30T00:00:00Z
			""")
	public void endDate_notAfterStartDate(String endDate) {
		// GIVEN
		givenDatumStream(ObjectDatumKind.Node, TEST_SERVICE_ID);

		// THEN
		and.then(validate(config(END_DATE_SETTING, endDate))).as("Setting rejected")
				.containsExactly("The End Date must be after the Start Date.");
	}

	@Test
	public void retries_notNumber() {
		// GIVEN
		givenDatumStream(ObjectDatumKind.Node, TEST_SERVICE_ID);

		// THEN
		and.then(validate(config(RETRY_COUNT_SETTING, "abc")))
				.as("Setting rejected, instead of using the default value")
				.containsExactly("The Retry Count setting [abc] is not valid.");
	}

	@Test
	public void datumStream_unknown() {
		// GIVEN
		final var config = config(null, null);

		// THEN
		and.then(validate(config)).as("Datum stream rejected")
				.containsExactly("The Datum Stream [2] does not exist.");
		thenImportFails(config);
	}

	@Test
	public void datumStream_incomplete() {
		// GIVEN
		givenDatumStream(ObjectDatumKind.Node, TEST_SERVICE_ID).setObjectId(null);
		final var config = config(null, null);

		// THEN
		and.then(validate(config)).as("Datum stream rejected")
				.containsExactly("The Datum Stream [2] is not fully configured.");
		thenImportFails(config);
	}

	@Test
	public void datumStream_location() {
		// GIVEN
		givenDatumStream(ObjectDatumKind.Location, TEST_SERVICE_ID);
		final var config = config(null, null);

		// THEN
		and.then(validate(config)).as("Datum stream rejected")
				.containsExactly("The Datum Stream [2] is not for a node.");
		thenImportFails(config);
	}

	@Test
	public void datumStream_serviceUnknown() {
		// GIVEN
		givenDatumStream(ObjectDatumKind.Node, "other.service");
		final var config = config(null, null);

		// THEN
		and.then(validate(config)).as("Datum stream rejected")
				.containsExactly("The Datum Stream [2] service ID [other.service] is not supported.");
		thenImportFails(config);
	}

	@Test
	public void severalProblems() {
		// GIVEN
		final var config = new BasicInputConfiguration(TEST_USER_ID);

		// THEN
		// @formatter:off
		and.then(validate(config))
			.as("All problems reported")
			.containsExactly(
				  "The Datum Stream ID setting is required."
				, "The Start Date setting is required."
				, "The End Date setting is required."
			)
			;
		// @formatter:on
		then(datumStreamDao).shouldHaveNoInteractions();
	}

}
