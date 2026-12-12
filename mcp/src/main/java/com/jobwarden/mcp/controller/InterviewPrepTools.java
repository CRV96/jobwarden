package com.jobwarden.mcp.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.jobwarden.cv.dto.Story;
import com.jobwarden.cv.service.StoryService;
import com.jobwarden.jobs.dto.ApplicationDetails;
import com.jobwarden.jobs.service.ApplicationService;
import com.jobwarden.prep.dto.NewFeedback;
import com.jobwarden.prep.dto.NewPrepQuestion;
import com.jobwarden.prep.dto.NewQuiz;
import com.jobwarden.prep.dto.NewStudyTopic;
import com.jobwarden.prep.dto.Prep;
import com.jobwarden.prep.dto.PrepAnswer;
import com.jobwarden.prep.dto.PrepAsk;
import com.jobwarden.prep.dto.PrepFeedback;
import com.jobwarden.prep.dto.PrepQuestion;
import com.jobwarden.prep.dto.Quiz;
import com.jobwarden.prep.dto.QuizAttempt;
import com.jobwarden.prep.dto.QuizQuestion;
import com.jobwarden.prep.dto.StudyResource;
import com.jobwarden.prep.dto.StudyTopic;
import com.jobwarden.prep.enums.AnswerAuthor;
import com.jobwarden.prep.enums.AskKind;
import com.jobwarden.prep.enums.PrepKind;
import com.jobwarden.prep.enums.QuestionCategory;
import com.jobwarden.prep.enums.QuestionSource;
import com.jobwarden.prep.enums.QuestionStatus;
import com.jobwarden.prep.enums.ResourceKind;
import com.jobwarden.prep.enums.TopicPriority;
import com.jobwarden.prep.enums.TopicStatus;
import com.jobwarden.prep.enums.Verdict;
import com.jobwarden.prep.service.PrepService;
import com.jobwarden.prep.service.PrepStudyService;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import tools.jackson.databind.JsonNode;

import org.springframework.stereotype.Component;

import static com.jobwarden.mcp.controller.JobTools.properties;
import static com.jobwarden.mcp.controller.Schemas.bool;
import static com.jobwarden.mcp.controller.Schemas.integer;
import static com.jobwarden.mcp.controller.Schemas.list;
import static com.jobwarden.mcp.controller.Schemas.object;
import static com.jobwarden.mcp.controller.Schemas.oneOf;
import static com.jobwarden.mcp.controller.Schemas.string;
import static com.jobwarden.mcp.controller.Schemas.strings;

/**
 * The Interview prep page's preps: the questions the profile prepares, its answers in versions, what it studies (topics
 * with notes and where to learn them) and the quizzes it takes, and what it asked the assistant for. A PREP request
 * hands out the asks and what they need; these save what the assistant writes, always beside the profile's own
 * versions, never over them. get_prep reads a prep in a conversation the profile started from the page, to talk an
 * answer through or learn a topic.
 */
@Component
@RequiredArgsConstructor
class InterviewPrepTools implements McpToolSet {

	/** The most questions one call adds: a request writes eight to twelve. */
	private static final int QUESTIONS_AT_ONCE = 20;

	/** The most of a version's text a request, or a whole prep, hands out: the question's own read has it all. */
	static final int VERSION_TEXT_LENGTH = 2_500;

	/** The most of the asks' questions and versions a request hands out, in characters; the rest wait for the next. */
	static final int ASKS_TEXT_LENGTH = 10_000;

	/** The most of the prep's questions' texts a request hands out, so new ones aren't the same. */
	private static final int QUESTIONS_TEXT_LENGTH = 4_000;

	/** The most topics one call saves: a study plan has four to eight. */
	private static final int TOPICS_AT_ONCE = 12;

	/** The most of a topic's notes a request hands out, for a quiz on it: get_prep has them whole. */
	static final int NOTES_TEXT_LENGTH = 3_000;

	/** The most mistakes a request hands out, for a quiz on them. */
	private static final int MISTAKES_MAX = 15;

	private final Profiles profiles;

	private final PrepService preps;

	private final PrepStudyService study;

	private final StoryService stories;

	private final ApplicationService applications;

	@Override
	public List<McpTool> tools() {
		return List.of(getPrep(), savePrepQuestions(), savePrepAnswer(), savePrepFeedback(), saveStudyTopics(),
				savePrepQuiz());
	}

	private McpTool getPrep() {
		return new McpTool("get_prep", "Get an interview prep",
				"An interview prep: its questions and study topics, or one question or topic whole.",
				object(properties(Profiles.ARGUMENT, Profiles.schema(), "prep_id", integer(), "question_id", integer(),
						"topic_id", integer()), "prep_id"),
				true, false, call -> {
					long userId = this.profiles.of(call);
					Prep prep = this.preps.find(userId, call.requiredNumber("prep_id"));
					Long questionId = call.number("question_id");
					if (questionId != null) {
						PrepQuestion question = prep.question(questionId)
							.orElseThrow(() -> new ToolException("The prep has no question " + questionId));
						return Map.of("prep", header(userId, prep), "question", question(question, PrepAnswer.TEXT_MAX_LENGTH));
					}
					List<StudyTopic> topics = this.study.findTopics(userId, prep.id());
					Long topicId = call.number("topic_id");
					if (topicId != null) {
						StudyTopic topic = topics.stream()
							.filter(found -> found.id() == topicId)
							.findFirst()
							.orElseThrow(() -> new ToolException("The prep has no topic " + topicId));
						return Map.of("prep", header(userId, prep), "topic", topic);
					}
					return Map.of("prep", header(userId, prep), "questions",
							prep.questions().stream().map(InterviewPrepTools::row).toList(), "topics",
							topics.stream().map(topic -> topic(topic, false)).toList());
				});
	}

	private McpTool savePrepQuestions() {
		return new McpTool("save_prep_questions", "Save prep questions",
				"Adds questions to an interview prep; those it has are skipped.",
				object(properties(Profiles.ARGUMENT, Profiles.schema(),
						"prep_id", integer(),
						"questions", list(object(properties(
								"category", oneOf(QuestionCategory.values()),
								"text", string(),
								"looking_for", string(),
								"key_points", strings(),
								"source_url", string()), "category", "text"))),
						"prep_id", "questions"),
				false, false, call -> {
					long userId = this.profiles.of(call);
					long prepId = call.requiredNumber("prep_id");
					List<NewPrepQuestion> written = call.items("questions")
						.stream()
						.limit(QUESTIONS_AT_ONCE)
						.map(question -> NewPrepQuestion.builder()
							.category(question.requiredConstant("category", QuestionCategory.class))
							.text(shortened(question.requiredString("text"), PrepQuestion.TEXT_MAX_LENGTH))
							.lookingFor(Texts.shortened(question.string("looking_for"), PrepQuestion.LOOKING_FOR_MAX_LENGTH))
							.keyPoints(question.strings("key_points", PrepQuestion.KEY_POINTS_MAX)
								.stream()
								.map(point -> shortened(point, PrepQuestion.KEY_POINT_MAX_LENGTH))
								.toList())
							.source(QuestionSource.AI)
							.sourceUrl(Texts.shortened(question.string("source_url"), 2000))
							.build())
						.toList();
					List<PrepQuestion> added = this.preps.addQuestions(userId, prepId, written);
					return Map.of("prep_id", prepId, "added", added.size(), "skipped", written.size() - added.size(),
							"page", "/prep/" + prepId);
				});
	}

	private McpTool savePrepAnswer() {
		return new McpTool("save_prep_answer", "Save a prep answer",
				"Adds your version of the answer to a prep question, beside the profile's own.",
				object(properties(Profiles.ARGUMENT, Profiles.schema(),
						"question_id", integer(),
						"text", string(),
						"label", string("A word or two, e.g. Shorter"),
						"story_ids", list(integer(), "The story bank's it tells")),
						"question_id", "text"),
				false, false, call -> {
					long userId = this.profiles.of(call);
					long questionId = call.requiredNumber("question_id");
					List<Long> storyIds = this.stories.findAll(userId, call.numbers("story_ids", 5))
						.stream()
						.map(Story::id)
						.toList();
					PrepAnswer saved = this.preps.addDraft(userId, questionId,
							Texts.shortened(call.string("label"), PrepAnswer.LABEL_MAX_LENGTH),
							shortened(call.requiredString("text"), PrepAnswer.TEXT_MAX_LENGTH), storyIds);
					return Map.of("question_id", questionId, "answer_id", saved.id(), "page",
							"/prep/" + this.preps.prepOf(userId, questionId) + "?q=" + questionId);
				});
	}

	private McpTool savePrepFeedback() {
		return new McpTool("save_prep_feedback", "Save a prep review",
				"Saves your review of a prep question's answer, replacing the previous.",
				object(properties(Profiles.ARGUMENT, Profiles.schema(),
						"question_id", integer(),
						"answer_id", integer(),
						"verdict", oneOf(Verdict.values()),
						"works", strings(),
						"fixes", strings(),
						"risks", strings(),
						"tighter", string(),
						"reply", string(),
						"best_answer_id", integer(),
						"best_why", string()),
						"question_id"),
				false, false, call -> {
					long userId = this.profiles.of(call);
					long questionId = call.requiredNumber("question_id");
					PrepFeedback saved = this.preps.saveFeedback(userId, questionId, NewFeedback.builder()
						.answerId(call.number("answer_id"))
						.verdict(call.constant("verdict", Verdict.class))
						.works(items(call.strings("works", PrepFeedback.ITEMS_MAX)))
						.fixes(items(call.strings("fixes", PrepFeedback.ITEMS_MAX)))
						.risks(items(call.strings("risks", PrepFeedback.ITEMS_MAX)))
						.tighter(Texts.shortened(call.string("tighter"), PrepAnswer.TEXT_MAX_LENGTH))
						.reply(Texts.shortened(call.string("reply"), PrepFeedback.REPLY_MAX_LENGTH))
						.bestAnswerId(call.number("best_answer_id"))
						.bestWhy(Texts.shortened(call.string("best_why"), PrepFeedback.ITEM_MAX_LENGTH))
						.build());
					return Map.of("question_id", questionId, "verdict", String.valueOf(saved.verdict()), "page",
							"/prep/" + this.preps.prepOf(userId, questionId) + "?q=" + questionId);
				});
	}

	private McpTool saveStudyTopics() {
		return new McpTool("save_study_topics", "Save study topics",
				"Saves an interview prep's study topics, with notes and resources; topic_id fills that one in. "
						+ "suggestions: more topics worth learning, a few words each.",
				object(properties(Profiles.ARGUMENT, Profiles.schema(),
						"prep_id", integer(),
						"topics", list(object(properties(
								"topic_id", integer(),
								"title", string(),
								"priority", oneOf(TopicPriority.values()),
								"why", string(),
								"notes", string(),
								"key_points", strings(),
								"resources", list(object(properties(
										"kind", oneOf(ResourceKind.values()),
										"title", string(),
										"url", string(),
										"provider", string(),
										"free", bool(),
										"note", string()), "kind", "title", "url"))), "title")),
						"suggestions", strings()),
						"prep_id", "topics"),
				false, false, call -> {
					long userId = this.profiles.of(call);
					long prepId = call.requiredNumber("prep_id");
					List<NewStudyTopic> written = call.items("topics")
						.stream()
						.limit(TOPICS_AT_ONCE)
						.map(topic -> NewStudyTopic.builder()
							.id(topic.number("topic_id"))
							.title(shortened(topic.requiredString("title"), StudyTopic.TITLE_MAX_LENGTH))
							.priority(topic.constant("priority", TopicPriority.class))
							.why(Texts.shortened(topic.string("why"), StudyTopic.WHY_MAX_LENGTH))
							.notes(Texts.shortened(topic.string("notes"), StudyTopic.NOTES_MAX_LENGTH))
							.keyPoints(topic.strings("key_points", StudyTopic.KEY_POINTS_MAX)
								.stream()
								.map(point -> shortened(point, StudyTopic.KEY_POINT_MAX_LENGTH))
								.toList())
							.resources(topic.items("resources")
								.stream()
								.limit(StudyTopic.RESOURCES_MAX)
								.map(InterviewPrepTools::resource)
								.toList())
							.build())
						.toList();
					List<StudyTopic> saved = this.study.saveTopics(userId, prepId, written);
					if (call.arguments().has("suggestions")) {
						this.study.saveSuggestions(userId, prepId, call.strings("suggestions", Prep.MAX_SUGGESTIONS)
							.stream()
							.map(suggestion -> shortened(suggestion, Prep.SUGGESTION_MAX_LENGTH))
							.toList());
					}
					return Map.of("prep_id", prepId, "topics",
							saved.stream().map(topic -> Map.of("topic_id", topic.id(), "title", topic.title())).toList(),
							"page", "/prep/" + prepId + "/study");
				});
	}

	private static StudyResource resource(ToolCall resource) {
		JsonNode free = resource.arguments().get("free");
		return StudyResource.builder()
			.kind(resource.requiredConstant("kind", ResourceKind.class))
			.title(shortened(resource.requiredString("title"), StudyResource.TITLE_MAX_LENGTH))
			.url(resource.requiredString("url"))
			.provider(Texts.shortened(resource.string("provider"), StudyResource.PROVIDER_MAX_LENGTH))
			.free((free != null && free.isBoolean()) ? free.asBoolean() : null)
			.note(Texts.shortened(resource.string("note"), StudyResource.NOTE_MAX_LENGTH))
			.build();
	}

	private McpTool savePrepQuiz() {
		return new McpTool("save_prep_quiz", "Save a prep quiz",
				"Saves a multiple-choice quiz for an interview prep: correct holds the right options' indexes, from 0.",
				object(properties(Profiles.ARGUMENT, Profiles.schema(),
						"prep_id", integer(),
						"title", string(),
						"topic_id", integer(),
						"from_quiz_id", integer(),
						"questions", list(object(properties(
								"text", string(),
								"options", strings(),
								"correct", list(integer()),
								"explanation", string()), "text", "options", "correct"))),
						"prep_id", "title", "questions"),
				false, false, call -> {
					long userId = this.profiles.of(call);
					long prepId = call.requiredNumber("prep_id");
					Quiz saved = this.study.addQuiz(userId, prepId, NewQuiz.builder()
						.topicId(call.number("topic_id"))
						.fromQuizId(call.number("from_quiz_id"))
						.title(shortened(call.requiredString("title"), Quiz.TITLE_MAX_LENGTH))
						.questions(call.items("questions")
							.stream()
							.limit(Quiz.MAX_QUESTIONS)
							.map(question -> QuizQuestion.builder()
								.text(shortened(question.requiredString("text"), QuizQuestion.TEXT_MAX_LENGTH))
								.options(question.strings("options", QuizQuestion.MAX_OPTIONS)
									.stream()
									.map(option -> shortened(option, QuizQuestion.OPTION_MAX_LENGTH))
									.toList())
								.correct(question.numbers("correct", QuizQuestion.MAX_OPTIONS)
									.stream()
									.map(Long::intValue)
									.toList())
								.explanation(Texts.shortened(question.string("explanation"),
										QuizQuestion.EXPLANATION_MAX_LENGTH))
								.build())
							.toList())
						.build());
					return Map.of("quiz_id", saved.id(), "questions", saved.questions().size(), "page",
							"/prep/" + prepId + "/quizzes/" + saved.id());
				});
	}

	/**
	 * What a PREP request hands out: the prep, the questions it has (to write others), and the asks, with the
	 * questions and versions they're about, as many as {@link #ASKS_TEXT_LENGTH} holds; the others wait for the next.
	 * For study plans and quizzes, the prep's topics, the notes of those asked about, and the mistakes to go over.
	 */
	PrepRequestView requestView(long userId, long prepId) {
		Prep prep = this.preps.find(userId, prepId);
		List<AskView> asks = new ArrayList<>();
		List<QuestionView> questions = new ArrayList<>();
		int length = 0;
		for (PrepAsk ask : prep.asks()) {
			Optional<PrepQuestion> about = Optional.ofNullable(ask.questionId()).flatMap(prep::question);
			QuestionView question = about.filter(found -> questions.stream().noneMatch(view -> view.id() == found.id()))
				.map(found -> question(found, VERSION_TEXT_LENGTH))
				.orElse(null);
			int added = (question == null) ? 0 : QuestionView.length(question);
			if (!asks.isEmpty() && length + added > ASKS_TEXT_LENGTH) {
				break;
			}
			length += added;
			if (question != null) {
				questions.add(question);
			}
			asks.add(new AskView(ask.kind(), ask.questionId(), ask.answerId(), ask.topicId(), ask.quizId(), ask.note()));
		}
		List<String> texts = new ArrayList<>();
		int textsLength = 0;
		for (PrepQuestion question : prep.questions()) {
			textsLength += question.text().length();
			if (textsLength > QUESTIONS_TEXT_LENGTH) {
				break;
			}
			texts.add(question.text());
		}
		boolean studies = asks.stream().anyMatch(ask -> ask.kind().mayNameATopic());
		List<TopicView> topics = List.of();
		List<MistakeView> mistakes = new ArrayList<>();
		if (studies) {
			List<Long> asked = asks.stream().map(AskView::topicId).filter(Objects::nonNull).toList();
			topics = this.study.findTopics(userId, prepId)
				.stream()
				.map(topic -> topic(topic, asked.contains(topic.id())))
				.toList();
			asks.stream()
				.map(AskView::quizId)
				.filter(Objects::nonNull)
				.distinct()
				.forEach(quizId -> mistakes.addAll(mistakes(this.study.findQuiz(userId, quizId))));
		}
		return new PrepRequestView(header(userId, prep), texts, asks, prep.asks().size() - asks.size(), questions,
				topics, mistakes.stream().limit(MISTAKES_MAX).toList());
	}

	/**
	 * @return what the profile got wrong the last time it finished the quiz
	 */
	private static List<MistakeView> mistakes(Quiz quiz) {
		QuizAttempt last = quiz.last().orElse(null);
		if (last == null) {
			return List.of();
		}
		List<MistakeView> missed = new ArrayList<>();
		for (int index = 0; index < quiz.questions().size(); index++) {
			QuizQuestion question = quiz.questions().get(index);
			List<Integer> chosen = Objects.requireNonNullElse(last.answer(index), List.of());
			if (!question.isRight(chosen)) {
				missed.add(new MistakeView(quiz.id(), question.text(), question.rightOptions(), options(question, chosen)));
			}
		}
		return missed;
	}

	private static List<String> options(QuizQuestion question, List<Integer> indexes) {
		return indexes.stream()
			.filter(index -> index >= 0 && index < question.options().size())
			.map(question.options()::get)
			.toList();
	}

	/**
	 * @param whole with its notes (as much as a request hands out) and key points
	 */
	private static TopicView topic(StudyTopic topic, boolean whole) {
		return new TopicView(topic.id(), topic.title(), topic.priority(), topic.status(),
				whole ? Texts.shortened(topic.notes(), NOTES_TEXT_LENGTH) : null,
				whole ? topic.keyPoints() : List.of());
	}

	/**
	 * @return whether the request's asks are about answers, which the story bank helps with
	 */
	static boolean aboutAnswers(PrepRequestView view) {
		return view.asks().stream().anyMatch(ask -> ask.kind().isAboutAQuestion());
	}

	private PrepHeader header(long userId, Prep prep) {
		Long jobId = prep.applicationId();
		String job = (jobId == null) ? null : this.applications.findById(userId, jobId)
			.map(InterviewPrepTools::jobName)
			.orElse(null);
		return new PrepHeader(prep.id(), prep.title(), prep.kind(), prep.topic(), (job == null) ? null : jobId, job);
	}

	private static String jobName(ApplicationDetails job) {
		return (job.company() == null) ? job.title() : job.title() + " at " + job.company();
	}

	private static QuestionRow row(PrepQuestion question) {
		return new QuestionRow(question.id(), question.category(), question.text(), question.status(),
				question.answers().size());
	}

	private static QuestionView question(PrepQuestion question, int textMax) {
		PrepFeedback feedback = question.feedback();
		return new QuestionView(question.id(), question.category(), question.text(), question.lookingFor(),
				question.keyPoints(), question.status(), question.storyIds(),
				question.answers()
					.stream()
					.map(answer -> new AnswerView(answer.id(), answer.author(), answer.label(),
							Objects.requireNonNull(Texts.shortened(answer.text(), textMax))))
					.toList(),
				(feedback == null) ? null : new FeedbackView(feedback.answerId(), feedback.verdict(), feedback.works(),
						feedback.fixes(), feedback.risks(), feedback.tighter(), feedback.asked(), feedback.reply(),
						feedback.bestAnswerId(), feedback.bestWhy()));
	}

	private static List<String> items(List<String> items) {
		return items.stream().map(item -> shortened(item, PrepFeedback.ITEM_MAX_LENGTH)).toList();
	}

	private static String shortened(String text, int maxLength) {
		return Objects.requireNonNull(Texts.shortened(text, maxLength));
	}

	/**
	 * @param jobId the job it's for, while the profile has it: get_job has it whole
	 * @param job its title and company
	 */
	record PrepHeader(long id, String title, PrepKind kind, @Nullable String topic, @Nullable Long jobId,
			@Nullable String job) {
	}

	/**
	 * @param versions how many versions its answer has
	 */
	record QuestionRow(long id, QuestionCategory category, String text, QuestionStatus status, int versions) {
	}

	/**
	 * @param answers its versions, in the order they were written: the profile's (MINE) and the assistant's (AI)
	 * @param feedback the latest review of its answer
	 */
	record QuestionView(long id, QuestionCategory category, String text, @Nullable String lookingFor,
			List<String> keyPoints, QuestionStatus status, List<Long> storyIds, List<AnswerView> answers,
			@Nullable FeedbackView feedback) {

		static int length(QuestionView question) {
			return question.text().length() + question.answers().stream().mapToInt(answer -> answer.text().length()).sum();
		}

	}

	record AnswerView(long id, AnswerAuthor author, @Nullable String label, String text) {
	}

	/**
	 * @param answerId the version it reviewed
	 * @param asked what the profile asked about the answer
	 */
	record FeedbackView(@Nullable Long answerId, @Nullable Verdict verdict, List<String> works, List<String> fixes,
			List<String> risks, @Nullable String tighter, @Nullable String asked, @Nullable String reply,
			@Nullable Long bestAnswerId, @Nullable String bestWhy) {
	}

	/**
	 * @param questionId the question it's about
	 * @param answerId for a review: the version to review
	 * @param topicId for a study plan or a quiz: the topic it's about
	 * @param quizId for a quiz: the quiz whose mistakes to go over
	 * @param note what the profile added
	 */
	record AskView(AskKind kind, @Nullable Long questionId, @Nullable Long answerId, @Nullable Long topicId,
			@Nullable Long quizId, @Nullable String note) {
	}

	/**
	 * @param notes for a topic asked about: what the profile reads about it
	 * @param keyPoints for a topic asked about
	 */
	record TopicView(long id, String title, TopicPriority priority, TopicStatus status, @Nullable String notes,
			List<String> keyPoints) {
	}

	/**
	 * A question the profile got wrong the last time it finished a quiz.
	 *
	 * @param right the right options' texts
	 * @param chose what it chose
	 */
	record MistakeView(long quizId, String question, List<String> right, List<String> chose) {
	}

	/**
	 * @param has the texts of the questions it has, the first ones
	 * @param asks what to do, in order
	 * @param asksLeft asks waiting beyond these, for the next request
	 * @param questions the questions the asks are about, with their versions
	 * @param topics for a study plan or a quiz: the prep's study topics, with the notes of those asked about
	 * @param mistakes for a quiz on mistakes: what the profile got wrong
	 */
	record PrepRequestView(PrepHeader prep, List<String> has, List<AskView> asks, int asksLeft,
			List<QuestionView> questions, List<TopicView> topics, List<MistakeView> mistakes) {
	}

}
