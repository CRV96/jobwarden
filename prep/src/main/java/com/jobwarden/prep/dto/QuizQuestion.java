package com.jobwarden.prep.dto;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import lombok.Builder;
import org.jspecify.annotations.Nullable;

/**
 * A question of a quiz: its options, the right ones, and why. Build it with {@link #builder()}.
 *
 * @param correct the right options, by their index from 0: one, or more for a question that says to pick all that apply
 * @param explanation why the right ones are right, and the others not
 */
@Builder
public record QuizQuestion(String text, List<String> options, List<Integer> correct, @Nullable String explanation) {

	public static final int MIN_OPTIONS = 2;

	public static final int MAX_OPTIONS = 6;

	public static final int TEXT_MAX_LENGTH = 600;

	public static final int OPTION_MAX_LENGTH = 300;

	public static final int EXPLANATION_MAX_LENGTH = 1000;

	/**
	 * A builder can't make sure every required field is set, so a missing one fails here, right away.
	 */
	public QuizQuestion {
		Objects.requireNonNull(text, "text");
		options = (options == null) ? List.of() : List.copyOf(options);
		correct = (correct == null) ? List.of() : List.copyOf(correct);
	}

	/**
	 * @return whether more than one option is right: the page then lets the profile pick several
	 */
	public boolean isMultiple() {
		return this.correct.size() > 1;
	}

	public boolean isCorrect(int option) {
		return this.correct.contains(option);
	}

	/**
	 * @return whether the options chosen are the right ones: all of them, and no other
	 */
	public boolean isRight(@Nullable Collection<Integer> chosen) {
		return chosen != null && Set.copyOf(chosen).equals(Set.copyOf(this.correct));
	}


	/**
	 * @return the right options' texts, in order
	 */
	public List<String> rightOptions() {
		return this.correct.stream().filter(index -> index >= 0 && index < this.options.size()).map(this.options::get).toList();
	}

}
