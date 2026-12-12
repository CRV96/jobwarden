package com.jobwarden.prep.dto;

import java.time.Instant;

import com.jobwarden.prep.enums.AskKind;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

/**
 * Something the profile asked the AI assistant for on a prep, which waits there until a request does it. Build it with
 * {@link #builder()}.
 *
 * @param questionId the question it's about, for a kind that {@link AskKind#isAboutAQuestion() is about one}
 * @param answerId for a review: the version to review
 * @param topicId for a study plan or a quiz: the study topic it's about, when it names one
 * @param quizId for a quiz: the quiz whose mistakes to make it of, when it names one
 * @param note what the profile added, e.g. a question about the answer, or which questions to write
 */
@Builder
public record PrepAsk(long id, AskKind kind, @Nullable Long questionId, @Nullable Long answerId,
		@Nullable Long topicId, @Nullable Long quizId, @Nullable String note, Instant createdAt) {

	/** Also the note field's {@code maxlength}. */
	public static final int NOTE_MAX_LENGTH = 500;

}
