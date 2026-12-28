/* ==================================================================
 * S3DestinationProperties.java - 11/04/2018 6:37:43 AM
 *
 * Copyright 2018 SolarNetwork.net Dev Team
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

package net.solarnetwork.central.datum.export.dest.s3;

import java.net.URI;
import java.util.Locale;
import org.jspecify.annotations.Nullable;
import software.amazon.awssdk.regions.PartitionMetadata;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Uri;
import software.amazon.awssdk.services.s3.S3Utilities;

/**
 * Service properties for the S3 export destination.
 *
 * @author matt
 * @version 2.2
 */
public class S3DestinationProperties {

	/** The default value for the {@code filenameTemplate} property. */
	public static final String DEFAULT_FILENAME_TEMPLATE = "data-export-{date}.{ext}";

	/**
	 * The default value for the {@code storageClass} property.
	 *
	 * @since 1.1
	 */
	public static final String DEFAULT_STORAGE_CLASS = "STANDARD";

	/** A filename parameter for the export date. */
	public static final String FILENAME_PARAM_DATE = "date";

	/** A filename parameter for the export extension. */
	public static final String FILENAME_PARAM_EXTENSION = "ext";

	/** The region to assume for a path that does not have one. */
	private static final Region DEFAULT_REGION = Region.US_WEST_2;

	private @Nullable String path;
	private String filenameTemplate = DEFAULT_FILENAME_TEMPLATE;
	private @Nullable String accessKey;
	private @Nullable String secretKey;
	private String storageClass = DEFAULT_STORAGE_CLASS;

	private @Nullable S3Uri uri;

	/**
	 * Test if the configuration appears valid.
	 *
	 * <p>
	 * This simply tests for non-null property values.
	 * </p>
	 *
	 * @return {@literal true} if the configuration appears valid
	 */
	public boolean isValid() {
		return (path != null && !path.isBlank() && filenameTemplate != null
				&& !filenameTemplate.isBlank());
	}

	/**
	 * Get the S3 path to export to.
	 *
	 * @return the S3 path
	 */
	public final @Nullable String getPath() {
		return path;
	}

	/**
	 * Set the S3 path to export to.
	 *
	 * <p>
	 * This should be a fully-qualified S3 path such as
	 * <code>region-endpoint/bucket-name/prefix</code>.
	 * </p>
	 *
	 * @param path
	 *        the S3 path to export to
	 */
	public final synchronized void setPath(@Nullable String path) {
		this.path = path;
		this.uri = null;
	}

	/**
	 * Get a URI from the configured path.
	 *
	 * @return the URI
	 * @throws IllegalArgumentException
	 *         if the configured path is not an AWS S3 path
	 */
	public synchronized @Nullable S3Uri getUri() {
		S3Uri result = uri;
		if ( result == null && path != null ) {
			String absUri = path;
			if ( absUri.startsWith("/") ) {
				absUri = "s3:/" + absUri;
			} else if ( !absUri.contains("://") ) {
				absUri = "https://" + absUri;
			}
			S3Utilities utils = S3Utilities.builder().region(DEFAULT_REGION).build();
			result = utils.parseUri(URI.create(absUri));
			requireAwsHost(result);
			uri = result;
		}
		return result;
	}

	/**
	 * Verify the host of a URI is an AWS one.
	 *
	 * <p>
	 * Only the region of the host is used to connect to S3, and the parser also
	 * accepts other hosts that look like {@code s3.region.example.com}.
	 * </p>
	 *
	 * @param uri
	 *        the URI
	 * @throws IllegalArgumentException
	 *         if the host is not an AWS one
	 */
	private static void requireAwsHost(S3Uri uri) {
		if ( "s3".equalsIgnoreCase(uri.uri().getScheme()) ) {
			// has a bucket name in place of a host
			return;
		}
		final String host = uri.uri().getHost();
		final String awsDomain = PartitionMetadata.of(uri.region().orElse(DEFAULT_REGION)).dnsSuffix();
		if ( host == null || !host.toLowerCase(Locale.ROOT).endsWith("." + awsDomain) ) {
			throw new IllegalArgumentException("Host [%s] is not an AWS S3 host.".formatted(host));
		}
	}

	/**
	 * Get a template for the output filename.
	 *
	 * @return the filename template
	 */
	public final String getFilenameTemplate() {
		return filenameTemplate;
	}

	/**
	 * Set a template for the output filename.
	 *
	 * <p>
	 * This template is allowed to contain parameters in the form
	 * <code>{key}</code>, which are replaced at runtime by the value of a
	 * parameter <code>key</code>, or an empty string if no such parameter
	 * exists.
	 * </p>
	 *
	 * @param filenameTemplate
	 *        the filename template to use; if {@code null} then
	 *        {@link #DEFAULT_FILENAME_TEMPLATE} will be used
	 */
	public final void setFilenameTemplate(String filenameTemplate) {
		this.filenameTemplate = filenameTemplate != null ? filenameTemplate : DEFAULT_FILENAME_TEMPLATE;
	}

	/**
	 * Get the S3 access key.
	 *
	 * @return the access key
	 */
	public final @Nullable String getAccessKey() {
		return accessKey;
	}

	/**
	 * Set the S3 access key.
	 *
	 * @param accessKey
	 *        the key to use
	 */
	public final void setAccessKey(@Nullable String accessKey) {
		this.accessKey = accessKey;
	}

	/**
	 * Get the S3 secret key.
	 *
	 * @return the S3 secret key
	 */
	public final @Nullable String getSecretKey() {
		return secretKey;
	}

	/**
	 * Set the S3 secret key.
	 *
	 * @param secretKey
	 *        the S3 secret key to use
	 */
	public final void setSecretKey(@Nullable String secretKey) {
		this.secretKey = secretKey;
	}

	/**
	 * Get the S3 storage class to use.
	 *
	 * @return the S3 storage class; defaults to {@link #DEFAULT_STORAGE_CLASS}
	 * @since 1.1
	 */
	public final String getStorageClass() {
		return storageClass;
	}

	/**
	 * Set the S3 storage class to use.
	 *
	 * @param storageClass
	 *        the S3 storage class to set; if {@code null} then
	 *        {@link #DEFAULT_STORAGE_CLASS} will be used
	 * @since 1.1
	 */
	public final void setStorageClass(String storageClass) {
		this.storageClass = storageClass != null ? storageClass : DEFAULT_STORAGE_CLASS;
	}

}
