package com.jobwarden.prep.dto;

import java.util.List;
import java.util.Objects;

import com.jobwarden.prep.enums.PrepKind;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

/**
 * A prep to start, with the questions it starts with. Build it with {@link #builder()}.
 *
 * @param topic required for a technical prep
 * @param applicationId required for a job's prep
 */
@Builder
public record NewPrep(String title, PrepKind kind, @Nullable String topic, @Nullable Long applicationId,
		List<NewPrepQuestion> questions) {

	/**
	 * A builder can't make sure every required field is set, so a missing one fails here, right away.
	 */
	public NewPrep {
		Objects.requireNonNull(title, "title");
		Objects.requireNonNull(kind, "kind");
		questions = (questions == null) ? List.of() : List.copyOf(questions);
	}

}
