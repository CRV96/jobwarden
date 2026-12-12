package com.jobwarden.prep.exception;

import com.jobwarden.common.exception.NotFoundException;

/**
 * The profile has no such prep, or deleted it.
 */
public class PrepNotFoundException extends NotFoundException {

	public PrepNotFoundException(long prepId) {
		super(PrepErrorCode.PREP_NOT_FOUND, "No prep " + prepId);
	}

}
