package com.jobwarden.prep.enums;

/**
 * Where a question came from.
 */
public enum QuestionSource {

	/** JobWarden's own list of the questions every interview asks. */
	CLASSIC,

	/** The profile wrote it. */
	MINE,

	/** The AI assistant wrote it. */
	AI,

	/** The job's interview brief, which the AI assistant wrote. */
	BRIEF

}
