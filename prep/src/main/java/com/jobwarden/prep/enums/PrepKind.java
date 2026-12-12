package com.jobwarden.prep.enums;

/**
 * What a prep is for, which decides what it starts with.
 */
public enum PrepKind {

	/** HR and behavioral interviews: it starts with the classic questions. */
	HR,

	/** A technical interview on a topic, e.g. Java: the AI assistant writes its questions. */
	TECHNICAL,

	/**
	 * One job's interviews: the classic questions, the job's interview brief's, and those the AI assistant writes from
	 * the posting.
	 */
	JOB

}
