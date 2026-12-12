package com.jobwarden.prep.entity;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import com.jobwarden.prep.enums.TopicPriority;
import com.jobwarden.prep.enums.TopicStatus;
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
 * A study topic of a prep.
 */
@Entity
@Table(name = "prep_topics")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // for JPA
public class PrepTopicEntity {

	/** 0 until it's first saved, when the database gives it one. */
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private long id;

	private long prepId;

	private long userId;

	private String title;

	@Enumerated(EnumType.STRING)
	private TopicPriority priority = TopicPriority.SHOULD;

	private @Nullable String why;

	private @Nullable String notes;

	@JdbcTypeCode(SqlTypes.ARRAY)
	private List<String> keyPoints = new ArrayList<>();

	/** The places to learn it, as PrepJson writes them. */
	@JdbcTypeCode(SqlTypes.JSON)
	private String resources = "[]";

	@Enumerated(EnumType.STRING)
	private TopicStatus status = TopicStatus.TO_LEARN;

	private Instant createdAt;

	private Instant updatedAt;

	public PrepTopicEntity(long prepId, long userId, String title) {
		this.prepId = prepId;
		this.userId = userId;
		this.title = title;
		this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
		this.updatedAt = this.createdAt;
	}

	/**
	 * What the AI assistant wrote about it, in place of what it wrote before; how far along the profile is stays.
	 *
	 * @param resources as PrepJson writes them
	 */
	public void fill(String title, TopicPriority priority, @Nullable String why, @Nullable String notes,
			List<String> keyPoints, String resources) {
		this.title = title;
		this.priority = priority;
		this.why = why;
		this.notes = notes;
		this.keyPoints = new ArrayList<>(keyPoints);
		this.resources = resources;
		this.updatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

	public void changeStatus(TopicStatus status) {
		this.status = status;
		this.updatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}
