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
 * A quiz of a prep, as the AI assistant wrote it: it stays as it is.
 */
@Entity
@Table(name = "prep_quizzes")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // for JPA
public class PrepQuizEntity {

	/** 0 until it's first saved, when the database gives it one. */
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private long id;

	private long prepId;

	private long userId;

	private @Nullable Long topicId;

	private String title;

	/** Its questions, as PrepJson writes them. */
	@JdbcTypeCode(SqlTypes.JSON)
	private String questions;

	private Instant createdAt;

	public PrepQuizEntity(long prepId, long userId, @Nullable Long topicId, String title, String questions) {
		this.prepId = prepId;
		this.userId = userId;
		this.topicId = topicId;
		this.title = title;
		this.questions = questions;
		this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}
