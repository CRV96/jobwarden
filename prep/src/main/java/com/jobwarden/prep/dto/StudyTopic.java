package com.jobwarden.prep.dto;

import java.time.Instant;
import java.util.List;

import com.jobwarden.prep.enums.TopicPriority;
import com.jobwarden.prep.enums.TopicStatus;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

/**
 * Something to study for a prep, e.g. Kafka's partitions and consumer groups. Build it with {@link #builder()}.
 *
 * @param why why it matters for this interview, e.g. what the posting asks
 * @param notes what to know about it, to read: paragraphs, written for the profile by the AI assistant
 * @param keyPoints what to be able to say about it
 * @param resources where to learn more, the best first
 * @param status how far along the profile says it is
 */
@Builder
public record StudyTopic(long id, String title, TopicPriority priority, @Nullable String why, @Nullable String notes,
		List<String> keyPoints, List<StudyResource> resources, TopicStatus status, Instant updatedAt) {

	/** How fast notes are read: a careful pace, for technical text. */
	public static final int WORDS_A_MINUTE = 200;

	/** The most topics a prep keeps: a study plan has four to eight, and the profile adds its own. */
	public static final int MAX_TOPICS = 30;

	/** Also the topic field's {@code maxlength}. */
	public static final int TITLE_MAX_LENGTH = 200;

	public static final int WHY_MAX_LENGTH = 600;

	/** Some pages of reading: an overview, not a book. */
	public static final int NOTES_MAX_LENGTH = 15_000;

	public static final int KEY_POINTS_MAX = 12;

	public static final int KEY_POINT_MAX_LENGTH = 300;

	public static final int RESOURCES_MAX = 8;

	public StudyTopic {
		keyPoints = (keyPoints == null) ? List.of() : List.copyOf(keyPoints);
		resources = (resources == null) ? List.of() : List.copyOf(resources);
	}

	/**
	 * @return whether the AI assistant wrote something to read about it
	 */
	public boolean hasNotes() {
		return this.notes != null || !this.keyPoints.isEmpty() || !this.resources.isEmpty();
	}

	/**
	 * @return how many minutes its notes take to read, at about {@link #WORDS_A_MINUTE} words a minute, at least one; 0
	 * without notes
	 */
	public int minutesToRead() {
		if (this.notes == null || this.notes.isBlank()) {
			return 0;
		}
		int words = this.notes.strip().split("\\s+").length;
		return Math.max(1, Math.round(words / (float) WORDS_A_MINUTE));
	}

}
