package com.jobwarden.prep.service.impl;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

import com.jobwarden.common.exception.BusinessRuleException;
import com.jobwarden.prep.exception.PrepErrorCode;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

/**
 * How the prep module tidies what it keeps: the profile's texts and the AI assistant's alike.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
final class PrepTexts {

	/** The items with something in them, each once, at most {@code max}. */
	static List<String> items(Collection<String> items, int max, int maxLength) {
		Set<String> seen = new HashSet<>();
		return items.stream()
			.map(PrepTexts::text)
			.filter(Objects::nonNull)
			.filter(item -> seen.add(key(item)))
			.limit(max)
			.map(item -> Objects.requireNonNull(limited(item, maxLength)))
			.toList();
	}

	/**
	 * @throws BusinessRuleException when the text is longer than JobWarden keeps
	 */
	static @Nullable String limited(@Nullable String text, int maxLength) {
		if (text != null && text.length() > maxLength) {
			throw new BusinessRuleException(PrepErrorCode.TEXT_TOO_LONG, "A text is too long", String.valueOf(maxLength));
		}
		return text;
	}

	/**
	 * @return the link, if it's a web page's: a page shows it as one
	 */
	static @Nullable String link(@Nullable String url) {
		if (url == null) {
			return null;
		}
		String lower = url.toLowerCase(Locale.ROOT);
		return (lower.startsWith("https://") || lower.startsWith("http://")) ? url : null;
	}

	/**
	 * @return the text as it's compared: what makes two the same whatever the case and the spaces
	 */
	static String key(String text) {
		return text.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
	}

	/**
	 * @return the text without its ends' spaces, or {@code null} when there's nothing in it
	 */
	static @Nullable String text(@Nullable String text) {
		return (text == null || text.isBlank()) ? null : text.strip();
	}

}
