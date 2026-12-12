package com.jobwarden.prep.exception;

import com.jobwarden.common.exception.NotFoundException;

/**
 * The prep has no such question any more.
 */
public class PrepQuestionNotFoundException extends NotFoundException {

	public PrepQuestionNotFoundException(long questionId) {
		super(PrepErrorCode.QUESTION_NOT_FOUND, "No question " + questionId);
	}

}
