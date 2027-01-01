/* ==================================================================
 * DaoUserDnp3BizTests.java - 7/08/2023 12:44:07 pm
 *
 * Copyright 2023 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.dnp3.biz.dao.test;

import static java.util.Arrays.asList;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.central.test.CommonTestUtils.randomString;
import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenIllegalArgumentException;
import static org.assertj.core.api.BDDAssertions.thenThrownBy;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.assertj.core.api.ThrowingConsumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.dao.DataAccessResourceFailureException;
import net.solarnetwork.central.dnp3.dao.BasicFilter;
import net.solarnetwork.central.dnp3.dao.CertificateFilter;
import net.solarnetwork.central.dnp3.dao.ServerAuthConfigurationDao;
import net.solarnetwork.central.dnp3.dao.ServerConfigurationDao;
import net.solarnetwork.central.dnp3.dao.ServerControlConfigurationDao;
import net.solarnetwork.central.dnp3.dao.ServerDataPointFilter;
import net.solarnetwork.central.dnp3.dao.ServerFilter;
import net.solarnetwork.central.dnp3.dao.ServerMeasurementConfigurationDao;
import net.solarnetwork.central.dnp3.dao.TrustedIssuerCertificateDao;
import net.solarnetwork.central.dnp3.domain.ControlType;
import net.solarnetwork.central.dnp3.domain.MeasurementType;
import net.solarnetwork.central.dnp3.domain.ServerAuthConfiguration;
import net.solarnetwork.central.dnp3.domain.ServerConfiguration;
import net.solarnetwork.central.dnp3.domain.ServerControlConfiguration;
import net.solarnetwork.central.dnp3.domain.ServerMeasurementConfiguration;
import net.solarnetwork.central.dnp3.domain.TrustedIssuerCertificate;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserLongIntegerCompositePK;
import net.solarnetwork.central.domain.UserLongStringCompositePK;
import net.solarnetwork.central.domain.UserStringCompositePK;
import net.solarnetwork.central.security.AuthorizationException;
import net.solarnetwork.central.security.AuthorizationException.Reason;
import net.solarnetwork.central.security.CertificateUtils;
import net.solarnetwork.central.user.dnp3.biz.dao.DaoUserDnp3Biz;
import net.solarnetwork.central.user.dnp3.domain.ServerAuthConfigurationInput;
import net.solarnetwork.central.user.dnp3.domain.ServerConfigurations;
import net.solarnetwork.central.user.dnp3.domain.ServerControlConfigurationInput;
import net.solarnetwork.central.user.dnp3.domain.ServerMeasurementConfigurationInput;
import net.solarnetwork.central.user.dnp3.support.test.ServerConfigurationsCsvParserTests;
import net.solarnetwork.central.web.WebUtils;
import net.solarnetwork.dao.BasicFilterResults;
import net.solarnetwork.dao.Entity;
import net.solarnetwork.pki.bc.BCCertificateService;

/**
 * Test cases for the {@link DaoUserDnp3Biz} class.
 *
 * @author matt
 * @version 1.1
 */
@ExtendWith(MockitoExtension.class)
public class DaoUserDnp3BizTests {

	private static final String TEST_CA_DN = "CN=Test CA, OU=CA, O=Test Org";
	private static final String TEST_DN_TEMPLATE = "CN=%s %d, O=Test Org";

	@Mock
	private TrustedIssuerCertificateDao trustedCertDao;

	@Mock
	private ServerConfigurationDao serverDao;

	@Mock
	private ServerAuthConfigurationDao serverAuthDao;

	@Mock
	private ServerMeasurementConfigurationDao serverMeasurementDao;

	@Mock
	private ServerControlConfigurationDao serverControlDao;

	@Mock
	private ResourceLoader resourceLoader;

	@Captor
	private ArgumentCaptor<TrustedIssuerCertificate> trustedCertCaptor;

	@Captor
	private ArgumentCaptor<ServerMeasurementConfiguration> measurementConfigurationsCaptor;

	@Captor
	private ArgumentCaptor<ServerControlConfiguration> controlConfigurationsCaptor;

	@Captor
	private ArgumentCaptor<ServerDataPointFilter> serverDataPointFilterCaptor;

	private KeyPairGenerator keyGen;
	private BCCertificateService certService;
	private KeyPair caKey;
	private X509Certificate caCert;

	private DaoUserDnp3Biz service;

	@BeforeEach
	public void setup() {
		try {
			keyGen = KeyPairGenerator.getInstance("RSA");
		} catch ( NoSuchAlgorithmException e ) {
			throw new RuntimeException(e);
		}
		keyGen.initialize(2048, new SecureRandom());
		caKey = keyGen.generateKeyPair();
		certService = new BCCertificateService();
		caCert = certService.generateCertificationAuthorityCertificate(TEST_CA_DN, caKey.getPublic(),
				caKey.getPrivate());

		service = new DaoUserDnp3Biz(InstantSource.system(), trustedCertDao, serverDao, serverAuthDao,
				serverMeasurementDao, serverControlDao, resourceLoader);
	}

	private X509Certificate[] generateCertificates(String name, int start, int count) {
		X509Certificate[] result = new X509Certificate[count];
		for ( int i = start, max = start + count; i < max; i++ ) {
			KeyPair clientKey = keyGen.generateKeyPair();
			X509Certificate clientCert = certService.generateCertificate(
					TEST_DN_TEMPLATE.formatted(name, i), clientKey.getPublic(), clientKey.getPrivate());
			String clientCsr = certService.generatePKCS10CertificateRequestString(clientCert,
					clientKey.getPrivate());
			result[i - start] = certService.signCertificate(clientCsr, caCert, caKey.getPrivate());

		}
		return result;
	}

	/** Set the server of an account up as one that exists. */
	private void givenServer(Long userId, Long serverId) {
		final var pk = new UserLongCompositePK(userId, serverId);
		given(serverDao.get(pk)).willReturn(new ServerConfiguration(pk, Instant.now(), randomString()));
	}

	@Test
	public void importCerts() {
		// GIVEN
		final Long userId = UUID.randomUUID().getMostSignificantBits();
		final int count = 3;
		final X509Certificate[] certs = generateCertificates("Test Client", 1, count);

		final Map<UserStringCompositePK, TrustedIssuerCertificate> stored = new HashMap<>(count);
		given(trustedCertDao.save(any())).will(i -> {
			final var cert = i.getArgument(0, TrustedIssuerCertificate.class);
			stored.put(cert.getId(), cert);
			return cert.getId();
		});
		given(trustedCertDao.get(any()))
				.will(i -> stored.get(i.getArgument(0, UserStringCompositePK.class)));

		// WHEN
		Collection<TrustedIssuerCertificate> result = service.saveTrustedIssuerCertificates(userId,
				certs);

		// THEN
		// @formatter:off
		then(result).as("Results returned").hasSize(count)
			.extracting(TrustedIssuerCertificate::getSubjectDn)
			.as("Subject DNs from import certificates")
			.contains(Arrays.stream(certs).map(CertificateUtils::canonicalSubjectDn).toArray(String[]::new))
			;

		then(result).extracting(TrustedIssuerCertificate::getUserId)
			.as("User ID set")
			.containsExactly(userId, userId, userId)
			;

		verify(trustedCertDao, times(3)).save(trustedCertCaptor.capture());

		then(trustedCertCaptor.getAllValues())
			.as("Persisted certificates same as returned")
			.containsExactlyElementsOf(result);
		// @formatter:on
	}

	@Test
	public void importCerts_existing() {
		// GIVEN
		final Long userId = randomLong();
		final X509Certificate[] certs = generateCertificates("Test Client", 1, 1);
		final Instant storedDate = Instant.now().minusSeconds(3600L);
		final var stored = new TrustedIssuerCertificate(userId, certs[0], storedDate);

		given(trustedCertDao.save(any())).willReturn(stored.getId());
		given(trustedCertDao.get(stored.getId())).willReturn(stored);

		// WHEN
		final Collection<TrustedIssuerCertificate> result = service.saveTrustedIssuerCertificates(userId,
				certs);

		// THEN
		// @formatter:off
		then(result)
			.as("Stored certificate returned, with its original creation date")
			.containsExactly(stored)
			.extracting(TrustedIssuerCertificate::getCreated)
			.containsExactly(storedDate)
			;
		// @formatter:on
	}

	private static Stream<Arguments> serverOperations() {
		final Long userId = randomLong();
		final Long serverId = randomLong();
		final var auth = new ServerAuthConfigurationInput();
		auth.setIdentifier("CN=Test");
		auth.setName(randomString());
		final var measurement = new ServerMeasurementConfigurationInput();
		measurement.setNodeId(randomLong());
		measurement.setSourceId(randomString());
		measurement.setProperty(randomString());
		measurement.setType(MeasurementType.AnalogInput);
		final var control = new ServerControlConfigurationInput();
		control.setNodeId(randomLong());
		control.setControlId(randomString());
		control.setType(ControlType.Binary);
		final var filter = new BasicFilter();
		filter.setServerId(serverId);
		final ThrowingConsumer<DaoUserDnp3Biz> saveAuth = biz -> biz.saveServerAuth(userId, serverId,
				"CN=Test", auth);
		final ThrowingConsumer<DaoUserDnp3Biz> saveMeasurement = biz -> biz.saveServerMeasurement(userId,
				serverId, 0, measurement);
		final ThrowingConsumer<DaoUserDnp3Biz> saveControl = biz -> biz.saveServerControl(userId,
				serverId, 0, control);
		final ThrowingConsumer<DaoUserDnp3Biz> importCsv = biz -> biz.importServerConfigurationsCsv(
				userId, serverId, csvResource("server-confs-example-01.csv"), Locale.ENGLISH);
		final ThrowingConsumer<DaoUserDnp3Biz> importEmptyCsv = biz -> biz.importServerConfigurationsCsv(
				userId, serverId, new ByteArrayResource("Node ID\n".getBytes(StandardCharsets.UTF_8)),
				Locale.ENGLISH);
		final ThrowingConsumer<DaoUserDnp3Biz> exportCsv = biz -> biz.exportServerConfigurationsCsv(
				userId, filter, OutputStream.nullOutputStream(), Locale.ENGLISH);
		// @formatter:off
		return Stream.of(
				arguments(named("save auth", saveAuth)),
				arguments(named("save measurement", saveMeasurement)),
				arguments(named("save control", saveControl)),
				arguments(named("import CSV", importCsv)),
				arguments(named("import CSV without data points", importEmptyCsv)),
				arguments(named("export CSV", exportCsv))
				);
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("serverOperations")
	public void unknownServer_denied(ThrowingConsumer<DaoUserDnp3Biz> operation) {
		// WHEN
		// @formatter:off
		thenThrownBy(() -> operation.accept(service))
			.as("Server that does not exist is denied")
			.isInstanceOf(AuthorizationException.class)
			.asInstanceOf(type(AuthorizationException.class))
			.returns(Reason.UNKNOWN_OBJECT, from(AuthorizationException::getReason))
			;
		// @formatter:on

		// THEN
		verifyNoInteractions(serverAuthDao, serverMeasurementDao, serverControlDao);
	}

	private static Resource csvResource(String resource) {
		return new ClassPathResource(resource, ServerConfigurationsCsvParserTests.class);
	}

	@Test
	public void importCsv() throws IOException {
		// GIVEN
		final Long userId = UUID.randomUUID().getMostSignificantBits();
		final Long serverId = UUID.randomUUID().getMostSignificantBits();
		final UserLongIntegerCompositePK minIndex = new UserLongIntegerCompositePK(userId, serverId, 2);

		givenServer(userId, serverId);

		given(serverMeasurementDao.save(any())).willAnswer((i) -> {
			return ((Entity<?>) i.getArgument(0)).getId();
		});
		given(serverMeasurementDao.deleteForMinimumIndex(minIndex)).willReturn(3);

		given(serverControlDao.save(any())).willAnswer((i) -> {
			return ((Entity<?>) i.getArgument(0)).getId();
		});
		given(serverControlDao.deleteForMinimumIndex(minIndex)).willReturn(4);

		Collection<ServerMeasurementConfiguration> measurements = new ArrayList<>();
		given(serverMeasurementDao.findAll(userId, serverId, null)).willReturn(measurements);

		Collection<ServerControlConfiguration> controls = new ArrayList<>();
		given(serverControlDao.findAll(userId, serverId, null)).willReturn(controls);

		// WHEN
		ServerConfigurations result = service.importServerConfigurationsCsv(userId, serverId,
				csvResource("server-confs-example-01.csv"), Locale.getDefault());

		// THEN
		then(result).as("Result returned").isNotNull();
		verify(serverMeasurementDao, times(2)).save(measurementConfigurationsCaptor.capture());

		then(result.measurementConfigs()).as("Measurement configurations returned from query")
				.isSameAs(measurements);

		then(measurementConfigurationsCaptor.getAllValues())
				.extracting(ServerMeasurementConfiguration::getUserId)
				.as("All entities have user ID from argument").allMatch(userId::equals);
		then(measurementConfigurationsCaptor.getAllValues())
				.extracting(ServerMeasurementConfiguration::getServerId)
				.as("All entities have server ID from argument").allMatch(serverId::equals);

		verify(serverControlDao, times(2)).save(controlConfigurationsCaptor.capture());
		then(result.controlConfigs()).as("Control configurations persited and returned")
				.isSameAs(controls);

		then(controlConfigurationsCaptor.getAllValues())
				.extracting(ServerControlConfiguration::getUserId)
				.as("All entities have user ID from argument").allMatch(userId::equals);
		then(controlConfigurationsCaptor.getAllValues())
				.extracting(ServerControlConfiguration::getServerId)
				.as("All entities have server ID from argument").allMatch(serverId::equals);
	}

	@Test
	public void exportCsv() throws IOException {
		// GIVEN
		final Long userId = UUID.randomUUID().getMostSignificantBits();
		final Long serverId = UUID.randomUUID().getMostSignificantBits();

		givenServer(userId, serverId);

		final ServerMeasurementConfiguration m = new ServerMeasurementConfiguration(userId, serverId, 0,
				Instant.now(), 123L, "foo", MeasurementType.Counter, "bar");
		m.setEnabled(true);
		m.setMultiplier(new BigDecimal("1.2"));
		m.setOffset(new BigDecimal("2.1"));
		m.setScale(3);

		given(serverMeasurementDao.findFiltered(any())).willReturn(new BasicFilterResults<>(asList(m)));

		final ServerControlConfiguration c = new ServerControlConfiguration(userId, serverId, 0,
				Instant.now(), 234L, "bim", ControlType.Binary);
		c.setEnabled(false);

		given(serverControlDao.findFiltered(any())).willReturn(new BasicFilterResults<>(asList(c)));

		// WHEN
		BasicFilter filter = new BasicFilter();
		filter.setServerId(serverId);
		ByteArrayOutputStream byos = new ByteArrayOutputStream(512);
		service.exportServerConfigurationsCsv(userId, filter, byos, Locale.getDefault());

		// THEN
		final String csv = new String(byos.toByteArray(), StandardCharsets.UTF_8);
		then(csv).as("CSV generated").isEqualTo("""
				Node ID,Source ID,Property,DNP3 Type,Enabled,Multiplier,Offset,Decimal Scale\r
				123,foo,bar,Counter,true,1.2,2.1,3\r
				234,bim,,ControlBinary,false,,,\r
				""");

		verify(serverMeasurementDao).findFiltered(serverDataPointFilterCaptor.capture());
		verify(serverControlDao).findFiltered(serverDataPointFilterCaptor.capture());
		// @formatter:off
		then(serverDataPointFilterCaptor.getAllValues())
			.as("DAO filters")
			.hasSize(2)
			.as("User ID provided in DAO filter")
			.allMatch(e -> userId.equals(e.getUserId()))
			.allMatch(e -> serverId.equals(e.getServerId()))
			;
		// @formatter:on
	}

	private static final String NAME = "CN=Example\\, Inc.,C=NZ";

	/**
	 * The form of a name in a certificate, which has no spaces after commas.
	 */
	@ParameterizedTest
	@ValueSource(strings = { NAME, "CN=Example\\, Inc., C=NZ", " cn = \"Example, Inc.\" ; c=NZ " })
	public void saveServerAuth_identifierForm(String identifier) {
		// GIVEN
		final Long userId = randomLong();
		final Long serverId = randomLong();
		final var pk = new UserLongStringCompositePK(userId, serverId, NAME);
		final var saved = new ServerAuthConfiguration(pk, Instant.now(), "Test");
		final var input = new ServerAuthConfigurationInput();
		input.setIdentifier(identifier);
		input.setName("Test");

		givenServer(userId, serverId);
		given(serverAuthDao.save(any()))
				.will(i -> i.getArgument(0, ServerAuthConfiguration.class).getId());
		given(serverAuthDao.get(pk)).willReturn(saved);

		// WHEN
		final ServerAuthConfiguration result = service.saveServerAuth(userId, serverId, identifier,
				input);

		// THEN
		then(result).as("Entity with the name as in a certificate saved").isSameAs(saved);
	}

	@ParameterizedTest
	@ValueSource(strings = { "CN=Example\\, Inc., C=NZ", "cn=Example\\, Inc.,c=NZ" })
	public void namesOfCriteria(String name) {
		// GIVEN
		final Long userId = randomLong();
		final Long serverId = randomLong();
		final BasicFilter filter = new BasicFilter();
		filter.setIdentifiers(new String[] { name, "CN=b" });
		filter.setSubjectDns(new String[] { name, "CN=b" });
		filter.setServerId(serverId);
		filter.setEnabled(true);

		// WHEN
		service.trustedIssuerCertificatesForUser(userId, filter);
		service.updateTrustedIssuerCertificateEnabledStatus(userId, filter, false);
		service.serverAuthsForUser(userId, filter);
		service.updateServerAuthEnabledStatus(userId, filter, false);

		// THEN
		final ArgumentCaptor<CertificateFilter> certCaptor = ArgumentCaptor.captor();
		verify(trustedCertDao).findFiltered(certCaptor.capture());
		verify(trustedCertDao).updateEnabledStatus(eq(userId), certCaptor.capture(), eq(false));
		// @formatter:off
		then(certCaptor.getAllValues())
			.as("Names of certificates converted, and other criteria kept")
			.allSatisfy(f -> {
				then(f.getSubjectDns()).containsExactly(NAME, "CN=b");
				then(f.getEnabled()).isTrue();
			})
			;
		// @formatter:on

		final ArgumentCaptor<ServerFilter> authCaptor = ArgumentCaptor.captor();
		verify(serverAuthDao).findFiltered(authCaptor.capture());
		verify(serverAuthDao).updateEnabledStatus(eq(userId), authCaptor.capture(), eq(false));
		// @formatter:off
		then(authCaptor.getAllValues())
			.as("Identifiers converted, and other criteria kept")
			.allSatisfy(f -> {
				then(f.getIdentifiers()).containsExactly(NAME, "CN=b");
				then(f.getServerIds()).containsExactly(serverId);
				then(f.getEnabled()).isTrue();
			})
			;
		then(filter.getIdentifiers())
			.as("Given filter not changed")
			.containsExactly(name, "CN=b")
			;
		// @formatter:on
	}

	@Test
	public void delete_nameForm() {
		// GIVEN
		final Long userId = randomLong();
		final Long serverId = randomLong();
		final var pk = new UserLongStringCompositePK(userId, serverId, NAME);
		final var auth = new ServerAuthConfiguration(pk, Instant.now(), "Test");
		given(serverAuthDao.entityKey(pk)).willReturn(auth);

		// WHEN
		service.deleteServerAuth(userId, serverId, "CN=Example\\, Inc., C=NZ");
		service.deleteTrustedIssuerCertificate(userId, "CN=Example\\, Inc., C=NZ");

		// THEN
		verify(serverAuthDao).delete(auth);
		verify(trustedCertDao).delete(trustedCertCaptor.capture());
		then(trustedCertCaptor.getValue().getSubjectDn()).as("Name as in a certificate").isEqualTo(NAME);
	}

	private static Stream<Arguments> nameOperations() {
		final Long userId = randomLong();
		final Long serverId = randomLong();
		final String name = "not a name";
		final var auth = new ServerAuthConfigurationInput();
		auth.setIdentifier(name);
		auth.setName(randomString());
		final var filter = new BasicFilter();
		filter.setIdentifier(name);
		filter.setSubjectDn(name);
		final ThrowingConsumer<DaoUserDnp3Biz> saveAuth = biz -> biz.saveServerAuth(userId, serverId,
				name, auth);
		final ThrowingConsumer<DaoUserDnp3Biz> deleteAuth = biz -> biz.deleteServerAuth(userId, serverId,
				name);
		final ThrowingConsumer<DaoUserDnp3Biz> findAuth = biz -> biz.serverAuthsForUser(userId, filter);
		final ThrowingConsumer<DaoUserDnp3Biz> enableAuth = biz -> biz
				.updateServerAuthEnabledStatus(userId, filter, true);
		final ThrowingConsumer<DaoUserDnp3Biz> deleteCert = biz -> biz
				.deleteTrustedIssuerCertificate(userId, name);
		final ThrowingConsumer<DaoUserDnp3Biz> findCert = biz -> biz
				.trustedIssuerCertificatesForUser(userId, filter);
		final ThrowingConsumer<DaoUserDnp3Biz> enableCert = biz -> biz
				.updateTrustedIssuerCertificateEnabledStatus(userId, filter, true);
		// @formatter:off
		return Stream.of(
				arguments(named("save auth", saveAuth)),
				arguments(named("delete auth", deleteAuth)),
				arguments(named("find auths", findAuth)),
				arguments(named("enable auths", enableAuth)),
				arguments(named("delete certificate", deleteCert)),
				arguments(named("find certificates", findCert)),
				arguments(named("enable certificates", enableCert))
				);
		// @formatter:on
	}

	@ParameterizedTest
	@MethodSource("nameOperations")
	public void notName_refused(ThrowingConsumer<DaoUserDnp3Biz> operation) {
		// THEN
		// @formatter:off
		thenIllegalArgumentException()
			.as("Text that is not a distinguished name is refused")
			.isThrownBy(() -> operation.accept(service))
			.withMessageContaining("not a name")
			;
		// @formatter:on
		verifyNoInteractions(serverAuthDao, trustedCertDao);
	}

	/** A file that cannot be read must not delete the data points. */
	@ParameterizedTest
	@ValueSource(strings = {
			"Node ID;Source ID;Property;DNP3 Type;Enabled\n2001;/power/1;watts;AnalogInput;TRUE\n",
			"Node ID,Source ID,Property,DNP3 Type,Enabled\n2001;/power/1;watts;AnalogInput;TRUE\n",
			"Node ID,Source ID,Property,DNP3 Type,Enabled\n2001,\"/a\"b,watts,AnalogInput\n" })
	public void importCsv_notReadable(String csv) {
		// GIVEN
		final Long userId = randomLong();
		final Long serverId = randomLong();

		givenServer(userId, serverId);

		// THEN
		// @formatter:off
		thenIllegalArgumentException()
			.as("File is refused")
			.isThrownBy(() -> service.importServerConfigurationsCsv(userId, serverId,
					new ByteArrayResource(csv.getBytes(StandardCharsets.UTF_8)), Locale.ENGLISH))
			;
		// @formatter:on
		verifyNoInteractions(serverMeasurementDao, serverControlDao);
	}

	private DaoUserDnp3Biz serviceWithResources() {
		return new DaoUserDnp3Biz(InstantSource.system(), trustedCertDao, serverDao, serverAuthDao,
				serverMeasurementDao, serverControlDao, new DefaultResourceLoader());
	}

	/** The example that users can download must be one that they can import. */
	@Test
	public void csvExample_import() throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long serverId = randomLong();
		givenServer(userId, serverId);
		given(serverMeasurementDao.save(any())).willAnswer(i -> ((Entity<?>) i.getArgument(0)).getId());
		given(serverControlDao.save(any())).willAnswer(i -> ((Entity<?>) i.getArgument(0)).getId());
		final DaoUserDnp3Biz biz = serviceWithResources();

		// WHEN
		biz.importServerConfigurationsCsv(userId, serverId,
				biz.serverConfigurationCsvExample(WebUtils.TEXT_CSV_MEDIA_TYPE), Locale.ENGLISH);

		// THEN
		verify(serverMeasurementDao, times(2)).save(any());
		verify(serverControlDao, times(2)).save(any());
	}

	/** The spreadsheet has a list of all types to choose from. */
	@Test
	public void xlsxExample_types() throws IOException {
		// WHEN
		final Map<String, String> parts = new HashMap<>();
		try (ZipInputStream in = new ZipInputStream(serviceWithResources()
				.serverConfigurationCsvExample(WebUtils.XLSX_MEDIA_TYPE).getInputStream())) {
			for ( ZipEntry e = in.getNextEntry(); e != null; e = in.getNextEntry() ) {
				parts.put(e.getName(), new String(in.readAllBytes(), StandardCharsets.UTF_8));
			}
		}

		// THEN
		final List<String> strings = Pattern.compile("<t(?: [^>]*)?>([^<]*)</t>")
				.matcher(parts.get("xl/sharedStrings.xml")).results().map(m -> m.group(1)).toList();
		final List<String> types = Pattern.compile("<c r=\"A\\d+\"[^>]* t=\"s\"><v>(\\d+)</v>")
				.matcher(parts.get("xl/worksheets/sheet2.xml")).results()
				.map(m -> strings.get(Integer.parseInt(m.group(1)))).skip(1).toList();
		// @formatter:off
		then(types)
			.as("Types to choose from are those that can be imported")
			.containsExactlyInAnyOrderElementsOf(Stream.concat(
					Arrays.stream(MeasurementType.values()).map(Enum::name),
					Arrays.stream(ControlType.values()).map(t -> "Control" + t.name())).toList())
			;
		then(parts.get("xl/worksheets/sheet1.xml"))
			.as("List to choose from has all types, and no empty cell")
			.contains("Lookup!$A$2:$A$%d<".formatted(types.size() + 1))
			;
		// @formatter:on
	}

	/** A quote in a comment must not make the rows after it a part of it. */
	@ParameterizedTest
	@ValueSource(strings = { "# plain", "# see,\"this", "#\"", "#,,,,,,,", "  # indented",
			"\"# quoted, like \"\"this\"\" one\",,,,,,,", "\" # quoted and indented\"" })
	public void importCsv_comment(String comment) throws IOException {
		// GIVEN
		final Long userId = randomLong();
		final Long serverId = randomLong();
		final String csv = "Node ID,Source ID,Property,DNP3 Type\n" + comment
				+ "\n2001,/power/1,watts,AnalogInput\n2001,/power/2,watts,AnalogInput\n";

		givenServer(userId, serverId);
		given(serverMeasurementDao.save(any())).willAnswer(i -> ((Entity<?>) i.getArgument(0)).getId());

		// WHEN
		service.importServerConfigurationsCsv(userId, serverId,
				new ByteArrayResource(csv.getBytes(StandardCharsets.UTF_8)), Locale.ENGLISH);

		// THEN
		verify(serverMeasurementDao, times(2)).save(measurementConfigurationsCaptor.capture());
		then(measurementConfigurationsCaptor.getAllValues()).as("Rows after the comment imported")
				.extracting(ServerMeasurementConfiguration::getSourceId)
				.containsExactly("/power/1", "/power/2");
	}

	/** Spreadsheets count empty rows and comments, too. */
	@Test
	public void importCsv_rowNumber() {
		// GIVEN
		final Long userId = randomLong();
		final Long serverId = randomLong();
		final String csv = "Node ID,Source ID,Property,DNP3 Type\n\n# comment\n2001,/power/1,watts,Foo\n";

		givenServer(userId, serverId);

		// THEN
		// @formatter:off
		thenIllegalArgumentException()
			.as("Error has the row number of the file")
			.isThrownBy(() -> service.importServerConfigurationsCsv(userId, serverId,
					new ByteArrayResource(csv.getBytes(StandardCharsets.UTF_8)), Locale.ENGLISH))
			.withMessageContaining("row 4 ")
			;
		// @formatter:on
	}

	@Test
	public void importCsv_emptyFile() {
		// GIVEN
		final Long userId = randomLong();
		final Long serverId = randomLong();

		givenServer(userId, serverId);

		// THEN
		// @formatter:off
		thenIllegalArgumentException()
			.as("A file without even a header row is not CSV")
			.isThrownBy(() -> service.importServerConfigurationsCsv(userId, serverId,
					new ByteArrayResource(new byte[0]), Locale.ENGLISH))
			;
		// @formatter:on
		verifyNoInteractions(serverMeasurementDao, serverControlDao);
	}

	@Test
	public void exportCsv_queryFails() {
		// GIVEN
		final Long userId = randomLong();
		final Long serverId = randomLong();
		final BasicFilter filter = new BasicFilter();
		filter.setServerId(serverId);
		final OutputStream out = mock(OutputStream.class);
		final RuntimeException error = new DataAccessResourceFailureException("Boom!");

		givenServer(userId, serverId);
		given(serverMeasurementDao.findFiltered(any())).willReturn(new BasicFilterResults<>(List.of()));
		given(serverControlDao.findFiltered(any())).willThrow(error);

		// THEN
		// @formatter:off
		thenThrownBy(() -> service.exportServerConfigurationsCsv(userId, filter, out, Locale.ENGLISH))
			.as("Query error thrown")
			.isSameAs(error)
			;
		// @formatter:on
		verifyNoInteractions(out);
	}

}
