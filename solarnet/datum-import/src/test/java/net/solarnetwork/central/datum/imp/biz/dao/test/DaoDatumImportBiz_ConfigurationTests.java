/* ==================================================================
 * DaoDatumImportBiz_ConfigurationTests.java - 29/12/2026 8:52:40 am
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

package net.solarnetwork.central.datum.imp.biz.dao.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.BDDAssertions.and;
import static org.assertj.core.api.BDDAssertions.catchThrowableOfType;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.InstanceOfAssertFactories.throwable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.lenient;
import static org.springframework.security.core.authority.AuthorityUtils.createAuthorityList;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.stream.StreamSupport;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.security.core.userdetails.User;
import org.springframework.validation.Errors;
import net.solarnetwork.central.ValidationException;
import net.solarnetwork.central.biz.UserEventAppenderBiz;
import net.solarnetwork.central.dao.SecurityTokenDao;
import net.solarnetwork.central.dao.SolarNodeOwnershipDao;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumComponents;
import net.solarnetwork.central.datum.domain.GeneralNodeDatumPK;
import net.solarnetwork.central.datum.imp.biz.DatumImportValidationException;
import net.solarnetwork.central.datum.imp.biz.dao.DaoDatumImportBiz;
import net.solarnetwork.central.datum.imp.dao.DatumImportJobInfoDao;
import net.solarnetwork.central.datum.imp.domain.BasicConfiguration;
import net.solarnetwork.central.datum.imp.domain.BasicDatumImportPreviewRequest;
import net.solarnetwork.central.datum.imp.domain.BasicDatumImportRequest;
import net.solarnetwork.central.datum.imp.domain.BasicInputConfiguration;
import net.solarnetwork.central.datum.imp.domain.DatumImportJobInfo;
import net.solarnetwork.central.datum.imp.domain.DatumImportResult;
import net.solarnetwork.central.datum.imp.domain.DatumImportState;
import net.solarnetwork.central.datum.imp.domain.InputConfiguration;
import net.solarnetwork.central.datum.imp.standard.BasicCsvDatumImportInputFormatService;
import net.solarnetwork.central.datum.imp.support.BasicDatumImportResource;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.domain.BasicSolarNodeOwnership;
import net.solarnetwork.central.domain.SolarNodeOwnership;
import net.solarnetwork.central.domain.UserUuidPK;
import net.solarnetwork.central.security.AuthenticatedToken;
import net.solarnetwork.central.security.SecurityTokenType;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.BasicSecurityPolicy;

/**
 * Test cases for the validation of job configurations by the
 * {@link DaoDatumImportBiz} class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class DaoDatumImportBiz_ConfigurationTests {

	private static final Long TEST_USER_ID = -1L;
	private static final Long TEST_NODE_ID = -2L;
	private static final String TEST_TOKEN_ID = "test.token";
	private static final String SERVICE_ID = new BasicCsvDatumImportInputFormatService().getId();

	private static final String INPUT_REQUIRED = "The Input Format is required.";
	private static final String SERVICE_REQUIRED = "The Input Format service ID is required.";
	private static final String SERVICE_UNSUPPORTED = "The Input Format service ID [foo.bar] is not supported.";
	private static final String TIME_ZONE_UNSUPPORTED = "The time zone [Foo/Bar] is not supported.";

	@TempDir
	private Path workDir;

	@Mock
	private UserEventAppenderBiz userEventAppenderBiz;

	@Mock
	private TaskScheduler scheduler;

	@Mock
	private AsyncTaskExecutor executor;

	@Mock
	private SolarNodeOwnershipDao nodeOwnershipDao;

	@Mock
	private SecurityTokenDao securityTokenDao;

	@Mock
	private DatumImportJobInfoDao jobInfoDao;

	@Mock
	private DatumEntityDao datumDao;

	@Mock
	private Future<DatumImportResult> future;

	@Captor
	private ArgumentCaptor<Callable<DatumImportResult>> taskCaptor;

	private DaoDatumImportBiz biz;

	@BeforeEach
	public void setup() {
		biz = new DaoDatumImportBiz(Clock.systemUTC(), userEventAppenderBiz, scheduler, executor,
				nodeOwnershipDao, securityTokenDao, jobInfoDao, datumDao);
		biz.setWorkDirectory(workDir.toFile());
		biz.setInputServices(List.of(new BasicCsvDatumImportInputFormatService()));
		lenient().when(nodeOwnershipDao.ownershipsForUserId(TEST_USER_ID))
				.thenReturn(new SolarNodeOwnership[] { new BasicSolarNodeOwnership(TEST_NODE_ID,
						TEST_USER_ID, "NZ", ZoneOffset.UTC, false, false) });
	}

	private static BasicConfiguration config(@Nullable InputConfiguration input) {
		final var result = new BasicConfiguration("Test", true);
		result.setInputConfiguration(input);
		return result;
	}

	private static BasicInputConfiguration input(@Nullable String serviceIdentifier,
			@Nullable String timeZoneId) {
		// no user ID, as if saved by a job
		final var result = new BasicInputConfiguration();
		result.setServiceIdentifier(serviceIdentifier);
		result.setTimeZoneId(timeZoneId);
		return result;
	}

	private void submit(BasicConfiguration config) throws Exception {
		biz.submitDatumImportRequest(new BasicDatumImportRequest(config, TEST_USER_ID),
				new BasicDatumImportResource(new ByteArrayResource("a".getBytes(UTF_8)), "text/csv"));
	}

	private void thenRejected(BasicConfiguration config, String... messages) {
		final ValidationException submitted = catchThrowableOfType(ValidationException.class,
				() -> submit(config));
		final ValidationException updated = catchThrowableOfType(ValidationException.class,
				() -> biz.updateDatumImportJobConfigurationForUser(TEST_USER_ID,
						UUID.randomUUID().toString(), config));

		// @formatter:off
		for ( ValidationException e : new ValidationException[] {submitted, updated} ) {
			and.then(e)
				.as("Configuration refused")
				.isNotNull()
				.as("Problems are the message")
				.hasMessage(String.join(" ", messages))
				;
			and.then(e.getErrors().getAllErrors())
				.extracting(DefaultMessageSourceResolvable::getDefaultMessage)
				.as("Problems reported")
				.containsExactly(messages)
				;
		}
		and.then(workDir)
			.as("Data not kept")
			.isEmptyDirectory()
			;
		// @formatter:on
		then(jobInfoDao).shouldHaveNoInteractions();
	}

	@Test
	public void noInputConfiguration() {
		thenRejected(config(null), INPUT_REQUIRED);
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "", " " })
	public void noService(@Nullable String serviceIdentifier) {
		thenRejected(config(input(serviceIdentifier, "UTC")), SERVICE_REQUIRED);
	}

	@Test
	public void unknownService() {
		thenRejected(config(input("foo.bar", "UTC")), SERVICE_UNSUPPORTED);
	}

	@Test
	public void noServicesAvailable() {
		biz.setInputServices(null);
		thenRejected(config(input("foo.bar", "UTC")), SERVICE_UNSUPPORTED);
	}

	@Test
	public void rejectedByService() {
		final var input = input(SERVICE_ID, "Foo/Bar");
		input.setServiceProps(Map.of("nodeIdColumn", "0"));
		thenRejected(config(input), "The Node Column setting [0] is not valid.", TIME_ZONE_UNSUPPORTED);
	}

	@Test
	public void serviceValidatesWithUserId() throws Exception {
		// GIVEN
		final List<Long> userIds = new ArrayList<>(1);
		biz.setInputServices(List.of(new BasicCsvDatumImportInputFormatService() {

			@Override
			public void validate(InputConfiguration config, Errors errors) {
				userIds.add(config.getUserId());
			}
		}));

		// WHEN
		submit(config(input(SERVICE_ID, null)));

		// THEN
		and.then(userIds).as("Validated for the owner of the job").containsExactly(TEST_USER_ID);
	}

	@Test
	public void supported() throws Exception {
		// GIVEN
		final var config = config(input(SERVICE_ID, "UTC"));

		// WHEN
		submit(config);
		biz.updateDatumImportJobConfigurationForUser(TEST_USER_ID, UUID.randomUUID().toString(), config);

		// THEN
		then(jobInfoDao).should().save(any());
		then(jobInfoDao).should().updateJobConfiguration(any(), any(), any());
	}

	private DatumImportJobInfo givenJob(DatumImportState state, BasicConfiguration config, String data)
			throws Exception {
		final var id = new UserUuidPK(TEST_USER_ID, UUID.randomUUID());
		final var info = new DatumImportJobInfo(id, Instant.now());
		info.setConfig(config);
		info.setImportState(state);
		given(jobInfoDao.get(id)).willReturn(info);
		Files.writeString(new File(workDir.toFile(), TEST_USER_ID + "-" + id.getUuid()).toPath(), data);
		return info;
	}

	private Throwable previewFailure(BasicConfiguration config) throws Exception {
		final DatumImportJobInfo info = givenJob(DatumImportState.Staged, config, "");
		final var preview = biz.previewStagedImportRequest(
				new BasicDatumImportPreviewRequest(TEST_USER_ID, info.id().getUuid().toString(), 10));
		return catchThrowableOfType(ExecutionException.class, preview::get).getCause();
	}

	@Test
	public void preview_savedBeforeValidation() throws Exception {
		// @formatter:off
		and.then(previewFailure(config(null)))
			.as("Missing input is a validation error")
			.isInstanceOf(ValidationException.class)
			.hasMessage(INPUT_REQUIRED)
			;
		and.then(previewFailure(config(input("foo.bar", "UTC"))))
			.as("Unknown service is a validation error")
			.isInstanceOf(ValidationException.class)
			.hasMessage(SERVICE_UNSUPPORTED)
			.asInstanceOf(throwable(ValidationException.class))
			.returns(1, from(e -> e.getErrors().getErrorCount()))
			;
		and.then(previewFailure(config(input(SERVICE_ID, "Foo/Bar"))))
			.as("Unknown time zone is a validation error")
			.isInstanceOf(ValidationException.class)
			.hasMessage(TIME_ZONE_UNSUPPORTED)
			;
		// @formatter:on
	}

	private DatumImportResult perform(BasicConfiguration config) throws Exception {
		final DatumImportJobInfo info = givenJob(DatumImportState.Claimed, config, "");
		given(executor.submit(ArgumentMatchers.<Callable<DatumImportResult>> any())).willReturn(future);
		biz.performImport(info.id());
		then(executor).should(atLeastOnce()).submit(taskCaptor.capture());
		return taskCaptor.getValue().call();
	}

	@Test
	public void perform_savedBeforeValidation() throws Exception {
		// @formatter:off
		and.then(perform(config(null)))
			.returns(false, from(DatumImportResult::isSuccess))
			.as("Message says what is missing")
			.returns(INPUT_REQUIRED, from(DatumImportResult::getMessage))
			;
		and.then(perform(config(input("foo.bar", "UTC"))))
			.returns(false, from(DatumImportResult::isSuccess))
			.as("Message says what is not supported")
			.returns(SERVICE_UNSUPPORTED, from(DatumImportResult::getMessage))
			;
		and.then(perform(config(input(SERVICE_ID, "Foo/Bar"))))
			.returns(false, from(DatumImportResult::isSuccess))
			.as("Message says what is not supported")
			.returns(TIME_ZONE_UNSUPPORTED, from(DatumImportResult::getMessage))
			;
		// @formatter:on
		then(datumDao).shouldHaveNoInteractions();
	}

	private Future<FilterResults<GeneralNodeDatumComponents, GeneralNodeDatumPK>> previewWithSourcePolicy(
			String... sourceIds) throws Exception {
		final var policy = BasicSecurityPolicy.builder().withSourceIds(Set.of("/A/**")).build();
		given(securityTokenDao.securityTokenForId(TEST_TOKEN_ID)).willReturn(new AuthenticatedToken(
				new User(TEST_TOKEN_ID, "secret", createAuthorityList("ROLE_USER")),
				SecurityTokenType.User, TEST_USER_ID, policy));

		final var data = new StringBuilder("node,source,date,i,a\n");
		for ( String sourceId : sourceIds ) {
			data.append(
					"%d,%s,2026-12-01 01:00:00,\"{\"\"w\"\":1}\",\n".formatted(TEST_NODE_ID, sourceId));
		}
		final DatumImportJobInfo info = givenJob(DatumImportState.Staged,
				config(input(SERVICE_ID, "UTC")), data.toString());
		info.setTokenId(TEST_TOKEN_ID);
		return biz.previewStagedImportRequest(
				new BasicDatumImportPreviewRequest(TEST_USER_ID, info.id().getUuid().toString(), 10));
	}

	@Test
	public void preview_sourceNotAllowedByTokenPolicy() throws Exception {
		// GIVEN
		final var preview = previewWithSourcePolicy("/A/1", "/B/1");

		// THEN
		and.thenThrownBy(preview::get).as("Source outside the policy of the token that saved the job")
				.cause().isInstanceOf(DatumImportValidationException.class)
				.hasMessage("Import not allowed for source /B/1");
	}

	@Test
	public void preview_sourcesAllowedByTokenPolicy() throws Exception {
		// GIVEN
		final var preview = previewWithSourcePolicy("/A/1", "/A/2/3");

		// THEN
		and.then(StreamSupport.stream(preview.get().spliterator(), false))
				.extracting(GeneralNodeDatumComponents::getSourceId).as("Allowed sources previewed")
				.containsExactly("/A/1", "/A/2/3");
	}

}
