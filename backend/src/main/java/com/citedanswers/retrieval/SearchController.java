package com.citedanswers.retrieval;

import java.util.List;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Shows what search finds, without an LLM. Useful for checking retrieval by itself. */
@RestController
public class SearchController {

	private final RetrievalService service;

	public SearchController(RetrievalService service) {
		this.service = service;
	}

	// POST keeps the question out of the URL, where it could end up in server logs.
	@PostMapping("/api/search")
	public List<RetrievedChunk> search(@RequestBody SearchRequest request) {
		return service.search(request.question());
	}

	public record SearchRequest(String question) {
	}

}
