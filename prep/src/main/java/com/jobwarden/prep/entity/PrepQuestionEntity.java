package com.jobwarden.prep.entity;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import com.jobwarden.prep.dto.NewPrepQuestion;
import com.jobwarden.prep.enums.QuestionCategory;
import com.jobwarden.prep.enums.QuestionSource;
import com.jobwarden.prep.enums.QuestionStatus;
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
 * A question of a prep.
 */
@Entity
@Table(name = "prep_questions")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // for JPA
public class PrepQuestionEntity {

	/** 0 until it's first saved, when the database gives it one. */
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private long id;

	private long prepId;

	private long userId;

	@Enumerated(EnumType.STRING)
	private QuestionCategory category;

	private String text;

	private @Nullable String lookingFor;

	@JdbcTypeCode(SqlTypes.ARRAY)
	private List<String> keyPoints = new ArrayList<>();

	@Enumerated(EnumType.STRING)
	private QuestionSource source;

	private @Nullable String sourceUrl;

	@Enumerated(EnumType.STRING)
	private QuestionStatus status = QuestionStatus.TODO;

	/** Ids of the cv module's stories: no foreign key across the modules. */
	@JdbcTypeCode(SqlTypes.ARRAY)
	private List<Long> storyIds = new ArrayList<>();

	private Instant createdAt;

	public PrepQuestionEntity(long prepId, long userId, NewPrepQuestion question) {
		this.prepId = prepId;
		this.userId = userId;
		this.category = question.category();
		this.text = question.text();
		this.lookingFor = question.lookingFor();
		this.keyPoints = new ArrayList<>(question.keyPoints());
		this.source = question.source();
		this.sourceUrl = question.sourceUrl();
		this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	public void changeStatus(QuestionStatus status) {
		this.status = status;
	}

	/**
	 * Something was written for it: a question still to do is drafted from now on.
	 */
	public void drafted() {
		if (this.status == QuestionStatus.TODO) {
			this.status = QuestionStatus.DRAFTED;
		}
	}

	public void changeStories(List<Long> storyIds) {
		this.storyIds = new ArrayList<>(storyIds);
	}

}
