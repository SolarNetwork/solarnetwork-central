/* ==================================================================
 * SecurityPolicyMetadataEditor.java - 24/12/2026 9:30:00 am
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

package net.solarnetwork.central.security;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.PathMatcher;
import net.solarnetwork.domain.SecurityPolicy;
import net.solarnetwork.domain.datum.GeneralDatumMetadata;

/**
 * Change metadata within the metadata paths allowed by a
 * {@link SecurityPolicy}.
 *
 * <p>
 * A policy can limit an actor to some paths within user or node metadata. Such
 * an actor can only change the values it is allowed to see:
 * </p>
 *
 * <ul>
 * <li>providing a value outside the policy paths is denied</li>
 * <li>existing values outside the policy paths are preserved, no matter how the
 * metadata is changed</li>
 * </ul>
 *
 * <p>
 * Paths start with {@code /m} for general metadata, {@code /pm} for property
 * metadata, or {@code /t} for tags. As when viewing metadata, the policy is
 * applied to each value that is not an object. An array is one value, and so
 * are the tags.
 * </p>
 *
 * @author matt
 * @version 1.0
 * @see SecurityPolicyEnforcer#verifyMetadata(GeneralDatumMetadata)
 */
public final class SecurityPolicyMetadataEditor {

	private static final Logger log = LoggerFactory.getLogger(SecurityPolicyMetadataEditor.class);

	private final Set<String> paths;
	private final PathMatcher pathMatcher;

	/**
	 * Constructor.
	 *
	 * @param paths
	 *        the metadata path patterns the actor is limited to, or
	 *        {@code null} or empty for no limit
	 */
	public SecurityPolicyMetadataEditor(@Nullable Set<String> paths) {
		super();
		this.paths = (paths != null ? paths : Set.of());
		this.pathMatcher = new AntPathMatcher();
	}

	/**
	 * Create an editor for the active security policy.
	 *
	 * @param type
	 *        the type of metadata to change
	 * @return the editor, without any limit if there is no active policy
	 */
	public static SecurityPolicyMetadataEditor forActivePolicy(SecurityPolicyMetadataType type) {
		final SecurityPolicy policy = SecurityUtils.getActiveSecurityPolicy();
		final Set<String> paths = (policy == null ? null : switch (type) {
			case Node -> policy.getNodeMetadataPaths();
			case User -> policy.getUserMetadataPaths();
			case Datum -> null; // limited by source ID, not path
		});
		return new SecurityPolicyMetadataEditor(paths);
	}

	/**
	 * Add metadata to existing metadata.
	 *
	 * @param existing
	 *        the existing metadata, or {@code null} if there is none
	 * @param metadata
	 *        the metadata to add, whose values replace existing ones
	 * @return the metadata to save
	 * @throws AuthorizationException
	 *         if {@code metadata} has a value outside the policy paths, or
	 *         would replace an existing one
	 * @see GeneralDatumMetadata#merge(net.solarnetwork.domain.datum.DatumMetadataOperations,
	 *      boolean)
	 */
	public GeneralDatumMetadata add(@Nullable GeneralDatumMetadata existing,
			GeneralDatumMetadata metadata) {
		requireAllowed(metadata);
		if ( existing == null || existing.equals(metadata) ) {
			return metadata;
		}
		final var result = new GeneralDatumMetadata(
				paths.isEmpty() ? existing : fromTree(select(toTree(existing), "", true)));
		result.merge(metadata, true);
		return withRestrictedValues(existing, result);
	}

	/**
	 * Replace existing metadata.
	 *
	 * @param existing
	 *        the existing metadata, or {@code null} if there is none
	 * @param metadata
	 *        the replacement metadata
	 * @return the metadata to save
	 * @throws AuthorizationException
	 *         if {@code metadata} has a value outside the policy paths, or
	 *         would replace an existing one
	 */
	public GeneralDatumMetadata replace(@Nullable GeneralDatumMetadata existing,
			GeneralDatumMetadata metadata) {
		requireAllowed(metadata);
		return withRestrictedValues(existing, metadata);
	}

	/**
	 * Remove existing metadata.
	 *
	 * @param existing
	 *        the existing metadata, or {@code null} if there is none
	 * @return the metadata to save, or {@code null} if no metadata remains
	 */
	public @Nullable GeneralDatumMetadata remove(@Nullable GeneralDatumMetadata existing) {
		final Map<String, Object> restricted = restrictedValues(existing);
		return (restricted != null ? fromTree(restricted) : null);
	}

	private void requireAllowed(GeneralDatumMetadata metadata) {
		if ( !paths.isEmpty() ) {
			requireAllowed(toTree(metadata), "");
		}
	}

	private void requireAllowed(Map<String, Object> tree, String path) {
		for ( Entry<String, Object> e : tree.entrySet() ) {
			final String entryPath = path + "/" + e.getKey();
			final Map<String, Object> obj = objectValue(e.getValue());
			if ( obj != null ) {
				requireAllowed(obj, entryPath);
			} else if ( !isAllowed(entryPath) ) {
				throw accessDenied(entryPath);
			}
		}
	}

	private boolean isAllowed(String path) {
		if ( path.contains("//") ) {
			// the path matcher ignores empty path segments, so would let
			// "/m//a" pass as "/m/a"; the database does not when viewing metadata
			return false;
		}
		for ( String pattern : paths ) {
			if ( pathMatcher.match(pattern, path) ) {
				return true;
			}
		}
		return false;
	}

	private GeneralDatumMetadata withRestrictedValues(@Nullable GeneralDatumMetadata existing,
			GeneralDatumMetadata metadata) {
		final Map<String, Object> restricted = restrictedValues(existing);
		return (restricted != null ? fromTree(combine(restricted, toTree(metadata), "")) : metadata);
	}

	private @Nullable Map<String, Object> restrictedValues(@Nullable GeneralDatumMetadata metadata) {
		return (metadata != null && !paths.isEmpty() ? select(toTree(metadata), "", false) : null);
	}

	/**
	 * Select the values of a tree that are, or are not, allowed by the policy.
	 *
	 * @param tree
	 *        the tree
	 * @param path
	 *        the path of the tree
	 * @param allowed
	 *        {@code true} to select the values the policy allows, {@code false}
	 *        to select all other values
	 * @return the selected values, or {@code null} if there are none
	 */
	private @Nullable Map<String, Object> select(Map<String, Object> tree, String path,
			boolean allowed) {
		Map<String, Object> result = null;
		for ( Entry<String, Object> e : tree.entrySet() ) {
			final String entryPath = path + "/" + e.getKey();
			final Map<String, Object> obj = objectValue(e.getValue());
			final Object value;
			if ( obj != null ) {
				value = select(obj, entryPath, allowed);
				if ( value == null ) {
					continue;
				}
			} else if ( isAllowed(entryPath) == allowed ) {
				value = e.getValue();
			} else {
				continue;
			}
			if ( result == null ) {
				result = new LinkedHashMap<>(tree.size());
			}
			result.put(e.getKey(), value);
		}
		return result;
	}

	/**
	 * Combine the values the policy does not allow with values it does allow.
	 *
	 * @param restricted
	 *        the values the policy does not allow
	 * @param allowed
	 *        the values the policy allows
	 * @param path
	 *        the path of the values
	 * @return the combined values
	 * @throws AuthorizationException
	 *         if both have a value for the same path, because then one must be
	 *         an object that holds values of the other
	 */
	@SuppressWarnings("unchecked")
	private static Map<String, Object> combine(Map<String, Object> restricted,
			Map<String, Object> allowed, String path) {
		final Map<String, Object> result = new LinkedHashMap<>(restricted);
		for ( Entry<String, Object> e : allowed.entrySet() ) {
			final String entryPath = path + "/" + e.getKey();
			Object value = e.getValue();
			if ( result.containsKey(e.getKey()) ) {
				if ( !(result.get(e.getKey()) instanceof Map<?, ?> r && value instanceof Map<?, ?> a) ) {
					throw accessDenied(entryPath);
				}
				value = combine((Map<String, Object>) r, (Map<String, Object>) a, entryPath);
			}
			result.put(e.getKey(), value);
		}
		return result;
	}

	/**
	 * Get an object value.
	 *
	 * @param value
	 *        the value
	 * @return the object, or {@code null} if {@code value} is not an object
	 *         with values of its own
	 */
	@SuppressWarnings("unchecked")
	private static @Nullable Map<String, Object> objectValue(@Nullable Object value) {
		return (value instanceof Map<?, ?> m && !m.isEmpty() ? (Map<String, Object>) m : null);
	}

	private static Map<String, Object> toTree(GeneralDatumMetadata metadata) {
		final Map<String, Object> tree = new LinkedHashMap<>(4);
		if ( metadata.getInfo() != null && !metadata.getInfo().isEmpty() ) {
			tree.put("m", metadata.getInfo());
		}
		if ( metadata.getPropertyInfo() != null && !metadata.getPropertyInfo().isEmpty() ) {
			tree.put("pm", metadata.getPropertyInfo());
		}
		if ( metadata.getTags() != null && !metadata.getTags().isEmpty() ) {
			tree.put("t", metadata.getTags());
		}
		return tree;
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	private static GeneralDatumMetadata fromTree(@Nullable Map<String, Object> tree) {
		final var result = new GeneralDatumMetadata();
		if ( tree != null ) {
			result.setInfo((Map) tree.get("m"));
			result.setPropertyInfo((Map) tree.get("pm"));
			result.setTags((Set) tree.get("t"));
		}
		return result;
	}

	private static AuthorizationException accessDenied(String path) {
		log.warn("Access DENIED to change metadata {} for token {}; policy restriction", path,
				SecurityUtils.currentTokenId());
		return new AuthorizationException(AuthorizationException.Reason.ACCESS_DENIED, path);
	}

}
