package com.jobwarden.prep.exception;

import com.jobwarden.common.exception.NotFoundException;

/**
 * The profile has no such quiz, or no such attempt at one: it deleted it.
 */
public class PrepQuizNotFoundException extends NotFoundException {

	public PrepQuizNotFoundException(String what) {
		super(PrepErrorCode.QUIZ_NOT_FOUND, "No " + what);
	}

}
