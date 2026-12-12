package com.jobwarden.web.dto;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.jobwarden.prep.dto.PrepAsk;
import org.jspecify.annotations.Nullable;

/**
 * What waits for the AI Assistant on one thing of a prep, as its card lists it: a question, a study topic, a quiz, or
 * the whole prep, with the same note; e.g. notes and a quiz on one topic, in a line.
 *
 * @param first the first ask, which says what they're about
 * @param asks every ask on it, in the order they were made
 */
public record PrepAskGroup(PrepAsk first, List<PrepAsk> asks) {

	public PrepAskGroup {
		asks = List.copyOf(asks);
	}

	/**
	 * @return the asks, grouped by what they're about and their note, in the order of each group's first
	 */
	public static List<PrepAskGroup> of(List<PrepAsk> asks) {
		Map<List<@Nullable Object>, List<PrepAsk>> groups = new LinkedHashMap<>();
		for (PrepAsk ask : asks) {
			List<@Nullable Object> about = new ArrayList<>(4);
			about.add(ask.questionId());
			about.add(ask.topicId());
			about.add(ask.quizId());
			about.add(ask.note());
			groups.computeIfAbsent(about, key -> new ArrayList<>()).add(ask);
		}
		return groups.values().stream().map(same -> new PrepAskGroup(Objects.requireNonNull(same.getFirst()), same)).toList();
	}

}
