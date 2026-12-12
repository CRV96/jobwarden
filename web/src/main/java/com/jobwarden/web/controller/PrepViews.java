package com.jobwarden.web.controller;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.jobwarden.cv.dto.Story;
import com.jobwarden.cv.service.StoryService;
import com.jobwarden.discover.dto.AiRequest;
import com.jobwarden.discover.service.DiscoveryService;
import com.jobwarden.identity.dto.User;
import com.jobwarden.jobs.dto.ApplicationDetails;
import com.jobwarden.jobs.service.ApplicationService;
import com.jobwarden.prep.dto.NewPrepAsk;
import com.jobwarden.prep.dto.Prep;
import com.jobwarden.prep.dto.PrepAnswer;
import com.jobwarden.prep.dto.PrepQuestion;
import com.jobwarden.prep.dto.Quiz;
import com.jobwarden.prep.dto.QuizAttempt;
import com.jobwarden.prep.dto.StudyTopic;
import com.jobwarden.prep.enums.QuestionCategory;
import com.jobwarden.prep.enums.QuestionStatus;
import com.jobwarden.prep.enums.ResourceKind;
import com.jobwarden.prep.enums.TopicStatus;
import com.jobwarden.prep.service.PrepService;
import com.jobwarden.prep.service.PrepStudyService;
import com.jobwarden.web.assistant.PromptCards;
import com.jobwarden.web.constants.ModelAttributes;
import com.jobwarden.web.constants.Views;
import com.jobwarden.web.dto.PrepAskGroup;
import com.jobwarden.web.dto.PrepCourse;
import com.jobwarden.web.enums.PrepTab;
import com.jobwarden.web.view.AssistantPrompts;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

import org.springframework.stereotype.Component;
import org.springframework.ui.Model;

/**
 * What an interview prep's page shows below its header, for each tab: what waits for the AI Assistant, the tabs, and
 * the tab's own part. The controllers of the prep's questions, study topics and quizzes all show it after a change, so
 * the assistant's part and the tabs' counts stay right; and ask the assistant through it, from any tab.
 */
@Component
@RequiredArgsConstructor
class PrepViews {

	private final PrepService preps;

	private final PrepStudyService study;

	private final ApplicationService applications;

	private final StoryService stories;

	private final DiscoveryService discovery;

	private final PromptCards promptCards;

	private final StudySuggestions suggestions;

	/**
	 * Asks the AI Assistant for things on the prep, in order, and for a request to do them, unless one waits already: a
	 * request hands out every ask waiting when the assistant picks it up. When one is refused, those before it still get
	 * their request.
	 */
	void ask(long userId, long prepId, List<NewPrepAsk> asks) {
		boolean asked = false;
		try {
			for (NewPrepAsk ask : asks) {
				this.preps.ask(userId, prepId, ask);
				asked = true;
			}
		} finally {
			if (asked && this.discovery.findLatestPrepRequest(userId, prepId)
				.filter(request -> request.status().isOpen())
				.isEmpty()) {
				this.discovery.createPrepRequest(userId, prepId);
			}
		}
	}

	/**
	 * The tab, as it shows with nothing picked: the first question, the list of quizzes.
	 */
	String show(Model model, User profile, long prepId, PrepTab tab, @Nullable Long questionId,
			@Nullable Long answerId) {
		return switch (tab) {
			case QUESTIONS -> questions(model, profile, prepId, questionId, answerId);
			case STUDY -> study(model, profile, prepId);
			case QUIZZES -> quizzes(model, profile, prepId);
		};
	}

	/**
	 * The questions, the one picked with the version of its answer shown, and what to ask about it.
	 *
	 * @param questionId the question picked, or {@code null} for the first
	 * @param answerId the version shown, or {@code null} for the one the person would give
	 */
	String questions(Model model, User profile, long prepId, @Nullable Long questionId, @Nullable Long answerId) {
		long userId = profile.id();
		Prep prep = common(model, profile, prepId, PrepTab.QUESTIONS).prep();
		PrepQuestion question = Optional.ofNullable(questionId)
			.flatMap(prep::question)
			.orElse(prep.questions().isEmpty() ? null : prep.questions().getFirst());
		PrepAnswer version = (question == null) ? null
				: Optional.ofNullable(answerId).flatMap(question::answer).or(question::mainAnswer).orElse(null);
		Map<QuestionCategory, List<PrepQuestion>> groups = prep.questions()
			.stream()
			.collect(Collectors.groupingBy(PrepQuestion::category, () -> new EnumMap<>(QuestionCategory.class),
					Collectors.toList()));
		List<PrepQuestion> listed = groups.values().stream().flatMap(List::stream).toList();
		int at = (question == null) ? -1 : listed.indexOf(question);
		model.addAttribute(ModelAttributes.PREP_CATEGORIES, QuestionCategory.values());
		model.addAttribute(ModelAttributes.PREP_STATUSES, QuestionStatus.values());
		model.addAttribute(ModelAttributes.PREP_GROUPS, groups);
		model.addAttribute(ModelAttributes.PREP_POSITION, at + 1);
		model.addAttribute(ModelAttributes.PREP_PREVIOUS, (at > 0) ? listed.get(at - 1) : null);
		model.addAttribute(ModelAttributes.PREP_NEXT, (at >= 0 && at < listed.size() - 1) ? listed.get(at + 1) : null);
		model.addAttribute(ModelAttributes.PREP_QUESTION, question);
		model.addAttribute(ModelAttributes.PREP_VERSION, version);
		model.addAttribute(ModelAttributes.PREP_QUESTION_ASKS, (question == null) ? List.of()
				: prep.asks().stream().filter(ask -> Objects.equals(ask.questionId(), question.id())).toList());
		model.addAttribute(ModelAttributes.PREP_STORIES, (question == null || question.storyIds().isEmpty()) ? Map.of()
				: this.stories.findAll(userId).stream().collect(Collectors.toMap(Story::id, Story::title)));
		model.addAttribute(ModelAttributes.PREP_DISCUSS, (question == null) ? null
				: this.promptCards.connected(AssistantPrompts.forConversation(profile.assistant(),
						discussion(userId, prep, question)), profile));
		return Views.PREP_MAIN_FRAGMENT;
	}

	/**
	 * The study topics, with what waits on each, the best score of its quizzes, and the apps to learn it in a
	 * conversation; every course suggested, together; and what to learn, to pick in its field of topics, which shows
	 * the topics typed that weren't added again, when the controller says which.
	 */
	String study(Model model, User profile, long prepId) {
		Shown shown = common(model, profile, prepId, PrepTab.STUDY);
		Prep prep = shown.prep();
		List<StudyTopic> topics = shown.topics();
		Map<Long, Integer> scores = new LinkedHashMap<>();
		for (Quiz quiz : shown.quizzes()) {
			Long topicId = quiz.topicId();
			quiz.best().ifPresent(best -> {
				if (topicId != null) {
					scores.merge(topicId, best.percent(), Math::max);
				}
			});
		}
		Set<String> links = new HashSet<>();
		model.addAttribute(ModelAttributes.PREP_COURSES, topics.stream()
			.flatMap(topic -> topic.resources()
				.stream()
				.filter(resource -> resource.kind() == ResourceKind.COURSE)
				.map(resource -> new PrepCourse(resource, topic.title())))
			.filter(course -> links.add(course.resource().url()))
			.toList());
		model.addAttribute(ModelAttributes.PREP_TOPIC_SCORES, scores);
		model.addAttribute(ModelAttributes.PREP_STUDY_SUGGESTIONS,
				this.suggestions.of(profile.id(), prep, shown.job(), topics));
		if (!model.containsAttribute(ModelAttributes.PREP_TYPED_TOPICS)) {
			model.addAttribute(ModelAttributes.PREP_TYPED_TOPICS, List.of());
		}
		model.addAttribute(ModelAttributes.PREP_TOPIC_STATUSES, TopicStatus.values());
		model.addAttribute(ModelAttributes.PREP_TOPIC_ASKS, topics.stream()
			.collect(Collectors.toMap(StudyTopic::id, topic -> prep.asks()
				.stream()
				.filter(ask -> Objects.equals(ask.topicId(), topic.id()))
				.toList())));
		model.addAttribute(ModelAttributes.PREP_TOPIC_QUIZZES, topics.stream()
			.collect(Collectors.toMap(StudyTopic::id, topic -> shown.quizzes()
				.stream()
				.filter(quiz -> Objects.equals(quiz.topicId(), topic.id()))
				.toList())));
		model.addAttribute(ModelAttributes.PREP_LEARN, topics.stream()
			.collect(Collectors.toMap(StudyTopic::id, topic -> this.promptCards.connected(
					AssistantPrompts.forConversation(profile.assistant(), learning(profile.id(), prep, topic)), profile))));
		return Views.PREP_MAIN_FRAGMENT;
	}

	/**
	 * The quizzes, each with its best score and how often it was taken.
	 */
	String quizzes(Model model, User profile, long prepId) {
		common(model, profile, prepId, PrepTab.QUIZZES);
		return Views.PREP_MAIN_FRAGMENT;
	}

	/**
	 * A quiz being taken: one of its questions, answered and marked or not yet; or, once it's finished and no question
	 * is asked for, the score.
	 *
	 * @param index the question to show, from 0; {@code null} for the next to answer, or the score when there's none
	 */
	String quiz(Model model, User profile, long prepId, QuizAttempt attempt, @Nullable Integer index) {
		Prep prep = common(model, profile, prepId, PrepTab.QUIZZES).prep();
		Quiz quiz = this.study.findQuiz(profile.id(), attempt.quizId());
		int at = (index != null && index >= 0 && index < quiz.questions().size()) ? index : attempt.next();
		model.addAttribute(ModelAttributes.PREP_QUIZ, quiz);
		model.addAttribute(ModelAttributes.PREP_ATTEMPT, attempt);
		model.addAttribute(ModelAttributes.PREP_QUIZ_INDEX, at);
		Long topicId = quiz.topicId();
		model.addAttribute(ModelAttributes.PREP_QUIZ_TOPIC,
				(topicId == null) ? null : this.study.findTopic(profile.id(), topicId));
		model.addAttribute(ModelAttributes.PREP_MISTAKES_ASKED,
				prep.asks().stream().anyMatch(ask -> Objects.equals(ask.quizId(), quiz.id())));
		return Views.PREP_MAIN_FRAGMENT;
	}

	/**
	 * What every tab shows: the prep and its job, the tabs with their counts, and what waits for the AI Assistant, with
	 * what each ask is about.
	 */
	private Shown common(Model model, User profile, long prepId, PrepTab tab) {
		long userId = profile.id();
		Prep prep = this.preps.find(userId, prepId);
		List<StudyTopic> topics = this.study.findTopics(userId, prepId);
		List<Quiz> quizzes = this.study.findQuizzes(userId, prepId);
		Optional<AiRequest> request = this.discovery.findLatestPrepRequest(userId, prepId);
		Long jobId = prep.applicationId();
		ApplicationDetails job = (jobId == null) ? null : this.applications.findById(userId, jobId).orElse(null);
		model.addAttribute(ModelAttributes.PREP, prep);
		model.addAttribute(ModelAttributes.PREP_JOB, job);
		model.addAttribute(ModelAttributes.PREP_TAB, tab);
		model.addAttribute(ModelAttributes.PREP_TABS, PrepTab.values());
		model.addAttribute(ModelAttributes.PREP_TOPICS, topics);
		model.addAttribute(ModelAttributes.PREP_TOPICS_BY_ID,
				topics.stream().collect(Collectors.toMap(StudyTopic::id, Function.identity())));
		model.addAttribute(ModelAttributes.PREP_QUIZZES, quizzes);
		model.addAttribute(ModelAttributes.PREP_QUIZZES_BY_ID,
				quizzes.stream().collect(Collectors.toMap(Quiz::id, Function.identity())));
		model.addAttribute(ModelAttributes.PREP_PASS_PERCENT, Quiz.PASS_PERCENT);
		model.addAttribute(ModelAttributes.PREP_ASK_GROUPS, PrepAskGroup.of(prep.asks()));
		model.addAttribute(ModelAttributes.PREP_ASSISTANT_REQUEST, request.orElse(null));
		model.addAttribute(ModelAttributes.PREP_ASSISTANT_PROMPT, request.filter(asked -> asked.status().isOpen())
			.map(asked -> this.promptCards.prompt(profile, asked.id()))
			.orElse(null));
		return new Shown(prep, job, topics, quizzes);
	}

	/**
	 * What starts a conversation about the question with the profile's assistant, which reads it and saves what they
	 * agree on through the MCP server.
	 */
	private static String discussion(long userId, Prep prep, PrepQuestion question) {
		return "Help me prepare for an interview with JobWarden: call get_prep with profile_id " + userId + ", prep_id "
				+ prep.id() + " and question_id " + question.id() + ", and talk my answer to that question through with "
				+ "me. Ask me what's missing; suggest how to say it, in my words, from my CV and story bank (get_cv, "
				+ "list_stories). When I like a version, save it with save_prep_answer; your review with "
				+ "save_prep_feedback. Write in the question's language.";
	}

	/**
	 * What starts a lesson on the topic with the profile's assistant: it explains, asks, and saves better notes when
	 * they agree on them.
	 */
	private static String learning(long userId, Prep prep, StudyTopic topic) {
		return "Teach me a topic for an interview with JobWarden: call get_prep with profile_id " + userId + ", prep_id "
				+ prep.id() + " and topic_id " + topic.id() + ". Start from its notes and key points; explain it step by "
				+ "step with examples, then ask me interview questions on it one at a time, and tell me what I got "
				+ "right and what I missed. When we're done, save better notes with save_study_topics (with its "
				+ "topic_id) if you have them. Write in the language of the prep.";
	}

	/**
	 * What every tab shows, as it was read for it.
	 *
	 * @param job the job the prep is for, while the profile has it
	 */
	private record Shown(Prep prep, @Nullable ApplicationDetails job, List<StudyTopic> topics, List<Quiz> quizzes) {
	}

}
