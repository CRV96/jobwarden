package com.jobwarden.prep.dto;

import java.util.List;
import java.util.Objects;

import com.jobwarden.prep.enums.TopicPriority;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

/**
 * A study topic as the AI assistant wrote it. Build it with {@link #builder()}.
 *
 * @param id the prep's topic it fills in, e.g. one the profile added with only a title; without, the topic with the
 * same title, if the prep has one, else a new one
 * @param priority {@link TopicPriority#SHOULD} when not given
 */
@Builder
public record NewStudyTopic(@Nullable Long id, String title, @Nullable TopicPriority priority, @Nullable String why,
		@Nullable String notes, List<String> keyPoints, List<StudyResource> resources) {

	/**
	 * A builder can't make sure every required field is set, so a missing one fails here, right away.
	 */
	public NewStudyTopic {
		Objects.requireNonNull(title, "title");
		keyPoints = (keyPoints == null) ? List.of() : List.copyOf(keyPoints);
		resources = (resources == null) ? List.of() : List.copyOf(resources);
	}

}
