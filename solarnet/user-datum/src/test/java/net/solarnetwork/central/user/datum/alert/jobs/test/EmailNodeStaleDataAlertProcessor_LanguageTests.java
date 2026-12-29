/* ==================================================================
 * EmailNodeStaleDataAlertProcessor_LanguageTests.java - 30/12/2026 10:31:05 AM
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

package net.solarnetwork.central.user.datum.alert.jobs.test;

import static net.solarnetwork.central.datum.v2.domain.BasicObjectDatumStreamMetadata.emptyMeta;
import static net.solarnetwork.central.test.CommonTestUtils.randomLong;
import static net.solarnetwork.domain.datum.DatumProperties.emptyProperties;
import static org.assertj.core.api.BDDAssertions.then;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.ClassPathResource;
import org.springframework.mail.javamail.MimeMailMessage;
import org.springframework.util.MimeTypeUtils;
import net.solarnetwork.central.dao.SolarNodeDao;
import net.solarnetwork.central.dao.VersionedMessageDao.VersionedMessages;
import net.solarnetwork.central.datum.v2.dao.BasicObjectDatumStreamFilterResults;
import net.solarnetwork.central.datum.v2.dao.DatumEntity;
import net.solarnetwork.central.datum.v2.dao.DatumEntityDao;
import net.solarnetwork.central.domain.SolarLocation;
import net.solarnetwork.central.domain.SolarNode;
import net.solarnetwork.central.mail.mock.MockMailSender;
import net.solarnetwork.central.mail.support.DefaultMailService;
import net.solarnetwork.central.support.CsvVersionedMessageDao;
import net.solarnetwork.central.support.SimpleCache;
import net.solarnetwork.central.user.dao.UserAlertDao;
import net.solarnetwork.central.user.dao.UserAlertSituationDao;
import net.solarnetwork.central.user.dao.UserDao;
import net.solarnetwork.central.user.dao.UserNodeDao;
import net.solarnetwork.central.user.datum.alert.jobs.EmailNodeStaleDataAlertProcessor;
import net.solarnetwork.central.user.datum.alert.support.VersionedMessageSourceUserAlertRendererResolver;
import net.solarnetwork.central.user.datum.alert.support.test.VersionedMessageSourceUserAlertRendererResolverTests;
import net.solarnetwork.central.user.domain.User;
import net.solarnetwork.central.user.domain.UserAlert;
import net.solarnetwork.central.user.domain.UserAlertOptions;
import net.solarnetwork.central.user.domain.UserAlertStatus;
import net.solarnetwork.central.user.domain.UserAlertType;
import net.solarnetwork.domain.datum.ObjectDatumKind;

/**
 * Test cases for the language of the emails of the
 * {@link EmailNodeStaleDataAlertProcessor} class.
 *
 * @author matt
 * @version 1.0
 */
@ExtendWith(MockitoExtension.class)
public class EmailNodeStaleDataAlertProcessor_LanguageTests {

	private static final Instant NOW = Instant.now().truncatedTo(ChronoUnit.HOURS);

	@Mock
	private SolarNodeDao solarNodeDao;

	@Mock
	private UserDao userDao;

	@Mock
	private UserNodeDao userNodeDao;

	@Mock
	private UserAlertDao userAlertDao;

	@Mock
	private UserAlertSituationDao userAlertSituationDao;

	@Mock
	private DatumEntityDao datumDao;

	private MockMailSender mailSender;
	private EmailNodeStaleDataAlertProcessor service;

	@BeforeEach
	public void setup() {
		mailSender = new MockMailSender();
		mailSender.getSent().clear();
		final var mailService = new DefaultMailService(mailSender);
		mailService.setHtml(true);

		final var messageDao = new CsvVersionedMessageDao(List.of(new ClassPathResource("messages.csv",
				VersionedMessageSourceUserAlertRendererResolverTests.class)));
		final var messageCache = new SimpleCache<String, VersionedMessages>("TestMessageCache");
		service = new EmailNodeStaleDataAlertProcessor(Clock.fixed(NOW, ZoneOffset.UTC), solarNodeDao,
				userDao, userNodeDao, userAlertDao, userAlertSituationDao, datumDao, mailService,
				messageDao);
		service.setMessageCache(messageCache);
		service.setRendererResolvers(List.of(new VersionedMessageSourceUserAlertRendererResolver(
				"/snf/text/html/stale-datum-alert", "alert", MimeTypeUtils.TEXT_HTML, messageDao,
				messageCache, new SimpleCache<>("TestTemplateCache"))));
	}

	@Test
	public void languageWithoutMessages() throws Exception {
		// GIVEN
		final var loc = new SolarLocation();
		loc.setId(randomLong());
		loc.setTimeZoneId("Europe/Berlin");
		loc.setCountry("DE");

		final var node = new SolarNode(randomLong(), loc.getId());
		node.setLocation(loc);

		final var user = new User(randomLong(), "test@localhost");
		user.setName("Tester Dude");
		user.setLocation(loc);
		user.setLang("de");
		given(userDao.getUserWithLocation(user.getId())).willReturn(user);

		final var alert = new UserAlert();
		alert.setId(randomLong());
		alert.setCreated(NOW);
		alert.setValidTo(NOW);
		alert.setUserId(user.getId());
		alert.setNodeId(node.getId());
		alert.setType(UserAlertType.NodeStaleData);
		alert.setStatus(UserAlertStatus.Active);
		alert.setOptions(Map.of(UserAlertOptions.AGE_THRESHOLD, 5));
		given(userAlertDao.findAlertsToProcess(any(), any(), any(), anyInt()))
				.willReturn(List.of(alert));

		// most recent datum is older than the alert allows
		final var meta = emptyMeta(UUID.randomUUID(), "UTC", ObjectDatumKind.Node, node.getId(),
				"test/source");
		final var datum = new DatumEntity(meta.getStreamId(), NOW.minusSeconds(10), NOW,
				emptyProperties());
		given(datumDao.findFiltered(any())).willReturn(new BasicObjectDatumStreamFilterResults<>(
				Map.of(meta.getStreamId(), meta), List.of(datum), 1L, 0L, 1));
		given(solarNodeDao.get(node.getId())).willReturn(node);

		// WHEN
		service.processAlerts(null, NOW);

		// THEN
		// @formatter:off
		then(mailSender.getSent())
			.as("Alert email sent")
			.hasSize(1)
			;
		then(((MimeMailMessage) mailSender.getSent().element()).getMimeMessage().getSubject())
			.as("English subject used")
			.isEqualTo("SolarNetwork alert: SolarNode %d data is stale".formatted(node.getId()))
			;
		// @formatter:on
	}

}
