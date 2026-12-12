package com.jobwarden.prep.dto;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.jobwarden.prep.enums.PrepKind;
import com.jobwarden.prep.enums.QuestionStatus;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

/**
 * A prep, whole: its questions, each with its versions and its latest review, and what waits for the AI assistant.
 * Build it with {@link #builder()}.
 *
 * @param topic what a technical prep is about, e.g. Java and Spring
 * @param applicationId the job it's for, while the profile has it
 * @param questions in the order they were added
 * @param asks what the profile asked the AI assistant for and it hasn't done yet, the oldest first
 * @param suggestions what else the AI assistant suggests learning for it, a few words each, as it wrote them
 */
@Builder
public record Prep(long id, String title, PrepKind kind, @Nullable String topic, @Nullable Long applicationId,
		List<PrepQuestion> questions, List<PrepAsk> asks, List<String> suggestions, Instant updatedAt) {

	/** The most preps a profile keeps: one per interview of a busy search, and a few by topic. */
	public static final int MAX_PREPS = 50;

	/** The most questions a prep keeps: every classic one, and plenty more. */
	public static final int MAX_QUESTIONS = 80;

	/** The most asks that wait on a prep: a request does them all at once. */
	public static final int MAX_ASKS = 20;

	/** Also the title field's {@code maxlength}. */
	public static final int TITLE_MAX_LENGTH = 120;

	/** Also the topic field's {@code maxlength}. */
	public static final int TOPIC_MAX_LENGTH = 120;

	/** The most suggestions of what else to learn a prep keeps. */
	public static final int MAX_SUGGESTIONS = 12;

	/** The longest a suggestion is kept: a few words. */
	public static final int SUGGESTION_MAX_LENGTH = 80;

	public Prep {
		questions = (questions == null) ? List.of() : List.copyOf(questions);
		asks = (asks == null) ? List.of() : List.copyOf(asks);
		suggestions = (suggestions == null) ? List.of() : List.copyOf(suggestions);
	}

	public Optional<PrepQuestion> question(long questionId) {
		return this.questions.stream().filter(question -> question.id() == questionId).findFirst();
	}

	/**
	 * @return whether something about the question waits for the AI Assistant
	 */
	public boolean isAsked(long questionId) {
		return this.asks.stream().anyMatch(ask -> ask.questionId() != null && ask.questionId() == questionId);
	}

	/**
	 * @return how many of its questions the profile marked ready
	 */
	public long ready() {
		return this.questions.stream().filter(question -> question.status() == QuestionStatus.READY).count();
	}

}
