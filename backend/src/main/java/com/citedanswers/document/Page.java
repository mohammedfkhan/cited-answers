package com.citedanswers.document;

/** The text of one page. We keep the page number so citations can show it. */
public record Page(int number, String text) {
}
