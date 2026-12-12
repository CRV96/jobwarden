package com.jobwarden.prep.dto;

import java.util.List;

import com.jobwarden.prep.enums.Verdict;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

/**
 * A review the AI assistant saves; what the profile asked comes from its asks. Build it with {@link #builder()}.
 *
 * @param answerId the version it read; {@code null} for a comparison alone
 * @param bestAnswerId comparing the versions: the one to use
 */
@Builder
public record NewFeedback(@Nullable Long answerId, @Nullable Verdict verdict, List<String> works, List<String> fixes,
		List<String> risks, @Nullable String tighter, @Nullable String reply, @Nullable Long bestAnswerId,
		@Nullable String bestWhy) {

	public NewFeedback {
		works = (works == null) ? List.of() : List.copyOf(works);
		fixes = (fixes == null) ? List.of() : List.copyOf(fixes);
		risks = (risks == null) ? List.of() : List.copyOf(risks);
	}

}
