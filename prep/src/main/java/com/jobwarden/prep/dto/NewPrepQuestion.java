package com.jobwarden.prep.dto;

import java.util.List;
import java.util.Objects;

import com.jobwarden.prep.enums.QuestionCategory;
import com.jobwarden.prep.enums.QuestionSource;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

/**
 * A question to add to a prep. Build it with {@link #builder()}.
 */
@Builder
public record NewPrepQuestion(QuestionCategory category, String text, @Nullable String lookingFor,
		List<String> keyPoints, QuestionSource source, @Nullable String sourceUrl) {

	/**
	 * A builder can't make sure every required field is set, so a missing one fails here, right away.
	 */
	public NewPrepQuestion {
		Objects.requireNonNull(category, "category");
		Objects.requireNonNull(text, "text");
		Objects.requireNonNull(source, "source");
		keyPoints = (keyPoints == null) ? List.of() : List.copyOf(keyPoints);
	}

}
