package com.jobwarden.prep.entity;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import com.jobwarden.prep.enums.AnswerAuthor;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

/**
 * A version of a question's answer.
 */
@Entity
@Table(name = "prep_answers")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // for JPA
public class PrepAnswerEntity {

	/** 0 until it's first saved, when the database gives it one. */
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private long id;

	private long questionId;

	private long userId;

	@Enumerated(EnumType.STRING)
	private AnswerAuthor author;

	private @Nullable String label;

	private String text;

	private Instant createdAt;

	private Instant updatedAt;

	public PrepAnswerEntity(long questionId, long userId, AnswerAuthor author, @Nullable String label, String text) {
		this.questionId = questionId;
		this.userId = userId;
		this.author = author;
		this.label = label;
		this.text = text;
		this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
		this.updatedAt = this.createdAt;
	}

	/**
	 * The text, written again. Only the profile's own versions change: the service sees to it.
	 */
	public void rewrite(String text) {
		if (!text.equals(this.text)) {
			this.text = text;
			this.updatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
		}
	}

}
