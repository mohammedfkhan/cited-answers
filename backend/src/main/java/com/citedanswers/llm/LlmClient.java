package com.citedanswers.llm;

/** Sends text to a large language model. Another provider can be added by implementing this. */
public interface LlmClient {

	/**
	 * Asks the model for a JSON reply.
	 * @param instructions trusted rules written by us
	 * @param input untrusted data: the user's question and document text
	 */
	String generateJson(String instructions, String input);

}
