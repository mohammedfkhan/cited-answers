package com.citedanswers.document;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts.FontName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TextExtractorTest {

	private final TextExtractor extractor = new TextExtractor();

	@Test
	void keepsPdfPageNumbers() throws IOException {
		List<Page> pages = extractor.extract("Guide.PDF", pdfWithPages("first page", "second page"));

		assertThat(pages).extracting(Page::number).containsExactly(1, 2);
		assertThat(pages.get(1).text()).contains("second page");
	}

	@Test
	void rejectsUnsupportedAndDamagedFiles() {
		assertStatus("notes.docx", HttpStatus.UNSUPPORTED_MEDIA_TYPE);
		assertStatus("damaged.pdf", HttpStatus.UNPROCESSABLE_CONTENT);
	}

	private void assertStatus(String filename, HttpStatus expected) {
		assertThatThrownBy(() -> extractor.extract(filename, "not a real file".getBytes()))
			.isInstanceOfSatisfying(ResponseStatusException.class,
					e -> assertThat(e.getStatusCode()).isEqualTo(expected));
	}

	private static byte[] pdfWithPages(String... texts) throws IOException {
		try (PDDocument pdf = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
			for (String text : texts) {
				PDPage page = new PDPage();
				pdf.addPage(page);
				try (PDPageContentStream content = new PDPageContentStream(pdf, page)) {
					content.beginText();
					content.setFont(new PDType1Font(FontName.HELVETICA), 12);
					content.newLineAtOffset(50, 700);
					content.showText(text);
					content.endText();
				}
			}
			pdf.save(out);
			return out.toByteArray();
		}
	}

}
