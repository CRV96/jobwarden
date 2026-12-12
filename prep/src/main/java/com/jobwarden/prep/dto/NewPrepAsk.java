package com.jobwarden.prep.dto;

import java.util.Objects;

import com.jobwarden.prep.enums.AskKind;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

/**
 * Something to ask the AI assistant for on a prep. Build it with {@link #builder()}.
 *
 * @param questionId required for a kind that {@link AskKind#isAboutAQuestion() is about a question}
 * @param answerId required for a review: the version to review
 * @param topicId for a kind that {@link AskKind#mayNameATopic() may name a study topic}: the one it's about
 * @param quizId for a quiz: the quiz whose mistakes to make it of
 */
@Builder
public record NewPrepAsk(AskKind kind, @Nullable Long questionId, @Nullable Long answerId, @Nullable Long topicId,
		@Nullable Long quizId, @Nullable String note) {

	/**
	 * A builder can't make sure every required field is set, so a missing one fails here, right away.
	 */
	public NewPrepAsk {
		Objects.requireNonNull(kind, "kind");
	}

}
