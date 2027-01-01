/* ==================================================================
 * HeartbeatJob.java - 21/08/2022 3:58:02 pm
 *
 * Copyright 2022 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.oscp.jobs;

import static java.util.Collections.singleton;
import static net.solarnetwork.central.oscp.web.OscpWebUtils.UrlPaths_20.HEARTBEAT_URL_PATH;
import static net.solarnetwork.central.oscp.web.OscpWebUtils.UrlPaths_20.V20;
import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.time.Duration;
import java.time.Instant;
import java.util.function.Consumer;
import org.springframework.http.HttpMethod;
import org.springframework.transaction.support.TransactionTemplate;
import net.solarnetwork.central.domain.UserLongCompositePK;
import net.solarnetwork.central.oscp.dao.ExternalSystemConfigurationDao;
import net.solarnetwork.central.oscp.domain.OscpRole;
import net.solarnetwork.central.oscp.http.ExternalSystemClient;
import oscp.v20.Heartbeat;

/**
 * Job to post OSCP heartbeat messages to configured systems.
 *
 * <p>
 * This job is designed to support parallel execution, across multiple runtime
 * instances. The
 * {@link ExternalSystemConfigurationDao#processExternalSystemWithExpiredHeartbeat(java.util.function.Function)}
 * method is used to exclusively process individual pending external system
 * heartbeats by locking the heartbeat table row, making the heartbeat request,
 * and updating the locked row with the execution time. When querying for
 * pending heartbeat rows to process, locked rows are skipped. Thus, the
 * parallel tasks compete for rows to process, until none remain or the maximum
 * iteration count is reached.
 * </p>
 *
 * @author matt
 * @version 1.1
 */
public class HeartbeatJob extends BaseExternalSystemJob {

	/**
	 * Construct with properties.
	 *
	 * @param role
	 *        the role
	 * @param dao
	 *        the DAO to use
	 * @param client
	 *        the client to use
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public HeartbeatJob(OscpRole role, ExternalSystemConfigurationDao<?> dao,
			ExternalSystemClient client) {
		super("Heartbeat-" + requireNonNullArgument(role, "role"), dao, client);
	}

	/**
	 * Configure a transaction template.
	 *
	 * @param txTemplate
	 *        the template
	 * @return this instance for method chaining
	 * @throws IllegalArgumentException
	 *         if any argument is {@code null}
	 */
	public HeartbeatJob withTxTemplate(TransactionTemplate txTemplate) {
		setTxTemplate(txTemplate);
		return this;
	}

	@Override
	protected boolean processTask(Consumer<UserLongCompositePK> claimed) {
		return dao.processExternalSystemWithExpiredHeartbeat((ctx) -> {
			claimed.accept(ctx.config().id());
			Integer secs = (ctx.config().getSettings() != null
					? ctx.config().getSettings().heartbeatSeconds()
					: null);
			if ( secs == null ) {
				return null;
			}
			Instant expires = Instant.now().plusSeconds(secs.longValue() * 2L);
			try {
				client.systemExchange(ctx, HttpMethod.POST, () -> {
					ctx.verifySystemOscpVersion(singleton(V20));
					return ctx.config().customUrlPath("Heartbeat", HEARTBEAT_URL_PATH);
				}, new Heartbeat(expires));
				return Instant.now();
			} catch ( RuntimeException e ) {
				// ignore and continue; assume event logged in client.systemExchange()
				return null;
			}
		});
	}

	@Override
	protected void postponeTask(UserLongCompositePK id, Duration minimumDelay, Duration maximumDelay) {
		dao.postponeHeartbeat(id, minimumDelay, maximumDelay);
	}

}
