package com.jobwarden.web.dto;

import java.util.List;

import com.jobwarden.prep.enums.PrepKind;
import org.jspecify.annotations.Nullable;

/**
 * A prep to start, as the Interview prep page's form sends it: what for, its title, its topic for a technical one, and
 * its job for a job's. The service says what's missing.
 *
 * @param title left empty, the page makes one: the job's, or the topic
 * @param topics what a technical one is about, as chips typed or picked, e.g. Java and Spring Boot: together, its topic
 */
public record NewPrepForm(@Nullable PrepKind kind, @Nullable String title, List<String> topics,
		@Nullable Long applicationId) {

	/** The form as the page first shows it: for HR. */
	public static final NewPrepForm NEW = new NewPrepForm(PrepKind.HR, null, List.of(), null);

	public NewPrepForm {
		// Spring leaves it null when no chip is sent
		topics = (topics == null) ? List.of() : List.copyOf(topics);
	}

}
