package com.jobwarden.prep.dto;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import lombok.Builder;
import org.jspecify.annotations.Nullable;

/**
 * A multiple-choice quiz the AI assistant wrote for a prep, with each time the profile took it. Build it with
 * {@link #builder()}.
 *
 * @param topicId the prep's study topic it's on, if it's on one
 * @param attempts each time the profile took it, or is taking it, the latest first
 */
@Builder
public record Quiz(long id, @Nullable Long topicId, String title, List<QuizQuestion> questions,
		List<QuizAttempt> attempts, Instant createdAt) {

	/** The most quizzes a prep keeps. */
	public static final int MAX_QUIZZES = 30;

	/** The most questions a quiz has: five to fifteen make a good one. */
	public static final int MAX_QUESTIONS = 20;

	public static final int TITLE_MAX_LENGTH = 200;

	/** A quiz is passed with this much right, out of 100. */
	public static final int PASS_PERCENT = 70;

	public Quiz {
		questions = (questions == null) ? List.of() : List.copyOf(questions);
		attempts = (attempts == null) ? List.of() : List.copyOf(attempts);
	}

	/**
	 * @return the attempt it's in the middle of, if it is
	 */
	public Optional<QuizAttempt> unfinished() {
		return this.attempts.stream().filter(attempt -> !attempt.isFinished()).findFirst();
	}

	/**
	 * @return the last time it finished it
	 */
	public Optional<QuizAttempt> last() {
		return this.attempts.stream().filter(QuizAttempt::isFinished).findFirst();
	}

	/**
	 * @return the time it got the most right, the earliest of those
	 */
	public Optional<QuizAttempt> best() {
		return this.attempts.reversed()
			.stream()
			.filter(QuizAttempt::isFinished)
			.max(Comparator.comparingInt(QuizAttempt::score));
	}

	/**
	 * @return the attempts it finished, the latest first
	 */
	public List<QuizAttempt> finished() {
		return this.attempts.stream().filter(QuizAttempt::isFinished).toList();
	}

	public boolean isPassed() {
		return best().filter(QuizAttempt::isPassed).isPresent();
	}

}
