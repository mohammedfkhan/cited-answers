package com.citedanswers.document;

import java.io.IOException;
import java.util.List;

import com.citedanswers.document.DocumentService.UploadResult;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** HTTP endpoints for documents. The logic lives in DocumentService. */
@RestController
@RequestMapping("/api/documents")
public class DocumentController {

	private final DocumentService service;

	public DocumentController(DocumentService service) {
		this.service = service;
	}

	// "consumes" rejects requests that are not file uploads with a 415 error.
	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	public UploadResult upload(@RequestParam("file") MultipartFile file) throws IOException {
		return service.upload(file.getOriginalFilename(), file.getBytes());
	}

	@GetMapping
	public List<DocumentSummary> list() {
		return service.list();
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable("id") long id) {
		service.delete(id);
	}

	@GetMapping("/{id}/chunks")
	public List<Chunk> chunks(@PathVariable("id") long id) {
		return service.getChunks(id);
	}

}
