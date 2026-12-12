package com.jobwarden.prep.enums;

/**
 * What a question is about, which the prep groups them by.
 */
public enum QuestionCategory {

	/** About the person and the move: tell me about yourself, why this company, salary. */
	HR,

	/** Tell me about a time…: answered with a story. */
	BEHAVIORAL,

	/** About a technology or how to build something. */
	TECHNICAL,

	/** Likely at this company, for this role. */
	COMPANY,

	/** A question for the person to ask them. */
	ASK_THEM

}
