/* ==================================================================
 * HtmlToPdfTemplateRendererTests.java - 30/12/2026 2:41:08 PM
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

package net.solarnetwork.central.user.billing.snf.pdf.test;

import static net.solarnetwork.central.user.billing.snf.pdf.HtmlToPdfTemplateRenderer.PDF_MIME_TYPE;
import static org.assertj.core.api.BDDAssertions.and;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.willAnswer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import net.solarnetwork.central.user.billing.snf.pdf.HtmlToPdfTemplateRenderer;
import net.solarnetwork.service.TemplateRenderer;

/**
 * Test cases for the {@link HtmlToPdfTemplateRenderer} class.
 *
 * @author matt
 * @version 1.0
 */
@SuppressWarnings("static-access")
@ExtendWith(MockitoExtension.class)
public class HtmlToPdfTemplateRendererTests {

	@Mock
	private TemplateRenderer htmlRenderer;

	private HtmlToPdfTemplateRenderer renderer;

	@BeforeEach
	public void setup() {
		renderer = new HtmlToPdfTemplateRenderer(htmlRenderer);
	}

	private PDDocument renderPdf(String body) throws IOException {
		final String html = """
				<html><head><style>body { font-family: sans-serif; }</style></head><body>%s</body></html>
				""".formatted(body);
		willAnswer(invocation -> {
			invocation.<OutputStream> getArgument(3).write(html.getBytes(StandardCharsets.UTF_8));
			return null;
		}).given(htmlRenderer).render(any(), any(), any(), any());
		final var out = new ByteArrayOutputStream();
		renderer.render(Locale.ENGLISH, PDF_MIME_TYPE, Map.of(), out);
		return PDDocument.load(out.toByteArray());
	}

	private static String text(PDDocument pdf) throws IOException {
		return new PDFTextStripper().getText(pdf).trim();
	}

	/**
	 * Get the names of the fonts of a document, without their subset prefixes,
	 * and if they are embedded.
	 */
	private static Map<String, Boolean> fonts(PDDocument pdf) throws IOException {
		final Map<String, Boolean> result = new TreeMap<>();
		for ( PDPage page : pdf.getPages() ) {
			for ( COSName name : page.getResources().getFontNames() ) {
				final PDFont font = page.getResources().getFont(name);
				result.put(font.getName().replaceFirst("^[A-Z]{6}[+]", ""), font.isEmbedded());
			}
		}
		return result;
	}

	@ParameterizedTest
	@ValueSource(strings = { "Whangārei, Taupō, Ōtāhuhu", "Łódź, Plzeň, București, İstanbul",
			"Москва, 30 декабря 2026 г.", "Αθήνα, 30 Δεκεμβρίου 2026", "Đà Nẵng",
			"\u2212\u202f12,50 kr" })
	public void letters(String text) throws IOException {
		for ( String style : new String[] { "font-weight: 400", "font-weight: 200", "font-weight: bold",
				"font-family: \"Andale Mono\",monospace" } ) {
			// WHEN
			try (PDDocument pdf = renderPdf("<p style='%s'>%s</p>".formatted(style, text))) {
				// THEN
				// @formatter:off
				and.then(text(pdf).replace('\u202f', ' '))
					.as("All letters shown with style %s", style)
					.isEqualTo(text.replace('\u202f', ' '))
					;
				// @formatter:on
			}
		}
	}

	@Test
	public void letters_fonts() throws IOException {
		// WHEN
		try (PDDocument pdf = renderPdf("<p>Whangārei</p><p><b>Taupō</b></p>")) {
			// THEN
			// @formatter:off
			and.then(fonts(pdf))
				.as("Standard fonts used, with embedded fonts for the letters they do not have, also in bold")
				.containsExactlyInAnyOrderEntriesOf(Map.of(
						"Helvetica", false,
						"Helvetica-Bold", false,
						"LiberationSans", true,
						"LiberationSans-Bold", true))
				;
			// @formatter:on
		}
	}

	@Test
	public void standardLetters_fonts() throws IOException {
		// WHEN
		try (PDDocument pdf = renderPdf("<p>Zürich – 12,50 €</p><p><b>São Paulo</b></p>")) {
			// THEN
			// @formatter:off
			and.then(text(pdf))
				.as("All letters shown")
				.contains("Zürich – 12,50 €", "São Paulo")
				;
			and.then(fonts(pdf))
				.as("Only the standard fonts used, which are not embedded")
				.containsExactlyInAnyOrderEntriesOf(Map.of("Helvetica", false, "Helvetica-Bold", false))
				;
			// @formatter:on
		}
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|',
			value = { "30 December 2026|true", "Whangārei|true", "30 grudnia 2026|true",
					"30 декабря 2026 г.|true", "30 tháng 12, 2026|true",
					"NZ$\u00a01\u202f234,56 \u2212 €|true", "''|true", "2026年12月30日|false",
					"2026년 12월 30일|false", "30 ديسمبر 2026|false", "30 दिसंबर 2026|false",
					"30 בדצמבר 2026|false", "30 ธันวาคม 2026|false" })
	public void canDisplay(String text, boolean expected) {
		// @formatter:off
		and.then(HtmlToPdfTemplateRenderer.canDisplay(text))
			.as("Can display '%s'", text)
			.isEqualTo(expected)
			;
		// @formatter:on
	}

}
