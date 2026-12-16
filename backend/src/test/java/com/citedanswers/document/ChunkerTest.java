package com.citedanswers.document;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ChunkerTest {

	private final Chunker chunker = new Chunker();

	@Test
	void blankTextGivesNoChunks() {
		assertThat(chunker.split(" \n ")).isEmpty();
	}

	@Test
	void shortTextStaysInOneChunk() {
		assertThat(chunker.split("Hello\nworld")).containsExactly("Hello world");
	}

	@Test
	void longTextKeepsEveryWordWholeAndOverlaps() {
		List<String> words = IntStream.range(0, 1000).mapToObj(i -> "word" + i).toList();

		List<String> chunks = chunker.split(String.join(" ", words));

		assertThat(chunks).hasSizeGreaterThan(1).allMatch(chunk -> chunk.length() <= Chunker.MAX_CHARS);
		// Every piece is an original word, and no original word is missing.
		assertThat(chunks.stream().flatMap(chunk -> List.of(chunk.split(" ")).stream()).collect(Collectors.toSet()))
			.containsExactlyInAnyOrderElementsOf(words);
		// The second chunk starts with text that is also in the first.
		assertThat(chunks.get(0)).contains(chunks.get(1).substring(0, 100));
	}

	@Test
	void textWithoutSpacesStillFinishes() {
		assertThat(chunker.split("a".repeat(5000))).allMatch(chunk -> chunk.length() <= Chunker.MAX_CHARS);
	}

}
