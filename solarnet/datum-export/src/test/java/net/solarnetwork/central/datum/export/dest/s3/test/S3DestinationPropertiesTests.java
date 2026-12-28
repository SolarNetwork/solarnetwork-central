/* ==================================================================
 * S3DestinationPropertiesTests.java - 11/04/2018 10:38:08 AM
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

package net.solarnetwork.central.datum.export.dest.s3.test;

import static org.assertj.core.api.BDDAssertions.from;
import static org.assertj.core.api.BDDAssertions.then;
import static org.assertj.core.api.BDDAssertions.thenIllegalArgumentException;
import static software.amazon.awssdk.regions.Region.AP_SOUTHEAST_2;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import net.solarnetwork.central.datum.export.dest.s3.S3DestinationProperties;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Uri;

/**
 * Test cases for the {@link S3DestinationProperties} class.
 * 
 * @author matt
 * @version 3.1
 */
public class S3DestinationPropertiesTests {

	@Test
	public void uriFromEndpointPathNoScheme() {
		// GIVEN
		S3DestinationProperties props = new S3DestinationProperties();
		props.setPath("s3-ap-southeast-2.amazonaws.com/my-bucket/folder");

		// WHEN
		S3Uri uri = props.getUri();

		// THEN
		// @formatter:off
		then(uri)
			.as("URI created from path")
			.isNotNull()
			.as("Region decoded")
			.returns(Optional.of(AP_SOUTHEAST_2), from(S3Uri::region))
			.as("Bucket decoded")			
			.returns(Optional.of("my-bucket"), from(S3Uri::bucket))
			.as("Key")
			.returns(Optional.of("folder"), from(S3Uri::key))
			;
		// @formatter:on
	}

	@Test
	public void uriFromEndpointPath() {
		// GIVEN
		S3DestinationProperties props = new S3DestinationProperties();
		props.setPath("http://s3-ap-southeast-2.amazonaws.com/my-bucket/folder");

		// WHEN
		S3Uri uri = props.getUri();

		// THEN
		// @formatter:off
		then(uri)
			.as("URI created from path")
			.isNotNull()
			.as("Region decoded")
			.returns(Optional.of(AP_SOUTHEAST_2), from(S3Uri::region))
			.as("Bucket decoded")			
			.returns(Optional.of("my-bucket"), from(S3Uri::bucket))
			.as("Key")
			.returns(Optional.of("folder"), from(S3Uri::key))
			.as("Scheme preserved")
			.returns("http", from((u) -> u.uri().getScheme()))
			;
		// @formatter:on
	}

	@Test
	public void uriFromBucketPath() {
		// GIVEN
		S3DestinationProperties props = new S3DestinationProperties();
		props.setPath("/my-bucket/folder");

		// WHEN
		S3Uri uri = props.getUri();

		// THEN
		// @formatter:off
		then(uri)
			.as("URI created from path")
			.isNotNull()
			.as("Region not specified")
			.returns(Optional.empty(), from(S3Uri::region))
			.as("Bucket decoded")			
			.returns(Optional.of("my-bucket"), from(S3Uri::bucket))
			.as("Key")
			.returns(Optional.of("folder"), from(S3Uri::key))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
			s3.us-west-2.amazonaws.com/my-bucket/folder              | us-west-2
			https://my-bucket.s3.us-west-2.amazonaws.com/folder      | us-west-2
			https://my-bucket.s3.amazonaws.com/folder                |
			https://s3.us-west-2.AmazonAWS.com/my-bucket/folder      | us-west-2
			https://s3.cn-north-1.amazonaws.com.cn/my-bucket/folder  | cn-north-1
			s3://my-bucket/folder                                    |
			""")
	public void uriFromAwsPath(String path, @Nullable String region) {
		// GIVEN
		S3DestinationProperties props = new S3DestinationProperties();
		props.setPath(path);

		// WHEN
		S3Uri uri = props.getUri();

		// THEN
		// @formatter:off
		then(uri)
			.as("URI created from path")
			.isNotNull()
			.as("Region decoded")
			.returns(Optional.ofNullable(region).map(Region::of), from(S3Uri::region))
			.as("Bucket decoded")
			.returns(Optional.of("my-bucket"), from(S3Uri::bucket))
			.as("Key")
			.returns(Optional.of("folder"), from(S3Uri::key))
			;
		// @formatter:on
	}

	@ParameterizedTest
	@ValueSource(strings = { "minio.example.com/my-bucket/folder", "s3.example.com/my-bucket/folder",
			"https://s3.us-east-1.wasabisys.com/my-bucket/folder",
			"https://my-bucket.s3.us-east-1.wasabisys.com/folder",
			"s3.us-west-000.backblazeb2.com/my-bucket/folder",
			"s3.us-west-2.amazonaws.com.example.com/my-bucket/folder",
			"s3.amazonaws.com.example.com/my-bucket/folder",
			"s3.us-west-2.example-amazonaws.com/my-bucket/folder", "my-bucket/folder",
			"not a path/folder" })
	public void uriFromOtherPath(String path) {
		// GIVEN
		S3DestinationProperties props = new S3DestinationProperties();
		props.setPath(path);

		// THEN
		// @formatter:off
		thenIllegalArgumentException()
			.as("A path that is not on AWS S3 is refused, not sent to AWS S3")
			.isThrownBy(props::getUri)
			;
		// @formatter:on
	}

}
