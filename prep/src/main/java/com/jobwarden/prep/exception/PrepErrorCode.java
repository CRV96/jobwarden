package com.jobwarden.prep.exception;

import com.jobwarden.common.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PrepErrorCode implements ErrorCode {

	/** The profile has no such prep, or deleted it. */
	PREP_NOT_FOUND("PREP-001"),

	/** The prep has no such question any more. */
	QUESTION_NOT_FOUND("PREP-002"),

	/** The question has no such version of its answer any more. */
	ANSWER_NOT_FOUND("PREP-003"),

	TOO_MANY_PREPS("PREP-004"),
	TOO_MANY_QUESTIONS("PREP-005"),
	TOO_MANY_VERSIONS("PREP-006"),
	TOO_MANY_ASKS("PREP-007"),

	PREP_WITHOUT_TITLE("PREP-008"),
	QUESTION_WITHOUT_TEXT("PREP-009"),

	/** A text is longer than JobWarden keeps, e.g. an answer. */
	TEXT_TOO_LONG("PREP-010"),

	/** The AI assistant's versions stay as it wrote them: the profile changes a copy of its own. */
	AI_ANSWER_READ_ONLY("PREP-011"),

	/** A review needs a version with something written in it. */
	NOTHING_TO_REVIEW("PREP-012"),

	/** Comparing needs two versions at least. */
	NOTHING_TO_COMPARE("PREP-013"),

	/** A technical prep says what it's about. */
	PREP_WITHOUT_TOPIC("PREP-014"),

	/** A job's prep names the job. */
	PREP_WITHOUT_JOB("PREP-015"),

	TOO_MANY_TOPICS("PREP-016"),
	TOPIC_WITHOUT_TITLE("PREP-017"),

	/** The prep has no such study topic any more. */
	TOPIC_NOT_FOUND("PREP-018"),

	/** The prep has no such quiz any more, or no such attempt at one. */
	QUIZ_NOT_FOUND("PREP-019"),

	TOO_MANY_QUIZZES("PREP-020"),

	/** The AI assistant's quiz has no question with a few options and a right one among them. */
	QUIZ_WITHOUT_QUESTIONS("PREP-021"),

	/** A quiz on mistakes needs a finished attempt with something wrong in it. */
	NO_MISTAKES("PREP-022");

	private final String code;

}
