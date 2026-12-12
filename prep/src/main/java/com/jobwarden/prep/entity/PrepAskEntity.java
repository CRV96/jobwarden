package com.jobwarden.prep.entity;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import com.jobwarden.prep.enums.AskKind;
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
 * Something the profile asked the AI assistant for on a prep: deleted once it's done.
 */
@Entity
@Table(name = "prep_asks")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // for JPA
public class PrepAskEntity {

	/** 0 until it's first saved, when the database gives it one. */
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private long id;

	private long prepId;

	private long userId;

	@Enumerated(EnumType.STRING)
	private AskKind kind;

	private @Nullable Long questionId;

	private @Nullable Long answerId;

	private @Nullable Long topicId;

	private @Nullable Long quizId;

	private @Nullable String note;

	private Instant createdAt;

	public PrepAskEntity(long prepId, long userId, AskKind kind, @Nullable Long questionId, @Nullable Long answerId,
			@Nullable Long topicId, @Nullable Long quizId) {
		this.prepId = prepId;
		this.userId = userId;
		this.kind = kind;
		this.questionId = questionId;
		this.answerId = answerId;
		this.topicId = topicId;
		this.quizId = quizId;
		this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	/**
	 * Asked again, maybe with another note: the latest one counts.
	 */
	public void changeNote(@Nullable String note) {
		this.note = note;
	}

}
