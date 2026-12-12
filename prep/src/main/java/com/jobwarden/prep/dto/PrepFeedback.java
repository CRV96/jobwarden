package com.jobwarden.prep.dto;

import java.time.Instant;
import java.util.List;

import com.jobwarden.prep.enums.Verdict;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

/**
 * The AI assistant's review of an answer: how good the version it read is, what works, what to fix, what risks
 * something; a tighter version; its reply to what the profile asked about it; and, comparing the versions, which to
 * use and why. Build it with {@link #builder()}.
 *
 * @param answerId the version it read, while it's there
 * @param answerUpdatedAt when that version was last changed when it read it: a later change makes the review old
 * @param verdict how good that version is; {@code null} for a comparison alone
 * @param asked what the profile asked about the answer, when it did
 * @param reply the AI assistant's reply to it
 * @param bestAnswerId comparing the versions: the one to use
 * @param bestWhy why that one
 */
@Builder
public record PrepFeedback(@Nullable Long answerId, @Nullable Instant answerUpdatedAt, @Nullable Verdict verdict,
		List<String> works, List<String> fixes, List<String> risks, @Nullable String tighter, @Nullable String asked,
		@Nullable String reply, @Nullable Long bestAnswerId, @Nullable String bestWhy, Instant createdAt) {

	/** The most points in each list: a review is read in a minute. */
	public static final int ITEMS_MAX = 6;

	public static final int ITEM_MAX_LENGTH = 600;

	public static final int REPLY_MAX_LENGTH = 2000;

	public PrepFeedback {
		works = (works == null) ? List.of() : List.copyOf(works);
		fixes = (fixes == null) ? List.of() : List.copyOf(fixes);
		risks = (risks == null) ? List.of() : List.copyOf(risks);
	}

	/**
	 * @return whether the version it read was changed since: the review is of an older text
	 */
	public boolean isOlderThan(PrepAnswer answer) {
		return this.answerId != null && this.answerId == answer.id() && this.answerUpdatedAt != null
				&& answer.updatedAt().isAfter(this.answerUpdatedAt);
	}

}
