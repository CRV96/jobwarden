package com.jobwarden.prep.exception;

import com.jobwarden.common.exception.NotFoundException;

/**
 * The question has no such version of its answer any more.
 */
public class PrepAnswerNotFoundException extends NotFoundException {

	public PrepAnswerNotFoundException(long answerId) {
		super(PrepErrorCode.ANSWER_NOT_FOUND, "No answer " + answerId);
	}

}
