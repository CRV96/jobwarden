package com.jobwarden.prep.entity;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.jspecify.annotations.Nullable;

/**
 * One time the profile took a quiz, or is taking it.
 */
@Entity
@Table(name = "prep_quiz_attempts")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // for JPA
public class PrepQuizAttemptEntity {

	/** 0 until it's first saved, when the database gives it one. */
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private long id;

	private long quizId;

	private long userId;

	/** The options chosen for each question so far, as PrepJson writes them. */
	@JdbcTypeCode(SqlTypes.JSON)
	private String answers = "[]";

	private int score;

	private @Nullable Instant finishedAt;

	private Instant createdAt;

	public PrepQuizAttemptEntity(long quizId, long userId) {
		this.quizId = quizId;
		this.userId = userId;
		this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	/**
	 * @param answers as PrepJson writes them
	 * @param finished whether that was the last question left
	 */
	public void answered(String answers, int score, boolean finished) {
		this.answers = answers;
		this.score = score;
		if (finished && this.finishedAt == null) {
			this.finishedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
		}
	}

}
