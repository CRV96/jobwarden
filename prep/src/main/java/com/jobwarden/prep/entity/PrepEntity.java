package com.jobwarden.prep.entity;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

import com.jobwarden.prep.enums.PrepKind;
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
 * A prep. Its questions, their versions and its asks name it by plain id, so loading a prep loads nothing else.
 */
@Entity
@Table(name = "preps")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // for JPA
public class PrepEntity {

	/** 0 until it's first saved, when the database gives it one. */
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private long id;

	private long userId;

	private String title;

	@Enumerated(EnumType.STRING)
	private PrepKind kind;

	private @Nullable String topic;

	/** The jobs module's job, by plain id: no foreign key across the modules in JPA. */
	private @Nullable Long applicationId;

	/** What else the AI assistant suggests learning for it. */
	@JdbcTypeCode(SqlTypes.ARRAY)
	private List<String> studySuggestions = new ArrayList<>();

	private Instant createdAt;

	private Instant updatedAt;

	public PrepEntity(long userId, PrepKind kind, String title, @Nullable String topic, @Nullable Long applicationId) {
		this.userId = userId;
		this.kind = kind;
		this.title = title;
		this.topic = topic;
		this.applicationId = applicationId;
		this.createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
		this.updatedAt = this.createdAt;
	}

	/**
	 * Its details, as the profile set them.
	 */
	public void change(String title, @Nullable String topic) {
		this.title = title;
		this.topic = topic;
		touch();
	}

	/**
	 * What else to learn for it, as the AI assistant suggests it now: those it suggested before go.
	 */
	public void suggest(List<String> suggestions) {
		this.studySuggestions = new ArrayList<>(suggestions);
		touch();
	}

	/**
	 * Something of it changed: a question, a version, a review. The list of preps shows those worked on last first.
	 */
	public void touch() {
		this.updatedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
	}

}
