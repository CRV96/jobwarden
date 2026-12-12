package com.jobwarden.prep.entity;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import com.jobwarden.prep.dto.NewFeedback;
import com.jobwarden.prep.enums.Verdict;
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
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.jspecify.annotations.Nullable;

/**
 * The AI assistant's latest review of a question's answer: a question keeps one.
 */
@Entity
@Table(name = "prep_feedback")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // for JPA
public class PrepFeedbackEntity {

	/** 0 until it's first saved, when the database gives it one. */
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private long id;

	private long questionId;

	private long userId;

	private @Nullable Long answerId;

	private @Nullable Instant answerUpdatedAt;

	@Enumerated(EnumType.STRING)
	private @Nullable Verdict verdict;

	@JdbcTypeCode(SqlTypes.ARRAY)
	private List<String> works = new ArrayList<>();

	@JdbcTypeCode(SqlTypes.ARRAY)
	private List<String> fixes = new ArrayList<>();

	@JdbcTypeCode(SqlTypes.ARRAY)
	private List<String> risks = new ArrayList<>();

	private @Nullable String tighter;

	private @Nullable String asked;

	private @Nullable String reply;

	private @Nullable Long bestAnswerId;

	private @Nullable String bestWhy;

	private Instant createdAt;

	public PrepFeedbackEntity(long questionId, long userId) {
		this.questionId = questionId;
		this.userId = userId;
		this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	/**
	 * The review written again: a question keeps the latest.
	 *
	 * @param answerUpdatedAt when the version it read was last changed
	 * @param asked what the profile asked about the answer, if it did
	 */
	public void replace(NewFeedback feedback, @Nullable Instant answerUpdatedAt, @Nullable String asked) {
		this.answerId = feedback.answerId();
		this.answerUpdatedAt = answerUpdatedAt;
		this.verdict = feedback.verdict();
		this.works = new ArrayList<>(feedback.works());
		this.fixes = new ArrayList<>(feedback.fixes());
		this.risks = new ArrayList<>(feedback.risks());
		this.tighter = feedback.tighter();
		this.asked = asked;
		this.reply = feedback.reply();
		this.bestAnswerId = feedback.bestAnswerId();
		this.bestWhy = feedback.bestWhy();
		this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}
