package com.jobwarden.web.controller;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.jobwarden.cv.service.CvService;
import com.jobwarden.jobs.dto.ApplicationDetails;
import com.jobwarden.jobs.dto.InterviewBrief;
import com.jobwarden.jobs.service.ApplicationService;
import com.jobwarden.jobs.service.InterviewBriefService;
import com.jobwarden.prep.dto.NewPrep;
import com.jobwarden.prep.dto.NewPrepQuestion;
import com.jobwarden.prep.dto.Prep;
import com.jobwarden.prep.dto.PrepQuestion;
import com.jobwarden.prep.enums.AskKind;
import com.jobwarden.prep.enums.PrepKind;
import com.jobwarden.prep.enums.QuestionCategory;
import com.jobwarden.prep.enums.QuestionSource;
import com.jobwarden.web.dto.NewPrepForm;
import com.jobwarden.web.dto.TagSuggestion;
import com.jobwarden.web.enums.ClassicQuestion;
import com.jobwarden.web.enums.StudyCatalog;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

/**
 * What a new prep starts with, decided here rather than asked: for HR, the classic questions; for a job, those, its
 * interview brief's questions and the questions to ask them, and its title; for a technical topic, nothing yet: the AI Assistant writes them. The classic questions are in the profile's language.
 */
@Component
@RequiredArgsConstructor
class PrepStarts {

	/** The most topics suggested: the field shows a few at a time, those that match what's typed. */
	static final int TOPIC_SUGGESTIONS_MAX = 60;

	/** A CV's skill longer than this is a sentence, not a topic. */
	private static final int SKILL_MAX_LENGTH = 60;

	private final MessageSource messages;

	private final CvService cvs;

	private final ApplicationService applications;

	private final InterviewBriefService briefs;

	/**
	 * The prep the form asks for: for a job the profile hasn't, one without a job, which the service refuses.
	 */
	NewPrep of(long userId, NewPrepForm form) {
		PrepKind kind = (form.kind() == null) ? PrepKind.HR : form.kind();
		Long jobId = form.applicationId();
		ApplicationDetails job = (kind == PrepKind.JOB && jobId != null) ? this.applications.findById(userId, jobId)
			.orElse(null) : null;
		if (job != null) {
			return forJob(userId, job, form.title());
		}
		// The topic field stays in the form when another kind is picked: only a technical prep has one
		String topic = (kind == PrepKind.TECHNICAL) ? topic(form.topics()) : null;
		String title = text(form.title());
		return NewPrep.builder()
			.kind(kind)
			.title((title != null) ? title : (topic != null) ? shortened(topic) : message("interviewPrep.kind." + kind + ".title"))
			.topic(topic)
			.questions((kind == PrepKind.HR) ? classics() : List.of())
			.build();
	}

	/**
	 * A job's prep: the classic questions, then its brief's; its title the job's.
	 */
	NewPrep forJob(long userId, ApplicationDetails job, @Nullable String title) {
		List<NewPrepQuestion> questions = new ArrayList<>(classics());
		this.briefs.find(userId, job.id()).ifPresent(brief -> questions.addAll(fromBrief(brief)));
		String named = text(title);
		return NewPrep.builder()
			.kind(PrepKind.JOB)
			.title((named != null) ? named : shortened((job.company() == null) ? job.title() : job.company() + ": " + job.title()))
			.applicationId(job.id())
			.questions(questions)
			.build();
	}

	/**
	 * @return what the AI Assistant is asked for as the prep starts: a technical one has no questions to start with, and
	 * gets notes to read on its topic and a quiz too; a job's gets the questions its posting and company make likely;
	 * an HR one starts with all it needs
	 */
	static List<AskKind> asksAtStart(PrepKind kind) {
		return switch (kind) {
			case HR -> List.of();
			case TECHNICAL -> List.of(AskKind.QUESTIONS, AskKind.STUDY, AskKind.QUIZ);
			case JOB -> List.of(AskKind.QUESTIONS);
		};
	}

	/**
	 * The classic questions, in the profile's language.
	 */
	List<NewPrepQuestion> classics() {
		return Arrays.stream(ClassicQuestion.values())
			.map(classic -> NewPrepQuestion.builder()
				.category(classic.getCategory())
				.text(message(classic.questionKey()))
				.lookingFor(message(classic.looksForKey()))
				.source(QuestionSource.CLASSIC)
				.build())
			.toList();
	}

	private static List<NewPrepQuestion> fromBrief(InterviewBrief brief) {
		List<NewPrepQuestion> questions = new ArrayList<>();
		brief.questions().forEach(question -> questions.add(briefQuestion(QuestionCategory.COMPANY, question)));
		brief.askThem().forEach(question -> questions.add(briefQuestion(QuestionCategory.ASK_THEM, question)));
		return questions;
	}

	private static NewPrepQuestion briefQuestion(QuestionCategory category, String text) {
		return NewPrepQuestion.builder()
			.category(category)
			.text(shortened(text, PrepQuestion.TEXT_MAX_LENGTH))
			.source(QuestionSource.BRIEF)
			.build();
	}

	/**
	 * What a technical prep's topic field suggests: the skills of the profile's CV first, then the technologies the
	 * Study tab knows topics on; each once, whatever its case.
	 */
	List<TagSuggestion> topicSuggestions(long userId) {
		String fromCv = message("interviewPrep.topic.fromCv");
		Map<String, TagSuggestion> suggestions = new LinkedHashMap<>();
		for (String skill : this.cvs.find(userId).details().skills()) {
			String stripped = skill.strip();
			if (!stripped.isEmpty() && stripped.length() <= SKILL_MAX_LENGTH) {
				suggestions.putIfAbsent(stripped.toLowerCase(Locale.ROOT),
						new TagSuggestion(stripped, stripped, fromCv, null));
			}
		}
		for (StudyCatalog catalog : StudyCatalog.values()) {
			String technology = catalog.getTechnology();
			suggestions.putIfAbsent(technology.toLowerCase(Locale.ROOT), TagSuggestion.of(technology));
		}
		return suggestions.values().stream().limit(TOPIC_SUGGESTIONS_MAX).toList();
	}

	/** The topic's chips as one topic, each once whatever its case: "Java, Spring Boot"; none, {@code null}. */
	private static @Nullable String topic(List<String> chips) {
		Map<String, String> distinct = new LinkedHashMap<>();
		chips.stream()
			.map(String::strip)
			.filter(chip -> !chip.isEmpty())
			.forEach(chip -> distinct.putIfAbsent(chip.toLowerCase(Locale.ROOT), chip));
		return distinct.isEmpty() ? null : String.join(", ", distinct.values());
	}

	private String message(String code) {
		Locale locale = LocaleContextHolder.getLocale();
		String text = this.messages.getMessage(code, null, code, locale);
		return (text == null) ? code : text;
	}

	private static String shortened(String text) {
		return shortened(text, Prep.TITLE_MAX_LENGTH);
	}

	private static String shortened(String text, int maxLength) {
		String stripped = text.strip();
		return (stripped.length() <= maxLength) ? stripped : stripped.substring(0, maxLength - 1).strip() + "…";
	}

	private static @Nullable String text(@Nullable String text) {
		return (text == null || text.isBlank()) ? null : text.strip();
	}

}
