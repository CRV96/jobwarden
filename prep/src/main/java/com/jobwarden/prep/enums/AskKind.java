package com.jobwarden.prep.enums;

/**
 * What the profile asked the AI assistant for, on a prep: it waits there until a request does it.
 */
public enum AskKind {

	/** More questions for the prep; the note may say which. */
	QUESTIONS,

	/** A draft answer to one question, from the CV and the story bank. */
	DRAFT,

	/** A review of one version of an answer; the note may ask something about it. */
	REVIEW,

	/** Which of a question's versions to use, and why. */
	COMPARE,

	/** A study plan, its topics with notes and where to learn them; or, naming a topic, that topic's. */
	STUDY,

	/** A quiz: on a topic when it names one, on what the profile got wrong in a quiz when it names that. */
	QUIZ;

	/**
	 * @return whether it's about one question, which it then names
	 */
	public boolean isAboutAQuestion() {
		return this == DRAFT || this == REVIEW || this == COMPARE;
	}

	/**
	 * @return whether it may name a study topic
	 */
	public boolean mayNameATopic() {
		return this == STUDY || this == QUIZ;
	}

}
