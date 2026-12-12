package com.jobwarden.prep.mapper;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.jobwarden.prep.dto.QuizQuestion;
import com.jobwarden.prep.dto.StudyResource;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * What the prep module keeps as JSON: a study topic's resources, a quiz's questions, and an attempt's answers; without
 * the fields that have no value.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class PrepJson {

	private static final JsonMapper JSON = JsonMapper.builder()
		.changeDefaultPropertyInclusion(inclusion -> inclusion.withValueInclusion(JsonInclude.Include.NON_NULL))
		// What a record's methods add, e.g. QuizQuestion.isMultiple(), is written but not read back
		.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
		.build();

	public static String write(List<?> items) {
		return JSON.writeValueAsString(items);
	}

	public static List<StudyResource> resources(String json) {
		return JSON.readValue(json, new TypeReference<>() {
		});
	}

	public static List<QuizQuestion> questions(String json) {
		return JSON.readValue(json, new TypeReference<>() {
		});
	}

	/**
	 * @return the options chosen for each question, {@code null} for one not answered
	 */
	public static List<@Nullable List<Integer>> answers(String json) {
		return JSON.readValue(json, new TypeReference<>() {
		});
	}

}
