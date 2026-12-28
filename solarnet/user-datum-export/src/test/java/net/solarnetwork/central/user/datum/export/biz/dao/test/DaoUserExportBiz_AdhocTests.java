/* ==================================================================
 * DaoUserExportBiz_AdhocTests.java - 28/12/2026 1:30:00 pm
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

package net.solarnetwork.central.user.datum.export.biz.dao.test;

import static net.solarnetwork.central.domain.UserLongCompositePK.unassignedEntityIdKey;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.thenExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import java.time.Instant;
import java.time.InstantSource;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.security.crypto.encrypt.Encryptors;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.datum.domain.CombiningType;
import net.solarnetwork.central.datum.domain.DatumFilterCommand;
import net.solarnetwork.central.datum.export.biz.DatumExportService;
import net.solarnetwork.central.datum.export.domain.Configuration;
import net.solarnetwork.central.datum.export.domain.DatumExportResource;
import net.solarnetwork.central.datum.export.domain.OutputCompressionType;
import net.solarnetwork.central.datum.export.domain.ScheduleType;
import net.solarnetwork.central.datum.export.standard.CsvDatumExportOutputFormatService;
import net.solarnetwork.central.datum.export.support.BaseDatumExportDestinationService;
import net.solarnetwork.central.user.dao.UserDao;
import net.solarnetwork.central.user.dao.UserNodeDao;
import net.solarnetwork.central.user.datum.export.biz.dao.DaoUserExportBiz;
import net.solarnetwork.central.user.datum.export.biz.dao.DaoUserExportTaskBiz;
import net.solarnetwork.central.user.datum.export.dao.UserAdhocDatumExportTaskInfoDao;
import net.solarnetwork.central.user.datum.export.dao.UserDataConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.UserDatumExportConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.UserDatumExportTaskInfoDao;
import net.solarnetwork.central.user.datum.export.dao.UserDestinationConfigurationDao;
import net.solarnetwork.central.user.datum.export.dao.UserOutputConfigurationDao;
import net.solarnetwork.central.user.datum.export.domain.UserAdhocDatumExportTaskInfo;
import net.solarnetwork.central.user.datum.export.domain.UserDataConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDatumExportConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserDestinationConfiguration;
import net.solarnetwork.central.user.datum.export.domain.UserOutputConfiguration;
import net.solarnetwork.service.ProgressListener;
import net.solarnetwork.settings.SettingSpecifier;

/**
 * Test cases for submitting ad hoc exports with the {@link DaoUserExportBiz}
 * class, which are refused if they cannot work.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoUserExportBiz_AdhocTests {

	private static final Long USER_ID = randomLong();

	private static final CsvDatumExportOutputFormatService OUTPUT = new CsvDatumExportOutputFormatService();

	private static final TestDestinationService DESTINATION = new TestDestinationService();

	private static final String DATES_REQUIRED = "The Export Data Set must have a start date and an end date.";

	private static final String VIRTUAL_IDS = "The Export Data Set does not support virtual node or source IDs.";

	private static final String DATES_ORDER = "The Export Data Set end date must be after the start date.";

	@Mock
	private UserDao userDao;

	@Mock
	private UserNodeDao userNodeDao;

	@Mock
	private UserDatumExportConfigurationDao datumExportConfigDao;

	@Mock
	private UserDataConfigurationDao dataConfigDao;

	@Mock
	private UserDestinationConfigurationDao destinationConfigDao;

	@Mock
	private UserOutputConfigurationDao outputConfigDao;

	@Mock
	private UserDatumExportTaskInfoDao taskDao;

	@Mock
	private UserAdhocDatumExportTaskInfoDao adhocTaskDao;

	private DaoUserExportBiz biz;

	@BeforeEach
	public void setup() {
		biz = new DaoUserExportBiz(InstantSource.system(), userDao, datumExportConfigDao, dataConfigDao,
				destinationConfigDao, outputConfigDao, taskDao, adhocTaskDao,
				new DaoUserExportTaskBiz(taskDao, adhocTaskDao, userNodeDao), Encryptors.noOpText(),
				List.of(OUTPUT), List.of(DESTINATION));
	}

	private static final class TestDestinationService extends BaseDatumExportDestinationService {

		private TestDestinationService() {
			super("test.destination");
		}

		@Override
		public String getDisplayName() {
			return "Test";
		}

		@Override
		public List<SettingSpecifier> getSettingSpecifiers() {
			return List.of();
		}

		@Override
		public void export(Configuration config, Iterable<DatumExportResource> resources,
				Map<String, ?> runtimeProperties,
				ProgressListener<DatumExportService> progressListener) {
			// not used
		}

	}

	private static UserDataConfiguration data(@Nullable DatumFilterCommand filter) {
		final var config = new UserDataConfiguration(unassignedEntityIdKey(USER_ID), Instant.now(),
				randomString(), "");
		config.setFilter(filter);
		return config;
	}

	private static UserOutputConfiguration output(String serviceId) {
		return new UserOutputConfiguration(unassignedEntityIdKey(USER_ID), Instant.now(), randomString(),
				serviceId, OutputCompressionType.None);
	}

	private static UserDestinationConfiguration destination(String serviceId) {
		return new UserDestinationConfiguration(unassignedEntityIdKey(USER_ID), Instant.now(),
				randomString(), serviceId);
	}

	private static DatumFilterCommand dates(@Nullable Instant start, @Nullable Instant end,
			@Nullable LocalDateTime localStart, @Nullable LocalDateTime localEnd) {
		final var filter = new DatumFilterCommand();
		filter.setStartDate(start);
		filter.setEndDate(end);
		filter.setLocalStartDate(localStart);
		filter.setLocalEndDate(localEnd);
		return filter;
	}

	private static DatumFilterCommand virtualIds(@Nullable String nodeIdMap,
			@Nullable String sourceIdMap) {
		final var filter = dates(START, END, null, null);
		filter.setCombiningType(CombiningType.Sum);
		filter.setNodeIdMaps(nodeIdMap != null ? new String[] { nodeIdMap } : null);
		filter.setSourceIdMaps(sourceIdMap != null ? new String[] { sourceIdMap } : null);
		return filter;
	}

	/** Get an export that works. */
	private static UserDatumExportConfiguration export() {
		final var export = new UserDatumExportConfiguration(unassignedEntityIdKey(USER_ID),
				Instant.now(), randomString(), ScheduleType.Adhoc, 0, null);
		export.setUserDataConfiguration(data(dates(START, END, null, null)));
		export.setUserOutputConfiguration(output(OUTPUT.getId()));
		export.setUserDestinationConfiguration(destination(DESTINATION.getId()));
		return export;
	}

	private static final Instant START = Instant.parse("2026-12-01T00:00:00Z");
	private static final Instant END = Instant.parse("2026-12-02T00:00:00Z");
	private static final LocalDateTime LOCAL_START = LocalDateTime.parse("2026-12-01T00:00");
	private static final LocalDateTime LOCAL_END = LocalDateTime.parse("2026-12-02T00:00");

	private static Arguments change(String name, Consumer<UserDatumExportConfiguration> change,
			String... errors) {
		return Arguments.of(Named.of(name, change), List.of(errors));
	}

	private static Stream<Arguments> completeExports() {
		// @formatter:off
		return Stream.of(
				change("dates", _ -> {}),
				change("local dates", e -> e.setUserDataConfiguration(data(dates(null, null, LOCAL_START, LOCAL_END)))),
				change("combining type without virtual IDs",
						e -> e.setUserDataConfiguration(data(virtualIds(null, null))))
				);
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("completeExports")
	public void submit(Consumer<UserDatumExportConfiguration> change, List<String> errors) {
		// GIVEN
		final var export = export();
		change.accept(export);
		final UUID taskId = UUID.randomUUID();
		given(userNodeDao.findNodeIdsForUser(USER_ID)).willReturn(Set.of(randomLong()));
		given(adhocTaskDao.save(any())).willReturn(taskId);

		// WHEN
		final UserAdhocDatumExportTaskInfo result = biz.saveAdhocDatumExportTaskForConfiguration(export);

		// THEN
		and.then(result.getId()).as("Task saved").isEqualTo(taskId);
	}

	private static Stream<Arguments> incompleteExports() {
		// @formatter:off
		return Stream.of(
				change("no data configuration", e -> e.setUserDataConfiguration(null), DATES_REQUIRED),
				change("no filter", e -> e.setUserDataConfiguration(data(null)), DATES_REQUIRED),
				change("no dates", e -> e.setUserDataConfiguration(data(new DatumFilterCommand())), DATES_REQUIRED),
				change("no end date", e -> e.setUserDataConfiguration(data(dates(START, null, null, null))),
						DATES_REQUIRED),
				change("no start date", e -> e.setUserDataConfiguration(data(dates(null, END, null, null))),
						DATES_REQUIRED),
				change("start date and local end date", e -> e.setUserDataConfiguration(data(dates(START, null, null, LOCAL_END))),
						DATES_REQUIRED),
				change("end date before start date",
						e -> e.setUserDataConfiguration(data(dates(END, START, null, null))), DATES_ORDER),
				change("end date same as start date",
						e -> e.setUserDataConfiguration(data(dates(START, START, null, null))), DATES_ORDER),
				change("local end date before local start date",
						e -> e.setUserDataConfiguration(data(dates(null, null, LOCAL_END, LOCAL_START))),
						DATES_ORDER),
				change("local end date same as local start date",
						e -> e.setUserDataConfiguration(data(dates(null, null, LOCAL_START, LOCAL_START))),
						DATES_ORDER),
				change("one of two date ranges wrong", e -> e.setUserDataConfiguration(
						data(dates(START, END, LOCAL_END, LOCAL_START))), DATES_ORDER),
				change("virtual source IDs", e -> e.setUserDataConfiguration(
						data(virtualIds(null, "V:/a,/b"))), VIRTUAL_IDS),
				change("virtual node IDs", e -> e.setUserDataConfiguration(
						data(virtualIds("1:2,3", null))), VIRTUAL_IDS),
				change("no output", e -> e.setUserOutputConfiguration(null),
						"The Export Format is required."),
				change("no output service", e -> e.setUserOutputConfiguration(output("")),
						"The Export Format service ID is required."),
				change("unsupported output service", e -> e.setUserOutputConfiguration(output("nope")),
						"The Export Format service ID [nope] is not supported."),
				change("destination service as output", e -> e.setUserOutputConfiguration(output(DESTINATION.getId())),
						"The Export Format service ID [test.destination] is not supported."),
				change("no destination", e -> e.setUserDestinationConfiguration(null),
						"The Export Destination is required."),
				change("no destination service", e -> e.setUserDestinationConfiguration(destination("")),
						"The Export Destination service ID is required."),
				change("unsupported destination service", e -> e.setUserDestinationConfiguration(destination("nope")),
						"The Export Destination service ID [nope] is not supported."),
				change("nothing", e -> {
					e.setUserDataConfiguration(null);
					e.setUserOutputConfiguration(null);
					e.setUserDestinationConfiguration(null);
				}, DATES_REQUIRED, "The Export Format is required.",
						"The Export Destination is required.")
				);
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("incompleteExports")
	public void submit_incomplete(Consumer<UserDatumExportConfiguration> change, List<String> errors) {
		// GIVEN
		final var export = export();
		change.accept(export);

		// WHEN
		thenRefused(export, errors);
	}

	@Test
	public void submit_noNodes() {
		// GIVEN
		given(userNodeDao.findNodeIdsForUser(USER_ID)).willReturn(Set.of());

		// WHEN
		thenRefused(export(), List.of("The account has no nodes to export datum from."));
	}

	private void thenRefused(UserDatumExportConfiguration export, List<String> errors) {
		// @formatter:off
		thenExceptionOfType(ValidationException.class)
			.as("An export that cannot work is refused")
			.isThrownBy(() -> biz.saveAdhocDatumExportTaskForConfiguration(export))
			.extracting(ValidationException::getErrors)
			.isNotNull()
			.satisfies(e -> and.then(e.getAllErrors())
				.as("Every problem is reported")
				.extracting(DefaultMessageSourceResolvable::getDefaultMessage)
				.containsExactlyElementsOf(errors)
			)
			;
		// @formatter:on
		then(adhocTaskDao).should(never()).save(any());
	}

}
