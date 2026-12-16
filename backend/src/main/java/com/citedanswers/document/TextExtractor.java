package com.citedanswers.document;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Turns an uploaded file into pages of plain text. */
@Component
public class TextExtractor {

	public List<Page> extract(String filename, byte[] file) {
		String name = filename.toLowerCase(Locale.ROOT);
		if (name.endsWith(".pdf")) {
			return extractPdf(file);
		}
		if (name.endsWith(".txt")) {
			return List.of(new Page(1, new String(file, StandardCharsets.UTF_8)));
		}
		throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Only .pdf and .txt files are supported");
	}

	private List<Page> extractPdf(byte[] file) {
		try (PDDocument pdf = Loader.loadPDF(file)) {
			PDFTextStripper stripper = new PDFTextStripper();
			List<Page> pages = new ArrayList<>();
			for (int number = 1; number <= pdf.getNumberOfPages(); number++) {
				// Read one page at a time so we know which page the text came from.
				stripper.setStartPage(number);
				stripper.setEndPage(number);
				pages.add(new Page(number, stripper.getText(pdf)));
			}
			return pages;
		}
		catch (IOException e) {
			throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
					"Could not read this PDF. It may be damaged or password-protected", e);
		}
	}

}
