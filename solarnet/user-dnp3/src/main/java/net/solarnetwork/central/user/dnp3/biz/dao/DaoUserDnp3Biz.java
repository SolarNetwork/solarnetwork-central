/* ==================================================================
 * DaoUserDnp3Biz.java - 7/08/2023 8:52:07 am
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

package net.solarnetwork.central.user.dnp3.biz.dao;

import static net.solarnetwork.central.domain.UserLongCompositePK.unassignedEntityIdKey;
import static net.solarnetwork.central.security.AuthorizationException.requireNonNullObject;
import static net.solarnetwork.central.security.CertificateUtils.canonicalSubjectDn;
import static net.solarnetwork.util.ObjectUtils.requireNonEmptyArgument;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.io.IOException;
import java.io.OutputStream;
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
import org.jspecify.annotations.Nullable;
import org.springframework.context.MessageSource;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.core.io.InputStreamSource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.MimeType;
import de.siegmar.fastcsv.reader.CommentStrategy;
import de.siegmar.fastcsv.reader.CsvReader;
import de.siegmar.fastcsv.reader.CsvRecord;
import de.siegmar.fastcsv.reader.CsvRecordHandler;
import de.siegmar.fastcsv.reader.FieldModifiers;
import de.siegmar.fastcsv.writer.CsvWriter;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import net.solarnetwork.central.dnp3.dao.BasicFilter;
import net.solarnetwork.central.dnp3.dao.CertificateFilter;
import net.solarnetwork.central.dnp3.dao.ServerAuthConfigurationDao;
import net.solarnetwork.central.dnp3.dao.ServerConfigurationDao;
import net.solarnetwork.central.dnp3.dao.ServerControlConfigurationDao;
import net.solarnetwork.central.dnp3.dao.ServerDataPointFilter;
import net.solarnetwork.central.dnp3.dao.ServerFilter;
import net.solarnetwork.central.dnp3.dao.ServerMeasurementConfigurationDao;
import net.solarnetwork.central.dnp3.dao.TrustedIssuerCertificateDao;
import net.solarnetwork.central.dnp3.domain.ServerAuthConfiguration;
import net.solarnetwork.central.dnp3.domain.ServerConfiguration;
import net.solarnetwork.central.dnp3.domain.ServerControlConfiguration;
import net.solarnetwork.central.dnp3.domain.ServerMeasurementConfiguration;
import net.solarnetwork.central.dnp3.domain.TrustedIssuerCertificate;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.domain.UserLongIntegerCompositePK;
import net.solarnetwork.central.domain.UserLongStringCompositePK;
import net.solarnetwork.central.domain.UserStringCompositePK;
import net.solarnetwork.central.security.CertificateUtils;
import net.solarnetwork.central.user.dnp3.biz.UserDnp3Biz;
import net.solarnetwork.central.user.dnp3.domain.ServerAuthConfigurationInput;
import net.solarnetwork.central.user.dnp3.domain.ServerConfigurationInput;
import net.solarnetwork.central.user.dnp3.domain.ServerConfigurations;
import net.solarnetwork.central.user.dnp3.domain.ServerConfigurationsInput;
import net.solarnetwork.central.user.dnp3.domain.ServerControlConfigurationInput;
import net.solarnetwork.central.user.dnp3.domain.ServerMeasurementConfigurationInput;
import net.solarnetwork.central.user.dnp3.support.ServerConfigurationsCsvParser;
import net.solarnetwork.central.user.dnp3.support.ServerConfigurationsCsvWriter;
import net.solarnetwork.central.web.WebUtils;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.dao.PaginationCriteria;

/**
 * DAO-based implementation of {@link UserDnp3Biz}.
 *
 * @author matt
 * @version 1.2
 */
public class DaoUserDnp3Biz implements UserDnp3Biz {

	private final InstantSource clock;
	private final TrustedIssuerCertificateDao trustedCertDao;
	private final ServerConfigurationDao serverDao;
	private final ServerAuthConfigurationDao serverAuthDao;
	private final ServerMeasurementConfigurationDao serverMeasurementDao;
	private final ServerControlConfigurationDao serverControlDao;
	private final ResourceLoader resourceLoader;
	private Map<String, String> csvImportExampleResources;

	private final MessageSource csvImportMessageSource;
	private @Nullable Validator validator;

	/**
	 * Constructor.
	 *
	 * @param clock
	 *        the clock to use
	 * @param trustedCertDao
	 *        the trusted certificate DAO to use
	 * @param serverDao
	 *        the server DAO to use
	 * @param serverAuthDao
	 *        the server auth DAO to use
	 * @param serverMeasurementDao
	 *        the server measurement DAO to use
	 * @param serverControlDao
	 *        the server control DAO to use
	 * @param resourceLoader
	 *        the resource loader to use
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public DaoUserDnp3Biz(InstantSource clock, TrustedIssuerCertificateDao trustedCertDao,
			ServerConfigurationDao serverDao, ServerAuthConfigurationDao serverAuthDao,
			ServerMeasurementConfigurationDao serverMeasurementDao,
			ServerControlConfigurationDao serverControlDao, ResourceLoader resourceLoader) {
		super();
		this.clock = requireNonNullArgument(clock, "clock");
		this.trustedCertDao = requireNonNullArgument(trustedCertDao, "trustedCertDao");
		this.serverDao = requireNonNullArgument(serverDao, "serverDao");
		this.serverAuthDao = requireNonNullArgument(serverAuthDao, "serverAuthDao");
		this.serverMeasurementDao = requireNonNullArgument(serverMeasurementDao, "serverMeasurementDao");
		this.serverControlDao = requireNonNullArgument(serverControlDao, "serverControlDao");
		this.resourceLoader = requireNonNullArgument(resourceLoader, "resourceLoader");

		ResourceBundleMessageSource ms = new ResourceBundleMessageSource();
		ms.setBasename(ServerConfigurationsCsvParser.class.getName());
		this.csvImportMessageSource = ms;

		Map<String, String> importExampleMapping = new HashMap<>(2);
		importExampleMapping.put(WebUtils.TEXT_CSV_MEDIA_TYPE_VALUE,
				"classpath:net/solarnetwork/central/user/dnp3/support/SolarDNP3 Configuration Example.csv");
		importExampleMapping.put(WebUtils.XLSX_MEDIA_TYPE_VALUE,
				"classpath:net/solarnetwork/central/user/dnp3/support/SolarDNP3 Configuration Example.xlsx");
		this.csvImportExampleResources = importExampleMapping;
	}

	/**
	 * Require a server of an account to exist.
	 *
	 * @param userId
	 *        the account ID
	 * @param serverId
	 *        the server ID
	 * @throws AuthorizationException
	 *         if the server does not exist
	 */
	private void requireServer(Long userId, Long serverId) {
		requireNonNullObject(serverDao.get(new UserLongCompositePK(userId, serverId)), serverId);
	}

	/**
	 * Get a copy of a filter, with its distinguished names in the form of a
	 * certificate, which they are saved in.
	 *
	 * @param filter
	 *        the filter
	 * @return the copy
	 * @throws IllegalArgumentException
	 *         if any name is not valid
	 */
	private static BasicFilter canonicalNames(PaginationCriteria filter) {
		final var result = new BasicFilter(filter);
		result.setSubjectDns(canonicalNames(result.getSubjectDns()));
		result.setIdentifiers(canonicalNames(result.getIdentifiers()));
		return result;
	}

	private static String @Nullable [] canonicalNames(String @Nullable [] names) {
		return (names != null
				? Arrays.stream(names).map(CertificateUtils::canonicalSubjectDn).toArray(String[]::new)
				: null);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public Collection<TrustedIssuerCertificate> saveTrustedIssuerCertificates(Long userId,
			X509Certificate[] certificates) {
		requireNonEmptyArgument(certificates, "certificates");
		List<TrustedIssuerCertificate> result = new ArrayList<>(certificates.length);
		final Instant now = clock.instant();
		for ( X509Certificate cert : certificates ) {
			TrustedIssuerCertificate trusted = new TrustedIssuerCertificate(userId, cert, now);
			trusted.setModified(now);
			trusted.setEnabled(true);
			final UserStringCompositePK pk = trustedCertDao.save(trusted);
			result.add(requireNonNullObject(trustedCertDao.get(pk), pk));
		}
		return result;
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteTrustedIssuerCertificate(Long userId, String subjectDn) {
		trustedCertDao.delete(
				new TrustedIssuerCertificate(userId, canonicalSubjectDn(subjectDn), Instant.EPOCH));
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public FilterResults<TrustedIssuerCertificate, UserStringCompositePK> trustedIssuerCertificatesForUser(
			Long userId, @Nullable CertificateFilter filter) {
		var userFilter = canonicalNames(requireNonNullArgument(filter, "filter"));
		userFilter.setUserId(requireNonNullArgument(userId, "userId"));
		return trustedCertDao.findFiltered(userFilter);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public ServerConfiguration createServer(Long userId, ServerConfigurationInput input) {
		UserLongCompositePK unassignedId = unassignedEntityIdKey(userId);
		ServerConfiguration conf = requireNonNullArgument(input, "input").toEntity(unassignedId,
				clock.instant());

		UserLongCompositePK pk = serverDao.create(userId, conf);
		return requireNonNullObject(serverDao.get(pk), pk);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public ServerConfiguration updateServer(Long userId, Long serverId, ServerConfigurationInput input) {
		ServerConfiguration conf = requireNonNullArgument(input, "input")
				.toEntity(new UserLongCompositePK(userId, serverId), clock.instant());

		UserLongCompositePK pk = requireNonNullObject(serverDao.save(conf), serverId);
		return requireNonNullObject(serverDao.get(pk), pk);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteServer(Long userId, Long serverId) {
		serverDao.delete(new ServerConfiguration(userId, serverId, Instant.EPOCH, ""));
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public FilterResults<ServerConfiguration, UserLongCompositePK> serversForUser(Long userId,
			@Nullable ServerFilter filter) {
		var userFilter = new BasicFilter(requireNonNullArgument(filter, "filter"));
		userFilter.setUserId(requireNonNullArgument(userId, "userId"));
		return serverDao.findFiltered(userFilter);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public ServerAuthConfiguration saveServerAuth(Long userId, Long serverId, String identity,
			ServerAuthConfigurationInput input) {
		final String canonicalIdentity = canonicalSubjectDn(identity);
		requireServer(userId, serverId);
		ServerAuthConfiguration conf = requireNonNullArgument(input, "input").toEntity(
				new UserLongStringCompositePK(userId, serverId, canonicalIdentity), clock.instant());

		UserLongStringCompositePK pk = requireNonNullObject(serverAuthDao.save(conf), serverId);
		return requireNonNullObject(serverAuthDao.get(pk), pk);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteServerAuth(Long userId, Long serverId, String identifier) {
		var key = serverAuthDao.entityKey(
				new UserLongStringCompositePK(userId, serverId, canonicalSubjectDn(identifier)));
		serverAuthDao.delete(key);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public FilterResults<ServerAuthConfiguration, UserLongStringCompositePK> serverAuthsForUser(
			Long userId, @Nullable ServerFilter filter) {
		var userFilter = canonicalNames(requireNonNullArgument(filter, "filter"));
		userFilter.setUserId(requireNonNullArgument(userId, "userId"));
		return serverAuthDao.findFiltered(userFilter);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public ServerMeasurementConfiguration saveServerMeasurement(Long userId, Long serverId,
			Integer index, ServerMeasurementConfigurationInput input) {
		requireServer(userId, serverId);
		ServerMeasurementConfiguration conf = requireNonNullArgument(input, "input")
				.toEntity(new UserLongIntegerCompositePK(userId, serverId, index), clock.instant());

		UserLongIntegerCompositePK pk = requireNonNullObject(serverMeasurementDao.save(conf), serverId);
		return requireNonNullObject(serverMeasurementDao.get(pk), pk);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteServerMeasurement(Long userId, Long serverId, Integer index) {
		final var key = serverMeasurementDao
				.entityKey(new UserLongIntegerCompositePK(userId, serverId, index));
		serverMeasurementDao.delete(key);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public FilterResults<ServerMeasurementConfiguration, UserLongIntegerCompositePK> serverMeasurementsForUser(
			Long userId, @Nullable ServerDataPointFilter filter) {
		var userFilter = new BasicFilter(requireNonNullArgument(filter, "filter"));
		userFilter.setUserId(requireNonNullArgument(userId, "userId"));
		return serverMeasurementDao.findFiltered(userFilter);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public ServerControlConfiguration saveServerControl(Long userId, Long serverId, Integer index,
			ServerControlConfigurationInput input) {
		requireServer(userId, serverId);
		ServerControlConfiguration conf = requireNonNullArgument(input, "input")
				.toEntity(new UserLongIntegerCompositePK(userId, serverId, index), clock.instant());

		UserLongIntegerCompositePK pk = requireNonNullObject(serverControlDao.save(conf), serverId);
		return requireNonNullObject(serverControlDao.get(pk), pk);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void deleteServerControl(Long userId, Long serverId, Integer index) {
		var key = serverControlDao.entityKey(new UserLongIntegerCompositePK(userId, serverId, index));
		serverControlDao.delete(key);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public FilterResults<ServerControlConfiguration, UserLongIntegerCompositePK> serverControlsForUser(
			Long userId, @Nullable ServerDataPointFilter filter) {
		var userFilter = new BasicFilter(requireNonNullArgument(filter, "filter"));
		userFilter.setUserId(requireNonNullArgument(userId, "userId"));
		return serverControlDao.findFiltered(userFilter);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void updateTrustedIssuerCertificateEnabledStatus(Long userId,
			@Nullable CertificateFilter filter, boolean enabled) {
		trustedCertDao.updateEnabledStatus(userId, filter != null ? canonicalNames(filter) : null,
				enabled);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void updateServerEnabledStatus(Long userId, @Nullable ServerFilter filter, boolean enabled) {
		serverDao.updateEnabledStatus(userId, filter, enabled);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void updateServerAuthEnabledStatus(Long userId, @Nullable ServerFilter filter,
			boolean enabled) {
		serverAuthDao.updateEnabledStatus(userId, filter != null ? canonicalNames(filter) : null,
				enabled);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void updateServerMeasurementEnabledStatus(Long userId, @Nullable ServerDataPointFilter filter,
			boolean enabled) {
		serverMeasurementDao.updateEnabledStatus(userId, filter, enabled);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public void updateServerControlEnabledStatus(Long userId, @Nullable ServerDataPointFilter filter,
			boolean enabled) {
		serverControlDao.updateEnabledStatus(userId, filter, enabled);
	}

	@Override
	public Resource serverConfigurationCsvExample(MimeType mimeType) {
		String path = csvImportExampleResources
				.get(requireNonNullArgument(mimeType, "mimeType").toString());
		if ( path == null ) {
			throw new IllegalArgumentException("MIME type [" + mimeType + "] is not supported.");
		}
		Resource result = resourceLoader.getResource(path);
		if ( !result.exists() ) {
			throw new RuntimeException(
					"Server configuration CSV example resource [%s] for MIME type [%s] not found."
							.formatted(path, mimeType));
		}
		return result;
	}

	@Transactional(propagation = Propagation.REQUIRED)
	@Override
	public ServerConfigurations importServerConfigurationsCsv(Long userId, Long serverId,
			InputStreamSource csv, Locale locale) throws IOException {
		requireServer(userId, serverId);
		final Instant date = clock.instant();
		ServerConfigurationsInput result;
		// do not skip comments or empty lines, so the row numbers of errors are those of the file
		try (CsvReader<CsvRecord> in = CsvReader.builder().allowExtraFields(true)
				.allowMissingFields(true).skipEmptyLines(false).commentStrategy(CommentStrategy.READ)
				.build(CsvRecordHandler.builder().fieldModifier(FieldModifiers.TRIM).build(),
						csv.getInputStream())) {
			result = new ServerConfigurationsCsvParser(csvImportMessageSource,
					locale != null ? locale : Locale.getDefault()).parse(in);
		}

		if ( result == null ) {
			return new ServerConfigurations(List.of(), List.of());
		}

		if ( validator != null ) {
			var violations = validator.validate(result);
			if ( violations != null && !violations.isEmpty() ) {
				throw new ConstraintViolationException("Invalid CSV input detected.", violations);
			}
		}

		//
		int mCount = 0;
		if ( result.getMeasurementConfigs() != null ) {
			for ( var conf : result.getMeasurementConfigs() ) {
				var c = conf.toEntity(new UserLongIntegerCompositePK(userId, serverId, mCount++), date);
				c.setModified(date);
				serverMeasurementDao.save(c);
			}
		}
		// delete any indexes higher than the ones just saved
		serverMeasurementDao
				.deleteForMinimumIndex(new UserLongIntegerCompositePK(userId, serverId, mCount));

		int cCount = 0;
		if ( result.getControlConfigs() != null ) {
			for ( var conf : result.getControlConfigs() ) {
				var c = conf.toEntity(new UserLongIntegerCompositePK(userId, serverId, cCount++), date);
				c.setModified(date);
				serverControlDao.save(c);
			}
		}
		// delete any indexes higher than the ones just saved
		serverControlDao.deleteForMinimumIndex(new UserLongIntegerCompositePK(userId, serverId, cCount));

		Collection<ServerMeasurementConfiguration> mConfs = serverMeasurementDao.findAll(userId,
				serverId, null);
		Collection<ServerControlConfiguration> cConfs = serverControlDao.findAll(userId, serverId, null);

		return new ServerConfigurations(mConfs, cConfs);
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public void exportServerConfigurationsCsv(Long userId, @Nullable ServerDataPointFilter filter,
			OutputStream out, Locale locale) throws IOException {
		if ( filter != null && filter.hasServerCriteria() ) {
			for ( Long serverId : filter.serverIds() ) {
				requireServer(userId, serverId);
			}
		}
		// load everything before opening the writer, because closing that completes the output: after an
		// error the output would look like that of a server without any data points
		final var confs = new ServerConfigurations(serverMeasurementsForUser(userId, filter),
				serverControlsForUser(userId, filter));
		try (CsvWriter csv = CsvWriter.builder().build(out)) {
			new ServerConfigurationsCsvWriter(csv, csvImportMessageSource,
					locale != null ? locale : Locale.getDefault()).generateCsv(confs);
		}
	}

	/**
	 * Get the validator.
	 *
	 * @return the validator
	 */
	public final @Nullable Validator getValidator() {
		return validator;
	}

	/**
	 * Set the validator.
	 *
	 * @param validator
	 *        the validator to set
	 */
	public final void setValidator(@Nullable Validator validator) {
		this.validator = validator;
	}

	/**
	 * Get the CSV import example resource mapping of MIME types to resource
	 * paths.
	 *
	 * @return the resources
	 */
	public final Map<String, String> getCsvImportExampleResources() {
		return csvImportExampleResources;
	}

	/**
	 * Set the CSV import example resource mapping of MIME types to resource
	 * paths.
	 *
	 * <p>
	 * The values are assumed to be file system paths, unless prefixed with
	 * {@code classpath:} in which case it is treated as a classpath resource.
	 * </p>
	 *
	 * @param csvImportExampleResources
	 *        the resource mapping to set
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public final void setCsvImportExampleResources(Map<String, String> csvImportExampleResources) {
		this.csvImportExampleResources = requireNonNullArgument(csvImportExampleResources,
				"csvImportExampleResources");
	}

}
