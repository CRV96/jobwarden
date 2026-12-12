package com.jobwarden.prep.dto;

import java.util.List;
import java.util.Optional;

import com.jobwarden.prep.enums.AnswerAuthor;
import com.jobwarden.prep.enums.QuestionCategory;
import com.jobwarden.prep.enums.QuestionSource;
import com.jobwarden.prep.enums.QuestionStatus;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

/**
 * A question of a prep, with the profile's answer to it in versions. Build it with {@link #builder()}.
 *
 * @param lookingFor what they're really asking, e.g. that you leave for something, not away from someone
 * @param keyPoints for a technical question: what a good answer covers
 * @param sourceUrl where it was read, when it came from the web
 * @param storyIds the story bank's stories that answer it, the best first
 * @param answers its versions, in the order they were written
 * @param feedback the AI assistant's latest review of its answer, or {@code null}
 */
@Builder(toBuilder = true)
public record PrepQuestion(long id, QuestionCategory category, String text, @Nullable String lookingFor,
		List<String> keyPoints, QuestionSource source, @Nullable String sourceUrl, QuestionStatus status,
		List<Long> storyIds, List<PrepAnswer> answers, @Nullable PrepFeedback feedback) {

	/** Also the question field's {@code maxlength}. */
	public static final int TEXT_MAX_LENGTH = 500;

	public static final int LOOKING_FOR_MAX_LENGTH = 600;

	public static final int KEY_POINTS_MAX = 10;

	public static final int KEY_POINT_MAX_LENGTH = 300;

	/** The most versions an answer has: enough to try a few ways of saying it. */
	public static final int MAX_VERSIONS = 6;

	public PrepQuestion {
		keyPoints = (keyPoints == null) ? List.of() : List.copyOf(keyPoints);
		storyIds = (storyIds == null) ? List.of() : List.copyOf(storyIds);
		answers = (answers == null) ? List.of() : List.copyOf(answers);
	}

	/**
	 * @return whether it can have another version: fewer than {@link #MAX_VERSIONS}
	 */
	public boolean hasRoomForVersion() {
		return this.answers.size() < MAX_VERSIONS;
	}

	public Optional<PrepAnswer> answer(long answerId) {
		return this.answers.stream().filter(answer -> answer.id() == answerId).findFirst();
	}

	/**
	 * @return the answer the person would give: their own latest version, else the AI assistant's latest; empty while
	 * it has none
	 */
	public Optional<PrepAnswer> mainAnswer() {
		return this.answers.reversed()
			.stream()
			.filter(answer -> answer.author() == AnswerAuthor.MINE)
			.findFirst()
			.or(() -> this.answers.isEmpty() ? Optional.empty() : Optional.of(this.answers.getLast()));
	}

}
