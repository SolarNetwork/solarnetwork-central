/* ==================================================================
 * CertificateUtilsTests.java - 3/08/2023 11:51:54 am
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

package net.solarnetwork.central.security.test;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.Arrays.asList;
import static org.assertj.core.api.BDDAssertions.as;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenIllegalArgumentException;
import static org.assertj.core.api.InstanceOfAssertFactories.list;
import static org.assertj.core.api.InstanceOfAssertFactories.type;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import javax.security.auth.x500.X500Principal;
import org.bouncycastle.asn1.ASN1Encodable;
import org.bouncycastle.asn1.ASN1ObjectIdentifier;
import org.bouncycastle.asn1.DERUTF8String;
import org.bouncycastle.asn1.x500.X500NameBuilder;
import org.bouncycastle.asn1.x500.style.BCStyle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.FileCopyUtils;
import net.solarnetwork.central.security.CertificateUtils;
import net.solarnetwork.pki.bc.BCCertificateService;

/**
 * Test cases for the {@link CertificateUtils} class.
 * 
 * @author matt
 * @version 1.1
 */
public class CertificateUtilsTests {

	private static final Logger log = LoggerFactory.getLogger(CertificateUtilsTests.class);

	@Test
	public void extractRfc822San() throws Exception {
		// GIVEN
		final String pem = FileCopyUtils.copyToString(
				new InputStreamReader(getClass().getResourceAsStream("test-client-01.pem"), UTF_8));
		X509Certificate[] certs = new BCCertificateService().parsePKCS7CertificateChainString(pem);

		// WHEN
		String email = CertificateUtils.emailSubjectAlternativeName(certs[0]);

		log.debug("Got [{}] email from cert [{}]", email,
				certs[0].getSubjectX500Principal().getName(X500Principal.CANONICAL));

		// THEN
		then(email).as("Email SAN extracted from cert").isEqualTo("matt+proxytester@solarnetwork.net");
	}

	@Test
	public void canonicalSubjectDn() throws Exception {
		// GIVEN
		final String pem = FileCopyUtils.copyToString(
				new InputStreamReader(getClass().getResourceAsStream("test-client-01.pem"), UTF_8));
		X509Certificate[] certs = new BCCertificateService().parsePKCS7CertificateChainString(pem);

		// WHEN
		String dn = CertificateUtils.canonicalSubjectDn(certs[0]);

		// THEN
		then(dn).as("Canonical DN extracted from cert").isEqualTo(
				"emailAddress=matt\\+proxytester@solarnetwork.net,C=NZ,O=SolarNetwork,CN=SN Proxy Tester");
		then(CertificateUtils.canonicalSubjectDn(dn)).as("Canonical DN is not changed").isEqualTo(dn);
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', quoteCharacter = '`', textBlock = """
			CN=example.com,C=NZ               | CN=example.com,C=NZ
			CN=example.com, C=NZ              | CN=example.com,C=NZ
			cn = example.com ; c = NZ         | CN=example.com,C=NZ
			CN=Example.com,C=nz               | CN=Example.com,C=nz
			O="Foo, Inc.",C=NZ                | O=Foo\\, Inc.,C=NZ
			O=Foo\\2C Inc.,C=NZ               | O=Foo\\, Inc.,C=NZ
			O=\\C3\\89nergie,C=FR             | O=Énergie,C=FR
			S=Wellington+OU=A                 | ST=Wellington+OU=A
			E=a@example.com,CN=a              | emailAddress=a@example.com,CN=a
			EMAIL=é@example.com               | emailAddress=é@example.com
			1.2.840.113549.1.9.1=#160161,CN=a | emailAddress=a,CN=a
			DC=é,dc=org                       | DC=é,DC=org
			O=a\\\\,C=NZ                      | O=a\\\\,C=NZ
			O="a\\\\",C=NZ                    | O=a\\\\,C=NZ
			O=a \\\\,C=NZ                     | O=a \\\\,C=NZ
			CN=\\#a\\+b\\=c\\;d\\<e\\>f\\"     | CN=\\#a\\+b\\=c\\;d\\<e\\>f\\"
			SERIALNUMBER=12,CN=a              | 2.5.4.5=#13023132,CN=a
			2.5.4.5=#0c023132,CN=a            | 2.5.4.5=#0c023132,CN=a
			""")
	public void canonicalSubjectDn_forms(String dn, String expected) {
		// WHEN
		final String result = CertificateUtils.canonicalSubjectDn(dn);

		// THEN
		then(result).as("Canonical form of DN").isEqualTo(expected);
		then(CertificateUtils.canonicalSubjectDn(result)).as("Canonical form is not changed")
				.isEqualTo(result);
	}

	@ParameterizedTest
	@ValueSource(strings = { " ", "foo", "example.com", "CN", "foo=bar", "/C=NZ/CN=example.com",
			"CN=a,,C=NZ", "CN=a,", "CN=a\\" })
	public void canonicalSubjectDn_notValid(String dn) {
		// THEN
		// @formatter:off
		thenIllegalArgumentException()
			.as("Text that is not a DN is refused")
			.isThrownBy(() -> CertificateUtils.canonicalSubjectDn(dn))
			.withMessageContaining("[" + dn + "]")
			;
		// @formatter:on
	}

	/**
	 * The name of a certificate must never be changed, or a client with it
	 * could not connect.
	 */
	@Test
	public void canonicalSubjectDn_namesOfCertificates() throws Exception {
		// GIVEN
		final var types = List.of(BCStyle.CN, BCStyle.O, BCStyle.OU, BCStyle.C, BCStyle.EmailAddress,
				BCStyle.DC, BCStyle.UID, BCStyle.SERIALNUMBER, BCStyle.GIVENNAME);
		final String chars = "aZ09 ,+\"\\<>;=#-.@é漢\t";
		final var rng = new Random(1);
		final Supplier<ASN1Encodable> value = () -> new DERUTF8String(
				rng.ints(1 + rng.nextInt(6), 0, chars.length()).mapToObj(i -> chars.substring(i, i + 1))
						.collect(Collectors.joining()));
		final Supplier<ASN1ObjectIdentifier> type = () -> types.get(rng.nextInt(types.size()));

		for ( int i = 0; i < 5_000; i++ ) {
			final var name = new X500NameBuilder(BCStyle.INSTANCE).addRDN(type.get(), value.get())
					.addMultiValuedRDN(new ASN1ObjectIdentifier[] { type.get(), type.get() },
							new ASN1Encodable[] { value.get(), value.get() })
					.addRDN(type.get(), value.get()).build();
			final X509Certificate cert = mock(X509Certificate.class);
			given(cert.getSubjectX500Principal()).willReturn(new X500Principal(name.getEncoded("DER")));
			final String dn = CertificateUtils.canonicalSubjectDn(cert);

			// WHEN
			final String result = CertificateUtils.canonicalSubjectDn(dn);

			// THEN
			then(result).as("Name of a certificate is not changed").isEqualTo(dn);
		}
	}

	@Test
	public void serverKeyStore() throws Exception {
		// GIVEN
		Path certPath = Path.of(getClass().getResource("test-server-01.fullchain").toURI());
		Path keyPath = Path.of(getClass().getResource("test-server-01.key").toURI());

		// WHEN
		KeyStore result = CertificateUtils.serverKeyStore(certPath, keyPath, "server");

		// THEN
		then(result).as("Key store created").isNotNull();
		// @formatter:off
		then(asList(result.getCertificateChain("server")))
			.as("Server chain is available").asInstanceOf(list(Certificate.class))
			.element(0).as("First certificate is server")
			.extracting(cert -> {
				return ((X509Certificate) cert).getSubjectX500Principal();
			}, as(type(X500Principal.class)))
			.isEqualTo(new X500Principal("C=NZ,O=SolarNetwork,CN=der.solarnetworkdev.net"))
			;
		// @formatter:on
	}

}
