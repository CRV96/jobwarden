package com.jobwarden.prep.dto;

import java.time.Instant;

import com.jobwarden.prep.enums.PrepKind;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

/**
 * A prep as the list of preps shows it. Build it with {@link #builder()}.
 *
 * @param questions how many questions it has
 * @param ready how many of them the profile marked ready
 * @param asks how many asks wait for the AI assistant
 * @param topics how many study topics it has
 * @param known how many of them the profile knows
 * @param quizzes how many quizzes it has
 * @param passed how many of them the profile passed
 */
@Builder
public record PrepSummary(long id, String title, PrepKind kind, @Nullable String topic, @Nullable Long applicationId,
		long questions, long ready, long asks, long topics, long known, long quizzes, long passed, Instant updatedAt) {

	/**
	 * @return how ready the profile is, in percent: the questions it can answer, the topics it knows and the quizzes it
	 * passed, of all of them
	 */
	public int readiness() {
		long all = this.questions + this.topics + this.quizzes;
		return (all == 0) ? 0 : (int) ((this.ready + this.known + this.passed) * 100 / all);
	}

}
