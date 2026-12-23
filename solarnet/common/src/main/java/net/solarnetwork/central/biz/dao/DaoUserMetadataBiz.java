/* ==================================================================
 * DaoUserMetadataBiz.java - 11/11/2016 5:05:25 PM
 *
 * Copyright 2007-2016 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.biz.dao;

import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import net.solarnetwork.central.biz.UserMetadataBiz;
import net.solarnetwork.central.dao.BasicUserMetadataFilter;
import net.solarnetwork.central.dao.UserMetadataDao;
import net.solarnetwork.central.domain.UserMetadataEntity;
import net.solarnetwork.central.domain.UserMetadataFilter;
import net.solarnetwork.central.security.SecurityPolicyMetadataEditor;
import net.solarnetwork.central.security.SecurityPolicyMetadataType;
import net.solarnetwork.central.security.SecurityUtils;
import net.solarnetwork.dao.FilterResults;
import net.solarnetwork.domain.SortDescriptor;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;

/**
 * DAO-based implementation of {@link UserMetadataBiz}.
 *
 * @author matt
 * @version 2.4
 */
public class DaoUserMetadataBiz implements UserMetadataBiz {

	private final UserMetadataDao userMetadataDao;

	/**
	 * Constructor.
	 *
	 * @param userMetadataDao
	 *        the DAO to use
	 */
	public DaoUserMetadataBiz(UserMetadataDao userMetadataDao) {
		super();
		this.userMetadataDao = userMetadataDao;
	}

	@Transactional(readOnly = false, propagation = Propagation.REQUIRED)
	@Override
	public void addUserMetadata(Long userId, GeneralDatumMetadata meta) {
		assert userId != null;
		assert meta != null;
		UserMetadataEntity um = userMetadataDao.get(userId);
		if ( um == null ) {
			um = new UserMetadataEntity(userId, Instant.now());
		}
		final GeneralDatumMetadata newMeta = editorForActor().add(um.getMeta(), meta);
		if ( !newMeta.equals(um.getMeta()) ) {
			// have changes, so persist
			um.setMeta(newMeta);
			userMetadataDao.save(um);
		}
	}

	@Transactional(readOnly = false, propagation = Propagation.REQUIRED)
	@Override
	public void storeUserMetadata(Long userId, GeneralDatumMetadata meta) {
		assert userId != null;
		assert meta != null;
		UserMetadataEntity um = userMetadataDao.get(userId);
		if ( um == null ) {
			um = new UserMetadataEntity(userId, Instant.now());
		}
		um.setMeta(editorForActor().replace(um.getMeta(), meta));
		userMetadataDao.save(um);
	}

	@Transactional(readOnly = false, propagation = Propagation.REQUIRED)
	@Override
	public void removeUserMetadata(Long userId) {
		UserMetadataEntity um = userMetadataDao.get(userId);
		if ( um == null ) {
			return;
		}
		final GeneralDatumMetadata remaining = editorForActor().remove(um.getMeta());
		if ( remaining == null ) {
			userMetadataDao.delete(um);
		} else if ( !remaining.equals(um.getMeta()) ) {
			// have metadata the actor cannot remove, so persist that
			um.setMeta(remaining);
			userMetadataDao.save(um);
		}
	}

	@Transactional(readOnly = true, propagation = Propagation.SUPPORTS)
	@Override
	public FilterResults<UserMetadataEntity, Long> findUserMetadata(UserMetadataFilter criteria,
			@Nullable List<SortDescriptor> sortDescriptors, @Nullable Long offset,
			@Nullable Integer max) {
		return userMetadataDao.findFiltered(criteriaForActor(criteria), sortDescriptors, offset, max);
	}

	/**
	 * Add the active security token to the criteria, if available, so the DAO
	 * restricts the metadata of the results to that token policy's user
	 * metadata paths.
	 *
	 * @param criteria
	 *        the criteria to restrict
	 * @return the criteria to pass to the DAO
	 * @since 2.3
	 */
	private static UserMetadataFilter criteriaForActor(UserMetadataFilter criteria) {
		final String tokenId = SecurityUtils.currentTokenId();
		if ( tokenId == null ) {
			return criteria;
		}
		var result = new BasicUserMetadataFilter(criteria);
		result.setTokenId(tokenId);
		return result;
	}

	/**
	 * Get an editor that limits changes to the user metadata paths of the
	 * active security policy, if any.
	 *
	 * @return the editor
	 * @since 2.4
	 */
	private static SecurityPolicyMetadataEditor editorForActor() {
		return SecurityPolicyMetadataEditor.forActivePolicy(SecurityPolicyMetadataType.User);
	}

}
