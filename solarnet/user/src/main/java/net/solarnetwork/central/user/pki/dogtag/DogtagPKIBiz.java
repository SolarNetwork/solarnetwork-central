/* ==================================================================
 * DogtagPKIBiz.java - Oct 14, 2014 6:58:50 AM
 *
 * Copyright 2007-2014 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.user.pki.dogtag;

import static net.solarnetwork.central.common.http.BasicHttpOperations.acceptMediaTypes;
import static net.solarnetwork.util.ObjectUtils.nonnull;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.math.BigInteger;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;
import javax.xml.transform.dom.DOMSource;
import javax.xml.xpath.XPathExpression;
import javax.xml.xpath.XPathExpressionException;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.PropertyAccessor;
import org.springframework.beans.PropertyAccessorFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.http.converter.xml.SourceHttpMessageConverter;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.w3c.dom.Node;
import net.solarnetwork.central.security.BasicSecurityException;
import net.solarnetwork.central.security.SecurityUser;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.central.user.biz.NodePKIBiz;
import net.solarnetwork.service.CertificateException;
import net.solarnetwork.service.CertificateService;
import net.solarnetwork.service.PingTest;
import net.solarnetwork.service.PingTestResult;
import net.solarnetwork.service.ServiceLifecycleObserver;
import net.solarnetwork.settings.SettingsChangeObserver;
import net.solarnetwork.support.XmlSupport;
import net.solarnetwork.util.CachedResult;
import tools.jackson.databind.JsonNode;

/**
 * Dogtag implementation of {@link NodePKIBiz}.
 *
 * <p>
 * For proper support with different Dogtag versions, you must call
 * {@link #setDogtagVersionValue(String)} to configure the expected server
 * minimum version, or call {@link #performPingTest()} to attempt to
 * automatically detect the version.
 * </p>
 *
 * @author matt
 * @version 4.1
 */
public class DogtagPKIBiz
		implements NodePKIBiz, PingTest, SettingsChangeObserver, ServiceLifecycleObserver {

	public static final String DOGTAG_10_PROFILE_SUBMIT_PATH = "/ca/ee/ca/profileSubmit";

	public static final String DOGTAG_10_PROFILE_PROCESS_PATH = "/ca/agent/ca/profileProcess";

	public static final String DOGTAG_10_PROFILE_SUBMIT_RESPONSE_REQUEST_ID_XPATH = "/*/RequestId/text()";

	// Dogtag 10.0
	public static final String DOGTAG_10_PROFILE_ID_XPATH = "/ProfileData/id";
	public static final String DOGTAG_10_PROFILE_ENABLED_XPATH = "/ProfileData/isEnabled";

	// Dogtag 10.6
	public static final String DOGTAG_10_CERTREQ_PROFILE_ID_XPATH = "/CertEnrollmentRequest/ProfileID";

	public static final String DOGTAG_10_CERT_GET_PATH = "/ca/rest/certs/{id}";
	public static final String DOGTAG_10_CERTREG_RENEW_PATH = "/ca/rest/certrequests";
	public static final String DOGTAG_10_CERTREG_GET_PATH = "/ca/rest/certrequests/{id}";
	public static final String DOGTAG_10_CERTREQ_GET_PROFILE = "/ca/rest/certrequests/profiles/{id}";
	public static final String DOGTAG_10_AGENT_CERTREQ_GET_PATH = "/ca/rest/agent/certrequests/{id}";
	public static final String DOGTAG_10_AGENT_CERTREQ_APPROVE_PATH = "/ca/rest/agent/certrequests/{id}/approve";
	public static final String DOGTAG_10_AGENT_PROFILE_GET_PATH = "/ca/rest/agent/profiles/{id}";

	public static final String DOGTAG_10_PKI_INFO = "/pki/rest/info";
	public static final String DOGTAG_10_PKI_INFO_VERSION_XPATH = "/Info/Version";

	public static final String DOGTAG_10_AGENT_CERTREQ_REQUEST_STATUS_XPATH = "/certReviewResponse/requestStatus";

	private static final String REQ_STATUS_PENDING = "pending";

	/**
	 * The message converters the REST client uses, to list the media types they
	 * read in the {@code Accept} header, as {@code RestTemplate} did.
	 */
	private static final List<HttpMessageConverter<?>> MESSAGE_CONVERTERS = messageConverters();

	/** The {@code Accept} media types, by response type. */
	private static final ConcurrentMap<Class<?>, List<MediaType>> ACCEPT_MEDIA_TYPES = new ConcurrentHashMap<>(
			4);

	private final Logger log = LoggerFactory.getLogger(getClass());

	private final CertificateService certificateService;
	private final RestClient restClient;
	private final String baseUrl;
	private final String dogtagProfileId;

	private XmlSupport xmlSupport = new XmlSupport();
	private String dogtagRenewalProfileId = "caManualRenewal";
	private @Nullable XPathExpression csrRequestIdXPath;
	private @Nullable Map<String, XPathExpression> csrInfoMapping;
	private @Nullable Map<String, XPathExpression> renewalInfoMapping;
	private @Nullable Map<String, XPathExpression> certDetailMapping;
	private int pingResultsCacheSeconds = 300;

	private final int[] dogtagVersion = new int[] { 0, 0, 0 };

	private final Map<String, XPathExpression> xpathCache = new HashMap<>();
	private @Nullable CachedResult<PingTestResult> cachedResult;

	/**
	 * Constructor.
	 * 
	 * @param certificateService
	 *        the certificate service
	 * @param restClient
	 *        the REST client; a copy that also reads and writes XML
	 *        {@code Source} values is used
	 * @param baseUrl
	 *        the base URL
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public DogtagPKIBiz(CertificateService certificateService, RestClient restClient, String baseUrl) {
		this(certificateService, restClient, baseUrl, "SolarNode");
	}

	/**
	 * Constructor.
	 * 
	 * @param certificateService
	 *        the certificate service
	 * @param restClient
	 *        the REST client; a copy that also reads and writes XML
	 *        {@code Source} values is used
	 * @param baseUrl
	 *        the base URL
	 * @param dogtagProfileId
	 *        the profile ID
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public DogtagPKIBiz(CertificateService certificateService, RestClient restClient, String baseUrl,
			String dogtagProfileId) {
		super();
		this.certificateService = requireNonNullArgument(certificateService, "certificateService");
		this.restClient = requireNonNullArgument(restClient, "restClient").mutate()
				.configureMessageConverters(DogtagPKIBiz::configureMessageConverters).build();
		this.baseUrl = requireNonNullArgument(baseUrl, "baseUrl");
		this.dogtagProfileId = requireNonNullArgument(dogtagProfileId, "dogtagProfileId");
	}

	/**
	 * Call to setup the Dogtag client.
	 *
	 * <p>
	 * This will attempt to detect the Dogtag version, unless one has already
	 * been configured via {@link #setDogtagVersionValue(String)}.
	 * </p>
	 *
	 * @since 2.1
	 */
	@Override
	public void serviceDidStartup() {
		configurationChanged(null);
	}

	@Override
	public void serviceDidShutdown() {
		// nothing to do
	}

	@Override
	public void configurationChanged(@Nullable Map<String, Object> properties) {
		if ( dogtagVersion[0] == 0 ) {
			detectDogtagVersion();
		}
	}

	@Override
	public X509Certificate generateCertificate(String dn, PublicKey publicKey, PrivateKey privateKey)
			throws CertificateException {
		return certificateService.generateCertificate(dn, publicKey, privateKey);
	}

	@Override
	public String generatePKCS10CertificateRequestString(X509Certificate cert, PrivateKey privateKey)
			throws CertificateException {
		return certificateService.generatePKCS10CertificateRequestString(cert, privateKey);
	}

	@Override
	public String generatePKCS7CertificateChainString(X509Certificate[] chain)
			throws CertificateException {
		return certificateService.generatePKCS7CertificateChainString(chain);
	}

	@Override
	public X509Certificate[] parsePKCS7CertificateChainString(String pem) throws CertificateException {
		return certificateService.parsePKCS7CertificateChainString(pem);
	}

	@Override
	public String submitCSR(final X509Certificate certificate, final PrivateKey privateKey)
			throws net.solarnetwork.central.security.BasicSecurityException {
		final SecurityUser requestor = SecurityUtils.getCurrentUser();
		String csr = certificateService.generatePKCS10CertificateRequestString(certificate, privateKey);

		MultiValueMap<String, Object> params = new LinkedMultiValueMap<>(6);
		params.add("xmlOutput", "true");
		params.add("profileId", dogtagProfileId);
		params.add("requestor_name", requestor.getDisplayName());
		params.add("requestor_email", requestor.getEmail());
		params.add("cert_request_type", "pkcs10");
		params.add("cert_request", csr);

		ResponseEntity<DOMSource> result = postForEntity(baseUrl + DOGTAG_10_PROFILE_SUBMIT_PATH,
				formEntity(params), DOMSource.class);
		DOMSource xmlResult = result.getBody();
		if ( xmlResult != null && log.isDebugEnabled() ) {
			log.debug("Got XML response: {}", xmlSupport.getXmlAsString(xmlResult, true));
		}
		if ( xmlResult == null ) {
			log.error("Request for CSR request ID did not return XML result");
			throw new CertificateException(
					"No certificate request ID could be extracted from CA CSR submit response");
		}
		String certReqId = xmlSupport.extractStringFromXml(xmlResult.getNode(),
				getCsrRequestIdXPathExpression());
		if ( certReqId == null ) {
			log.error("CSR request ID not found in CA response: {}",
					xmlSupport.getXmlAsString(xmlResult, true));
			throw new CertificateException(
					"No certificate request ID could be extracted from CA CSR submit response");
		}
		return certReqId.trim();
	}

	private boolean isVersionAtLeast(int major, int minor, int patch) {
		if ( dogtagVersion[0] == 0 ) {
			return false;
		}
		return (dogtagVersion[0] > major || dogtagVersion[1] > minor || dogtagVersion[2] >= patch);
	}

	@Override
	public String submitRenewalRequest(X509Certificate certificate) throws BasicSecurityException {
		BigInteger serialNumber = certificate.getSerialNumber();

		Object req;
		if ( isVersionAtLeast(10, 6, 0) ) {
			Map<String, Object> params = new LinkedHashMap<>(6);
			params.put("ProfileID", dogtagRenewalProfileId);
			params.put("Renewal", "true");
			params.put("SerialNumber", serialNumber.toString());
			HttpHeaders reqHeaders = new HttpHeaders();
			reqHeaders.set(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON + ";charset=UTF-8");
			req = new HttpEntity<>(params, reqHeaders);
		} else {
			// Dogtag 10.0
			MultiValueMap<String, Object> params = new LinkedMultiValueMap<>(6);
			params.add("profileId", dogtagRenewalProfileId);
			params.add("renewal", "true");
			params.add("serial_num", serialNumber.toString());
			req = formEntity(params);
		}

		final ResponseEntity<?> renewResponse;
		final DogtagCertRequestInfo requestInfo;
		if ( isVersionAtLeast(11, 0, 0) ) {
			ResponseEntity<JsonNode> result = postForEntity(baseUrl + DOGTAG_10_CERTREG_RENEW_PATH, req,
					JsonNode.class);
			if ( log.isDebugEnabled() ) {
				log.debug("Got JSON response: {}", result.getBody());
			}
			renewResponse = result;
			requestInfo = getRenewalRequestInfo(nonnull(result.getBody(), "Renew certificate response"));
		} else {
			ResponseEntity<DOMSource> result = postForEntity(baseUrl + DOGTAG_10_CERTREG_RENEW_PATH, req,
					DOMSource.class);
			if ( log.isDebugEnabled() ) {
				log.debug("Got XML response: {}", xmlSupport
						.getXmlAsString(nonnull(result.getBody(), "Renew certificate response"), true));
			}
			renewResponse = result;
			requestInfo = getRenewalRequestInfo(
					nonnull(result.getBody(), "Renew certificate response").getNode());
		}

		// the request ID is the last path value of the requestURL
		final URL requestURL = requestInfo.getRequestURL();
		String requestID = null;
		if ( requestURL != null ) {
			requestID = StringUtils.getFilename(requestURL.getPath());
		}
		if ( requestID == null ) {
			log.error("Renewal request ID not found in CA response: {}", renewResponse);
			throw new CertificateException(
					"No certificate request ID could be extracted from CA renewal submit response");
		}
		return requestID;
	}

	@Override
	public X509Certificate[] approveCSR(String requestID) {
		if ( requestID == null ) {
			throw new IllegalArgumentException("The request ID argument must be provided.");
		}

		if ( isVersionAtLeast(11, 0, 0) ) {
			return approveCsrJson(requestID);
		} else {
			return approveCsrXml(requestID);
		}
	}

	private X509Certificate[] approveCsrJson(String requestID) {
		// get the agent details for the CSR (required to approve)
		ResponseEntity<JsonNode> result = getForEntity(baseUrl + DOGTAG_10_AGENT_CERTREQ_GET_PATH,
				JsonNode.class, requestID);
		if ( log.isDebugEnabled() ) {
			log.debug("Got agent cert req details: {}", result);
		}

		// check if the request is already complete
		String reqStatus = null;
		if ( result.getBody() != null ) {
			reqStatus = result.getBody().path("requestStatus").stringValue();
		}

		if ( reqStatus == null || REQ_STATUS_PENDING.equalsIgnoreCase(reqStatus) ) {
			// approve the pending CSR
			postForEntity(baseUrl + DOGTAG_10_AGENT_CERTREQ_APPROVE_PATH, result.getBody(), Void.class,
					requestID);
		}

		// get the CSR details, which will include our cert URL
		result = getForEntity(baseUrl + DOGTAG_10_CERTREG_GET_PATH, JsonNode.class, requestID);
		final DogtagCertRequestInfo info = getCertRequestInfo(result.getBody());
		if ( info.getCertURL() == null ) {
			log.warn("Expected to find certURL for approved CSR {}; req info: {}", requestID,
					result.getBody());
			throw new CertificateException("URL not available for request " + requestID);
		}

		// in Dogtag 10.0 for some reason the certURL returned is missing the "/certs" path element, so we have to insert that
		String certURL;
		if ( !info.getCertURL().getPath().contains("/certs/") ) {
			certURL = info.getCertURL().toExternalForm().replaceFirst("(/[^/]+)$", "/certs$1");
		} else {
			certURL = info.getCertURL().toExternalForm();
		}
		result = getForEntity(certURL, JsonNode.class);
		final DogtagCertificateData certData = getCertData(result.getBody());

		return certificateService.parsePKCS7CertificateChainString(
				nonnull(certData.getPkcs7Chain(), "Certificate chain"));
	}

	private X509Certificate[] approveCsrXml(String requestID) {
		// get the agent details for the CSR (required to approve)
		ResponseEntity<DOMSource> result = getForEntity(baseUrl + DOGTAG_10_AGENT_CERTREQ_GET_PATH,
				DOMSource.class, requestID);
		if ( log.isDebugEnabled() ) {
			log.debug("Got agent cert req details: {}",
					xmlSupport.getXmlAsString(nonnull(result.getBody(), "Certificate request"), true));
		}

		// check if the request is already complete
		String reqStatus = null;
		if ( result.getBody() != null ) {
			reqStatus = xmlSupport.extractStringFromXml(result.getBody().getNode(),
					xpathForString(DOGTAG_10_AGENT_CERTREQ_REQUEST_STATUS_XPATH));
		}

		if ( reqStatus == null || REQ_STATUS_PENDING.equalsIgnoreCase(reqStatus) ) {
			// approve the pending CSR
			postForEntity(baseUrl + DOGTAG_10_AGENT_CERTREQ_APPROVE_PATH,
					nonnull(result.getBody(), "Approve certificate request response"), Void.class,
					requestID);
		}

		// get the CSR details, which will include our cert URL
		result = getForEntity(baseUrl + DOGTAG_10_CERTREG_GET_PATH, DOMSource.class, requestID);
		final DogtagCertRequestInfo info = getCertRequestInfo(
				nonnull(result.getBody(), "Get certificate request response").getNode());
		if ( info.getCertURL() == null ) {
			log.warn("Expected to find certURL for approved CSR {}; req info: {}", requestID,
					xmlSupport.getXmlAsString(
							nonnull(result.getBody(), "Get certificate request response"), false));
			throw new CertificateException("URL not available for request " + requestID);
		}

		// in Dogtag 10.0 for some reason the certURL returned is missing the "/certs" path element, so we have to insert that
		String certURL;
		if ( !info.getCertURL().getPath().contains("/certs/") ) {
			certURL = info.getCertURL().toExternalForm().replaceFirst("(/[^/]+)$", "/certs$1");
		} else {
			certURL = info.getCertURL().toExternalForm();
		}
		result = getForEntity(certURL, DOMSource.class);
		final DogtagCertificateData certData = getCertData(
				nonnull(result.getBody(), "Certificate request").getNode());

		return certificateService.parsePKCS7CertificateChainString(
				nonnull(certData.getPkcs7Chain(), "Certificate chain"));
	}

	private DogtagCertRequestInfo getCertRequestInfo(Node node) {
		DogtagCertRequestInfo info = new DogtagCertRequestInfo();
		PropertyAccessor bean = PropertyAccessorFactory.forBeanPropertyAccess(info);
		xmlSupport.extractBeanDataFromXml(bean, node, getCsrInfoMapping());
		return info;
	}

	private DogtagCertRequestInfo getRenewalRequestInfo(Node node) {
		DogtagCertRequestInfo info = new DogtagCertRequestInfo();
		PropertyAccessor bean = PropertyAccessorFactory.forBeanPropertyAccess(info);
		xmlSupport.extractBeanDataFromXml(bean, node, getRenewalInfoMapping());
		return info;
	}

	private DogtagCertificateData getCertData(Node node) {
		DogtagCertificateData data = new DogtagCertificateData();
		PropertyAccessor bean = PropertyAccessorFactory.forBeanPropertyAccess(data);
		xmlSupport.extractBeanDataFromXml(bean, node, getCertDetailMapping());
		return data;
	}

	private DogtagCertRequestInfo getCertRequestInfo(final @Nullable JsonNode json) {
		/*- Example JSON:
		 {
			  "requestID": "0x2e866ad1ccc49e00a00df6ae82bce16b",
			  "requestType": "enrollment",
			  "requestStatus": "complete",
			  "requestURL": "https://ca.solarnetworkdev.net:8443/ca/v1/61842422142626387223746006932518658411",
			  "creationTime": 1761605508000,
			  "modificationTime": 1761605558000,
			  "certId": "0x6cf4dc5e017987f2f43d08da09588382",
			  "certURL": "https://ca.solarnetworkdev.net:8443/ca/v1/144828013556269898958494806893087196034",
			  "certRequestType": "pkcs10",
			  "operationResult": "success",
			  "requestId": "0x2e866ad1ccc49e00a00df6ae82bce16b"
		}
		 */

		if ( json == null ) {
			throw new CertificateException("Certificate request data not available.");
		}

		final var info = new DogtagCertRequestInfo();
		try {
			info.setCertURL(new URI(json.path("certURL").stringValue()).toURL());
			info.setRequestURL(new URI(json.path("requestURL").stringValue()).toURL());
			info.setRequestStatus(json.path("requestStatus").stringValue());
		} catch ( MalformedURLException | URISyntaxException e ) {
			log.warn("Error parsing certificate request info [{}]: {}", json, e.toString());
		}

		return info;
	}

	private DogtagCertificateData getCertData(final @Nullable JsonNode json)
			throws CertificateException {
		/*- Example JSON
			{
			  "id": "0xc11e3339cfad425c95c7375be7408f35",
			  "IssuerDN": "CN=CA Signing Certificate,O=SolarNetworkDev",
			  "SubjectDN": "UID=1111,O=SolarNetworkDev",
			  "PrettyPrint": "    Certificate: \n        ...:82:9D:F0\n",
			  "Encoded": "-----BEGIN CERTIFICATE-----\nMIIDCDCCAfCg...Jc4+1IAm54S0EFLAS\r\n-----END CERTIFICATE-----\n",
			  "PKCS7CertChain": "MIIG2Q...Z6vcBBHM3MQA=\r\n",
			  "NotBefore": "Tue Oct 28 12:12:07 NZDT 2025",
			  "NotAfter": "Tue Apr 11 09:23:50 NZST 2034",
			  "Status": "INVALID"
			}
		 */
		if ( json == null ) {
			throw new CertificateException("Certificate data not available.");
		}

		try {
			final String idVal = nonnull(json.path("id").stringValue(), "id");
			final BigInteger id = idVal.startsWith("0x") ? new BigInteger(idVal.substring(2), 16)
					: new BigInteger(idVal);
			final String pkcs7 = nonnull(json.path("PKCS7CertChain").stringValue(), "PKCS7CertChain");
			return new DogtagCertificateData(id, pkcs7);
		} catch ( Exception e ) {
			log.warn("Error parsing certificate data from [{}]: {}", json, e.toString());
			throw new CertificateException(e);
		}
	}

	private DogtagCertRequestInfo getRenewalRequestInfo(final JsonNode json) {
		/*- Example JSON
			map.put("requestURL", "//CertRequestInfo[1]/requestURL");
			map.put("requestStatus", "//CertRequestInfo[1]/requestStatus");
			{
			  "total": 1,
			  "entries": [
			    {
			      "requestID": "0xe94986e1b51ae2a359daf22a34e5fcbb",
			      "requestType": "renewal",
			      "requestStatus": "complete",
			      "requestURL": "https://ca.solarnetworkdev.net:8443/ca/v1/310091896413831184953875142786005990587",
			      "creationTime": 1761607823354,
			      "modificationTime": 1761607823365,
			      "certId": "0xe9d9acb753aad4796b0cad46b28ac9a8",
			      "certURL": "https://ca.solarnetworkdev.net:8443/ca/v1/310840354535286800765635121022956652968",
			      "certRequestType": "pkcs10",
			      "operationResult": "success",
			      "requestId": "0xe94986e1b51ae2a359daf22a34e5fcbb"
			    }
			  ]
			}
		 */
		final var info = new DogtagCertRequestInfo();
		try {
			final var entriesJson = json.path("entries");
			if ( !entriesJson.isEmpty() ) {
				final var firstEntry = entriesJson.get(0);
				info.setRequestURL(new URI(firstEntry.path("requestURL").stringValue()).toURL());
				info.setRequestStatus(firstEntry.path("requestStatus").stringValue());
			}
		} catch ( MalformedURLException | URISyntaxException e ) {
			log.warn("Error parsing certificate request info [{}]: {}", json, e.toString());
		}

		return info;
	}

	//	<CertRequestInfos>
	//	  <CertRequestInfo>
	//	    <requestType>renewal</requestType>
	//	    <requestStatus>pending</requestStatus>
	//	    <requestURL>https://ca.solarnetworkdev.net:8443/ca/rest/73</requestURL>
	//	    <certRequestType>pkcs10</certRequestType>
	//	    <operationResult>success</operationResult>
	//	  </CertRequestInfo>
	//	</CertRequestInfos>
	private Map<String, XPathExpression> getRenewalInfoMapping() {
		Map<String, XPathExpression> result = this.renewalInfoMapping;
		if ( result == null ) {
			Map<String, String> map = new LinkedHashMap<>(3);
			map.put("requestURL", "//CertRequestInfo[1]/requestURL");
			map.put("requestStatus", "//CertRequestInfo[1]/requestStatus");
			result = xmlSupport.getXPathExpressionMap(map);
			this.renewalInfoMapping = result;
		}
		return result;
	}

	private Map<String, XPathExpression> getCsrInfoMapping() {
		Map<String, XPathExpression> result = this.csrInfoMapping;
		if ( result == null ) {
			Map<String, String> map = new LinkedHashMap<>(3);
			map.put("certURL", "/CertRequestInfo/certURL");
			map.put("requestURL", "/CertRequestInfo/certURL");
			map.put("requestStatus", "/CertRequestInfo/requestStatus");
			result = xmlSupport.getXPathExpressionMap(map);
			this.csrInfoMapping = result;
		}
		return result;
	}

	private Map<String, XPathExpression> getCertDetailMapping() {
		Map<String, XPathExpression> result = this.certDetailMapping;
		if ( result == null ) {
			Map<String, String> map = new LinkedHashMap<>(3);
			map.put("id", "/CertData/@id");
			map.put("pkcs7Chain", "/CertData/PKCS7CertChain");
			result = xmlSupport.getXPathExpressionMap(map);
			this.certDetailMapping = result;
		}
		return result;
	}

	private XPathExpression getCsrRequestIdXPathExpression() {
		if ( csrRequestIdXPath == null ) {
			setCsrRequestIdXPath(DOGTAG_10_PROFILE_SUBMIT_RESPONSE_REQUEST_ID_XPATH);
		}
		return nonnull(this.csrRequestIdXPath, "CSR request ID XPath");
	}

	public void setCsrRequestIdXPath(String csrRequestIdXPath) {
		try {
			this.csrRequestIdXPath = xmlSupport.getXPathExpression(csrRequestIdXPath);
		} catch ( XPathExpressionException e ) {
			throw new IllegalArgumentException(
					"The CSR result ID XPath [" + csrRequestIdXPath + "] is not valid", e);
		}
	}

	private static void configureMessageConverters(HttpMessageConverters.ClientBuilder converters) {
		// Spring 6 no longer includes SourceHttpMessageConverter by default, but we rely on that
		converters.addCustomConverter(new SourceHttpMessageConverter<>());
	}

	private static List<HttpMessageConverter<?>> messageConverters() {
		final HttpMessageConverters.ClientBuilder builder = HttpMessageConverters.forClient()
				.registerDefaults();
		configureMessageConverters(builder);
		final List<HttpMessageConverter<?>> result = new ArrayList<>();
		builder.build().forEach(result::add);
		return List.copyOf(result);
	}

	/**
	 * Create a form request entity.
	 *
	 * <p>
	 * Spring 7.1 writes a {@code MultiValueMap} without a content type as
	 * {@code multipart/form-data}, while earlier versions wrote one of only
	 * {@code String} values as a URL-encoded form, as Dogtag expects. Setting
	 * the content type keeps the URL-encoded form.
	 * </p>
	 *
	 * @param params
	 *        the form parameters
	 * @return the entity
	 */
	private static HttpEntity<MultiValueMap<String, Object>> formEntity(
			MultiValueMap<String, Object> params) {
		final HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
		return new HttpEntity<>(params, headers);
	}

	/**
	 * Set the {@code Accept} header to the media types the client's message
	 * converters can read a response type from, unless already set.
	 *
	 * @param headers
	 *        the headers to update
	 * @param responseType
	 *        the response type
	 */
	private static void accept(HttpHeaders headers, Class<?> responseType) {
		if ( headers.containsHeader(HttpHeaders.ACCEPT) ) {
			return;
		}
		final List<MediaType> accept = ACCEPT_MEDIA_TYPES.computeIfAbsent(responseType,
				type -> acceptMediaTypes(type, MESSAGE_CONVERTERS));
		if ( !accept.isEmpty() ) {
			headers.setAccept(accept);
		}
	}

	/**
	 * Make a GET request, as {@code RestTemplate.getForEntity()} did.
	 *
	 * @param <T>
	 *        the response type
	 * @param url
	 *        the URL template
	 * @param responseType
	 *        the response type
	 * @param uriVariables
	 *        the URL template variables
	 * @return the response
	 */
	private <T> ResponseEntity<T> getForEntity(String url, Class<T> responseType,
			Object... uriVariables) {
		// @formatter:off
		return restClient.get()
				.uri(url, uriVariables)
				.headers(h -> accept(h, responseType))
				.retrieve()
				.toEntity(responseType);
		// @formatter:on
	}

	/**
	 * Make a POST request, as {@code RestTemplate.postForEntity()} did.
	 *
	 * @param <T>
	 *        the response type
	 * @param url
	 *        the URL template
	 * @param request
	 *        the request body, or an {@link HttpEntity} with the body and
	 *        headers, or {@code null} for no body
	 * @param responseType
	 *        the response type
	 * @param uriVariables
	 *        the URL template variables
	 * @return the response
	 */
	@SuppressWarnings("unchecked")
	private <T> ResponseEntity<T> postForEntity(String url, @Nullable Object request,
			Class<T> responseType, Object... uriVariables) {
		final HttpEntity<?> entity = (request instanceof HttpEntity<?> e ? e : null);
		// @formatter:off
		final RestClient.RequestBodySpec spec = restClient.post()
				.uri(url, uriVariables)
				.headers(h -> {
					if ( entity != null ) {
						h.addAll(entity.getHeaders());
					}
					accept(h, responseType);
				});
		// @formatter:on
		final Object body = (entity != null ? entity.getBody() : request);
		if ( body != null ) {
			spec.body(body);
		}
		final RestClient.ResponseSpec res = spec.retrieve();
		if ( responseType == Void.class ) {
			return (ResponseEntity<T>) res.toBodilessEntity();
		}
		return res.toEntity(responseType);
	}

	// PingTest support

	@Override
	public String getPingTestId() {
		return getClass().getName();
	}

	@Override
	public String getPingTestName() {
		return "CA Service";
	}

	@Override
	public long getPingTestMaximumExecutionMilliseconds() {
		return 10000;
	}

	private XPathExpression xpathForString(String xpathString) {
		XPathExpression result = xpathCache.get(xpathString);
		if ( result == null ) {
			try {
				result = xmlSupport.getXPathExpression(xpathString);
				xpathCache.put(xpathString, result);
			} catch ( XPathExpressionException e ) {
				throw new IllegalArgumentException("The XPath [" + xpathString + "] is not valid", e);
			}
		}
		return result;
	}

	@Override
	public PingTestResult performPingTest() throws Exception {
		final CachedResult<PingTestResult> cachedResult = this.cachedResult;
		if ( cachedResult != null && cachedResult.isValid() ) {
			return nonnull(cachedResult.getResult(), "Cached result");
		}
		if ( restClient == null ) {
			return new PingTestResult(false, "RestClient not configured.");
		}
		if ( dogtagProfileId == null ) {
			return new PingTestResult(false, "Profile ID not configured.");
		}

		if ( dogtagVersion[0] == 0 ) {
			// try to detect version of server
			detectDogtagVersion();
		}

		PingTestResult result;
		ResponseEntity<DOMSource> response = null;
		boolean certReqMethod = true;
		try {
			response = getForEntity(baseUrl + DOGTAG_10_CERTREQ_GET_PROFILE, DOMSource.class,
					dogtagProfileId);
		} catch ( HttpClientErrorException e ) {
			if ( e.getStatusCode() == HttpStatus.NOT_FOUND ) {
				try {
					certReqMethod = false;
					response = getForEntity(baseUrl + DOGTAG_10_AGENT_PROFILE_GET_PATH, DOMSource.class,
							dogtagProfileId);
				} catch ( HttpClientErrorException e2 ) {
					log.warn("Unable to get Dogtag profile {}: {}", dogtagProfileId, e2.getMessage());
				}
			}
		}
		if ( response == null || response.getBody() == null ) {
			result = new PingTestResult(false, "HTTP response not available");
		} else if ( response.getStatusCode() != HttpStatus.OK ) {
			result = new PingTestResult(false, "HTTP status not 200: " + response.getStatusCode());
		} else if ( !response.hasBody() ) {
			result = new PingTestResult(false, "HTTP response has no content");
		} else {
			Node doc = response.getBody().getNode();
			boolean enabled;
			String resultId;
			if ( certReqMethod ) {
				resultId = xmlSupport.extractStringFromXml(doc,
						xpathForString(DOGTAG_10_CERTREQ_PROFILE_ID_XPATH));
				enabled = true;
			} else {
				resultId = xmlSupport.extractStringFromXml(doc,
						xpathForString(DOGTAG_10_PROFILE_ID_XPATH));
				enabled = "true".equalsIgnoreCase(xmlSupport.extractStringFromXml(doc,
						xpathForString(DOGTAG_10_PROFILE_ENABLED_XPATH)));
			}
			if ( !dogtagProfileId.equals(resultId) ) {
				result = new PingTestResult(false, "Profile ID mismatch. Expected [" + dogtagProfileId
						+ "] but found [" + resultId + "].");
			} else if ( !enabled ) {
				result = new PingTestResult(false, "Profile " + dogtagProfileId + " is disabled.");
			} else {
				result = new PingTestResult(true, "Profile " + dogtagProfileId + " available.");
			}
		}
		CachedResult<PingTestResult> cached = new CachedResult<>(result, pingResultsCacheSeconds,
				TimeUnit.SECONDS);
		this.cachedResult = cached;
		return result;
	}

	private void detectDogtagVersion() {
		try {
			ResponseEntity<DOMSource> response = getForEntity(baseUrl + DOGTAG_10_PKI_INFO,
					DOMSource.class);
			if ( response.getStatusCode() == HttpStatus.OK ) {
				String version = xmlSupport.extractStringFromXml(
						nonnull(response.getBody(), "PKI info").getNode(),
						xpathForString(DOGTAG_10_PKI_INFO_VERSION_XPATH));
				if ( version != null && !version.isEmpty() ) {
					log.info("Detected Dogtag server version {}", version);
					setDogtagVersionValue(version);
				}
			}
		} catch ( HttpClientErrorException e ) {
			log.info("Unable to detect Dogtag server version via {}: {}", DOGTAG_10_PKI_INFO,
					e.getMessage());
		} catch ( RestClientException e ) {
			log.error("Error detecting Dogtag server version via {}: {}", DOGTAG_10_PKI_INFO,
					e.toString());
		}
	}

	public final String getBaseUrl() {
		return baseUrl;
	}

	public final CertificateService getCertificateService() {
		return certificateService;
	}

	/**
	 * Get the REST client.
	 *
	 * @return the client, which also reads and writes XML {@code Source} values
	 * @since 4.1
	 */
	public final RestClient getRestClient() {
		return restClient;
	}

	public final String getDogtagProfileId() {
		return dogtagProfileId;
	}

	public final XmlSupport getXmlSupport() {
		return xmlSupport;
	}

	public final void setXmlSupport(XmlSupport xmlSupport) {
		this.xmlSupport = requireNonNullArgument(xmlSupport, "xmlSupport");
	}

	public final int getPingResultsCacheSeconds() {
		return pingResultsCacheSeconds;
	}

	public final void setPingResultsCacheSeconds(int pingResultsCacheSeconds) {
		this.pingResultsCacheSeconds = pingResultsCacheSeconds;
	}

	public final String getDogtagRenewalProfileId() {
		return dogtagRenewalProfileId;
	}

	public final void setDogtagRenewalProfileId(String dogtagRenewalProfileId) {
		this.dogtagRenewalProfileId = requireNonNullArgument(dogtagRenewalProfileId,
				"dogtagRenewalProfileId");
		;
	}

	/**
	 * Set the Dogtag server version.
	 *
	 * <p>
	 * The version will be automatically detected when
	 * {@link #performPingTest()} is invoked, if not configured manually here.
	 * </p>
	 *
	 * @param version
	 *        the version string, which must be in the form
	 *        <code>major.minor.patch</code> where <em>major</em>,
	 *        <em>minor</em>, and <em>patch</em> are integers
	 * @since 1.3
	 */
	public final void setDogtagVersionValue(@Nullable String version) {
		if ( version == null || version.isEmpty() || !version.matches("\\d+\\.\\d+\\.\\d+") ) {
			return;
		}
		String[] tokens = StringUtils.delimitedListToStringArray(version, ".");
		try {
			for ( int i = 0; i < 3 && i < tokens.length; i++ ) {
				dogtagVersion[i] = Integer.parseInt(tokens[i]);
			}
		} catch ( NumberFormatException e ) {
			// ignore
		}
	}

}
