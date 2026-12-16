package com.citedanswers.answer;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** The main endpoint: ask a question, get an answer with citations. */
@RestController
public class AnswerController {

	private final AnswerService service;

	public AnswerController(AnswerService service) {
		this.service = service;
	}

	@PostMapping("/api/ask")
	public Answer ask(@RequestBody AskRequest request) {
		return service.answer(request.question());
	}

	public record AskRequest(String question) {
	}

}
