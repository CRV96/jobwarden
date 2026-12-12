package com.jobwarden.prep.exception;

import com.jobwarden.common.exception.NotFoundException;

/**
 * The profile has no such study topic, or deleted it.
 */
public class PrepTopicNotFoundException extends NotFoundException {

	public PrepTopicNotFoundException(long topicId) {
		super(PrepErrorCode.TOPIC_NOT_FOUND, "No study topic " + topicId);
	}

}
