package com.jobwarden.prep.dto;

import java.util.List;
import java.util.Objects;

import lombok.Builder;
import org.jspecify.annotations.Nullable;

/**
 * A quiz as the AI assistant wrote it. Build it with {@link #builder()}.
 *
 * @param topicId the prep's study topic it's on, if it's on one
 * @param fromQuizId the quiz whose mistakes it's made of, when the profile asked for that
 */
@Builder
public record NewQuiz(@Nullable Long topicId, @Nullable Long fromQuizId, String title, List<QuizQuestion> questions) {

	/**
	 * A builder can't make sure every required field is set, so a missing one fails here, right away.
	 */
	public NewQuiz {
		Objects.requireNonNull(title, "title");
		questions = (questions == null) ? List.of() : List.copyOf(questions);
	}

}
