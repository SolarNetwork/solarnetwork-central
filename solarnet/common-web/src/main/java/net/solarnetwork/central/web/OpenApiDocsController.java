/* ==================================================================
 * OpenApiDocsController.java - 17/12/2026 2:30:00 pm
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

package net.solarnetwork.central.web;

import static net.solarnetwork.util.ObjectUtils.requireNonNullArgument;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import io.swagger.v3.oas.annotations.Hidden;

/**
 * A web controller that serves a pre-generated OpenAPI document.
 *
 * <p>
 * The document is a static JSON resource, generated from the application's code
 * by its tests, so serving it needs no OpenAPI library at runtime and keeps
 * nothing of the document in memory. Extending classes add the request mapping,
 * for example:
 * </p>
 *
 * <pre>
 *
 * {
 * 	&#64;code
 *
 * 	&#64;Controller
 * 	&#64;RequestMapping(OpenApiDocsController.DEFAULT_PATH)
 * 	static class MyOpenApiDocsController extends OpenApiDocsController {
 *
 * 		public MyOpenApiDocsController() {
 * 			super(new ClassPathResource(DEFAULT_RESOURCE_PATH));
 * 		}
 *
 * 	}
 *
 * }
 * </pre>
 *
 * <p>
 * Responses carry an {@code ETag}, a hash of the document computed once when
 * the controller is created, and {@code Cache-Control: no-cache}: clients may
 * keep a copy, and revalidate it with {@code If-None-Match} to get a
 * {@literal 304} response while the document is unchanged. The entity tag is
 * weak, because a server may compress the response, and Tomcat does not
 * compress responses with a strong entity tag.
 * </p>
 *
 * <p>
 * The document is written by a {@code ResourceHttpMessageConverter}, which
 * Spring includes by default. An application that configures its own message
 * converters must order one before any JSON converter, which would otherwise
 * write the {@link Resource} object's properties instead of its content.
 * </p>
 *
 * <p>
 * If the document does not exist, a warning is logged when the controller is
 * created and requests get a {@literal 404} response: a missing document does
 * not stop the application.
 * </p>
 *
 * @author matt
 * @version 1.0
 */
@Hidden
public class OpenApiDocsController {

	/** The default request path of the document, under the context path. */
	public static final String DEFAULT_PATH = "/api-docs";

	/** The default classpath location of the document. */
	public static final String DEFAULT_RESOURCE_PATH = "openapi/api-docs.json";

	private static final Logger log = LoggerFactory.getLogger(OpenApiDocsController.class);

	private final Resource document;
	private final @Nullable String etag;

	/**
	 * Constructor.
	 *
	 * @param document
	 *        the OpenAPI document, in JSON
	 * @throws IllegalArgumentException
	 *         if {@code document} is {@code null}, or exists but cannot be read
	 */
	public OpenApiDocsController(Resource document) {
		super();
		this.document = requireNonNullArgument(document, "document");
		if ( document.exists() ) {
			this.etag = contentHash(document);
		} else {
			log.warn("The OpenAPI document [{}] does not exist, so it will not be served.", document);
			this.etag = null;
		}
	}

	/**
	 * Compute a hash of a resource's content, for an entity tag.
	 *
	 * @param resource
	 *        the resource
	 * @return the hash, as hex
	 * @throws IllegalArgumentException
	 *         if the resource cannot be read
	 */
	private static String contentHash(Resource resource) {
		try (InputStream in = resource.getInputStream()) {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] buf = new byte[8192];
			int len;
			while ( (len = in.read(buf)) >= 0 ) {
				digest.update(buf, 0, len);
			}
			return HexFormat.of().formatHex(digest.digest());
		} catch ( IOException e ) {
			throw new IllegalArgumentException(
					"The OpenAPI document [%s] cannot be read.".formatted(resource), e);
		} catch ( NoSuchAlgorithmException e ) {
			throw new IllegalStateException(e);
		}
	}

	/**
	 * Get the OpenAPI document.
	 *
	 * <p>
	 * A request with an {@code If-None-Match} header that matches the
	 * document's weak entity tag gets a {@literal 304} response with no body.
	 * </p>
	 *
	 * @return the document, or a {@literal 404} response if it does not exist
	 */
	@GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<Resource> openApiDocs() {
		final String etag = this.etag;
		if ( etag == null ) {
			return ResponseEntity.notFound().build();
		}
		// @formatter:off
		return ResponseEntity.ok()
				.contentType(MediaType.APPLICATION_JSON)
				.eTag("W/\"" + etag + '"')
				.cacheControl(CacheControl.noCache())
				.body(document);
		// @formatter:on
	}

	/**
	 * Get the document's entity tag.
	 *
	 * @return the entity tag, without quotes or the weak prefix, or
	 *         {@code null} if the document does not exist
	 */
	public final @Nullable String getEtag() {
		return etag;
	}

}
