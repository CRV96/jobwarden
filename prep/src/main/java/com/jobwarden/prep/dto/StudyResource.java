package com.jobwarden.prep.dto;

import java.util.Objects;

import com.jobwarden.prep.enums.ResourceKind;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

/**
 * A place to learn a study topic: the documentation, a course, a book, a video. Build it with {@link #builder()}.
 *
 * @param url where it is: http or https only
 * @param provider who offers it, e.g. Confluent, Coursera, O’Reilly
 * @param free whether it costs nothing, when that's known
 * @param note e.g. how long it takes, or the chapter to read
 */
@Builder
public record StudyResource(ResourceKind kind, String title, String url, @Nullable String provider,
		@Nullable Boolean free, @Nullable String note) {

	public static final int TITLE_MAX_LENGTH = 200;

	public static final int URL_MAX_LENGTH = 2000;

	public static final int PROVIDER_MAX_LENGTH = 80;

	public static final int NOTE_MAX_LENGTH = 200;

	/**
	 * A builder can't make sure every required field is set, so a missing one fails here, right away.
	 */
	public StudyResource {
		Objects.requireNonNull(kind, "kind");
		Objects.requireNonNull(title, "title");
		Objects.requireNonNull(url, "url");
	}

}
