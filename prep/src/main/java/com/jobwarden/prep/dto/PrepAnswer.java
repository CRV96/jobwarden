package com.jobwarden.prep.dto;

import java.time.Instant;

import com.jobwarden.prep.enums.AnswerAuthor;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

/**
 * A version of an answer: the profile's own, which it changes, or the AI assistant's, which stays as written. Build it
 * with {@link #builder()}.
 *
 * @param label what the AI assistant called it, e.g. Shorter; {@code null} for the profile's, which the page numbers
 */
@Builder
public record PrepAnswer(long id, AnswerAuthor author, @Nullable String label, String text, Instant updatedAt) {

	/** About three minutes spoken, and more: an answer is said, not read. Also the answer field's {@code maxlength}. */
	public static final int TEXT_MAX_LENGTH = 6000;

	public static final int LABEL_MAX_LENGTH = 40;

	public boolean isMine() {
		return this.author == AnswerAuthor.MINE;
	}

}
