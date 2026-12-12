package com.jobwarden.prep.dto;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

import lombok.Builder;
import org.jspecify.annotations.Nullable;

/**
 * One time the profile took a quiz, or is taking it. Build it with {@link #builder()}.
 *
 * @param answers the options it chose for each question, by their index from 0, in the quiz's order; {@code null} for
 * a question not answered yet
 * @param score how many it got right
 * @param total how many questions the quiz has
 * @param finishedAt when it answered the last question; {@code null} while it's taking it
 */
@Builder
public record QuizAttempt(long id, long quizId, List<@Nullable List<Integer>> answers, int score, int total,
		@Nullable Instant finishedAt, Instant createdAt) {

	public QuizAttempt {
		// List.copyOf takes no nulls, and a question not answered yet is one
		answers = (answers == null) ? List.of() : Collections.unmodifiableList(new ArrayList<>(answers));
	}

	public boolean isFinished() {
		return this.finishedAt != null;
	}

	/**
	 * @return the score out of 100, rounded down
	 */
	public int percent() {
		return (this.total == 0) ? 0 : this.score * 100 / this.total;
	}

	/**
	 * @return whether it's finished with at least {@link Quiz#PASS_PERCENT} right
	 */
	public boolean isPassed() {
		return isFinished() && percent() >= Quiz.PASS_PERCENT;
	}

	/**
	 * @param index the question's, from 0
	 * @return the options chosen, or {@code null} while it's not answered
	 */
	public @Nullable List<Integer> answer(int index) {
		return (index < this.answers.size()) ? this.answers.get(index) : null;
	}

	public boolean isAnswered(int index) {
		return answer(index) != null;
	}

	/**
	 * The order a question's options show in on this attempt: shuffled, so taking a quiz again asks for the answers, not
	 * where they were; the same each time the attempt shows the question. Answers name the options by their index in the
	 * quiz, whatever the order.
	 *
	 * @param index the question's, from 0
	 * @param options how many options it has
	 * @return the options' indexes, in the order they show
	 */
	public List<Integer> order(int index, int options) {
		long seed = this.id * 1_000_003L + index * 1_009L;
		return IntStream.range(0, options)
			.boxed()
			.sorted(Comparator.comparingLong(option -> mixed(seed + option)))
			.toList();
	}

	/** SplitMix64's finalizer: numbers next to each other come out far apart, the same each time. */
	private static long mixed(long value) {
		long mixed = value + 0x9E3779B97F4A7C15L;
		mixed = (mixed ^ (mixed >>> 30)) * 0xBF58476D1CE4E5B9L;
		mixed = (mixed ^ (mixed >>> 27)) * 0x94D049BB133111EBL;
		return mixed ^ (mixed >>> 31);
	}

	/**
	 * @return how many questions it answered
	 */
	public int answered() {
		return (int) this.answers.stream().filter(answer -> answer != null).count();
	}

	/**
	 * @return the first question not answered yet, from 0; {@link #total()} when all are
	 */
	public int next() {
		for (int index = 0; index < this.total; index++) {
			if (!isAnswered(index)) {
				return index;
			}
		}
		return this.total;
	}

}
