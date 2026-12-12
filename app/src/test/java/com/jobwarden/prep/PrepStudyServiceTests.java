package com.jobwarden.prep;

import java.util.List;
import java.util.stream.IntStream;

import com.jobwarden.TestcontainersConfiguration;
import com.jobwarden.common.exception.BusinessRuleException;
import com.jobwarden.prep.dto.NewPrep;
import com.jobwarden.prep.dto.NewPrepAsk;
import com.jobwarden.prep.dto.NewQuiz;
import com.jobwarden.prep.dto.NewStudyTopic;
import com.jobwarden.prep.dto.Prep;
import com.jobwarden.prep.dto.PrepAsk;
import com.jobwarden.prep.dto.PrepSummary;
import com.jobwarden.prep.dto.Quiz;
import com.jobwarden.prep.dto.QuizAttempt;
import com.jobwarden.prep.dto.QuizQuestion;
import com.jobwarden.prep.dto.StudyResource;
import com.jobwarden.prep.dto.StudyTopic;
import com.jobwarden.prep.enums.AskKind;
import com.jobwarden.prep.enums.PrepKind;
import com.jobwarden.prep.enums.ResourceKind;
import com.jobwarden.prep.enums.TopicPriority;
import com.jobwarden.prep.enums.TopicStatus;
import com.jobwarden.prep.exception.PrepErrorCode;
import com.jobwarden.prep.exception.PrepNotFoundException;
import com.jobwarden.prep.exception.PrepQuizNotFoundException;
import com.jobwarden.prep.exception.PrepTopicNotFoundException;
import com.jobwarden.prep.service.PrepService;
import com.jobwarden.prep.service.PrepStudyService;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.modulith.test.ApplicationModuleTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * What to study for an interview, and quizzes on it: the topics the AI Assistant writes, how far along the profile is
 * with each, and quizzes taken a question at a time, scored and passed or not.
 */
@ApplicationModuleTest
@Import(TestcontainersConfiguration.class)
class PrepStudyServiceTests {

	@Autowired
	private PrepService preps;

	@Autowired
	private PrepStudyService study;

	@Autowired
	private JdbcClient jdbc;

	private long userId;

	private long otherUserId;

	@BeforeEach
	void createProfiles() {
		this.jdbc.sql("TRUNCATE users CASCADE").update();
		this.userId = insertProfile("Robert");
		this.otherUserId = insertProfile("Someone else");
	}

	@Test
	void keepsTheAssistantsStudyPlanTheMostNeededFirstWithWebLinksAlone() {
		Prep prep = kafka();
		this.preps.ask(this.userId, prep.id(), NewPrepAsk.builder().kind(AskKind.STUDY).note("Kafka").build());

		List<StudyTopic> saved = this.study.saveTopics(this.userId, prep.id(), List.of(
				NewStudyTopic.builder().title("Kafka Streams").priority(TopicPriority.NICE).build(),
				NewStudyTopic.builder()
					.title(" Consumer groups ")
					.priority(TopicPriority.MUST)
					.why("The posting asks for Kafka.")
					.notes("**Partitions** keep order.")
					.keyPoints(List.of("One consumer per partition.", " ", "One consumer per partition."))
					.resources(List.of(resource("Kafka documentation", "https://kafka.apache.org/documentation/"),
							resource("Run this", "javascript:alert(1)"),
							resource("Kafka documentation again", "https://kafka.apache.org/documentation/"),
							resource(" ", "https://example.com/")))
					.build(),
				NewStudyTopic.builder().title(" ").build()));

		assertThat(saved).extracting(StudyTopic::title).containsExactly("Kafka Streams", "Consumer groups");
		// The most needed first
		List<StudyTopic> topics = this.study.findTopics(this.userId, prep.id());
		assertThat(topics).extracting(StudyTopic::title).containsExactly("Consumer groups", "Kafka Streams");
		StudyTopic groups = topics.getFirst();
		assertThat(groups.status()).isEqualTo(TopicStatus.TO_LEARN);
		assertThat(groups.keyPoints()).containsExactly("One consumer per partition.");
		// Web pages with a title, each once
		assertThat(groups.resources()).extracting(StudyResource::url).containsExactly("https://kafka.apache.org/documentation/");
		// The plan asked for is written
		assertThat(this.preps.find(this.userId, prep.id()).asks()).isEmpty();
		// Only the profile's
		assertThatExceptionOfType(PrepTopicNotFoundException.class)
			.isThrownBy(() -> this.study.findTopic(this.otherUserId, groups.id()));
	}

	@Test
	void rewritesATopicAndKeepsHowFarAlongTheProfileIs() {
		Prep prep = kafka();
		StudyTopic groups = topic(prep, "Consumer groups");
		this.study.changeStatus(this.userId, groups.id(), TopicStatus.KNOWN);
		this.preps.ask(this.userId, prep.id(), NewPrepAsk.builder().kind(AskKind.STUDY).topicId(groups.id()).build());
		this.preps.ask(this.userId, prep.id(), NewPrepAsk.builder().kind(AskKind.STUDY).note("Docker").build());

		this.study.saveTopics(this.userId, prep.id(), List.of(NewStudyTopic.builder()
			.id(groups.id())
			.title("Consumer groups")
			.priority(TopicPriority.MUST)
			.notes("Better notes.")
			.build()));

		StudyTopic rewritten = this.study.findTopic(this.userId, groups.id());
		assertThat(rewritten.notes()).isEqualTo("Better notes.");
		assertThat(rewritten.status()).isEqualTo(TopicStatus.KNOWN);
		// The notes asked for on the topic are written; the plan about Docker still waits
		assertThat(this.preps.find(this.userId, prep.id()).asks()).extracting(PrepAsk::note).containsExactly("Docker");
		PrepSummary summary = this.preps.findAll(this.userId).getFirst();
		assertThat(summary.topics()).isEqualTo(1);
		assertThat(summary.known()).isEqualTo(1);
		refused(PrepErrorCode.TOPIC_WITHOUT_TITLE, () -> this.study.addTopics(this.userId, prep.id(), List.of(" ", "")));
	}

	@Test
	void joinsTheNotesOfAPlanAskedForAgainAboutSomethingElse() {
		Prep prep = kafka();
		this.preps.ask(this.userId, prep.id(), NewPrepAsk.builder().kind(AskKind.STUDY).note("Kafka").build());
		this.preps.ask(this.userId, prep.id(), NewPrepAsk.builder().kind(AskKind.STUDY).note("Docker").build());
		this.preps.ask(this.userId, prep.id(), NewPrepAsk.builder().kind(AskKind.STUDY).note("Kafka").build());

		assertThat(this.preps.find(this.userId, prep.id()).asks()).extracting(PrepAsk::note).containsExactly("Kafka; Docker");
	}

	@Test
	void addsTopicsByTitleEachOnceAndNoneWhenTheyWouldBeTooMany() {
		Prep prep = kafka();

		List<StudyTopic> added = this.study.addTopics(this.userId, prep.id(),
				List.of(" Consumer groups ", "consumer  GROUPS", "Kafka Streams", " "));
		assertThat(added).extracting(StudyTopic::title).containsExactly("Consumer groups", "Kafka Streams");

		// One it has is given back, not added again
		List<StudyTopic> again = this.study.addTopics(this.userId, prep.id(), List.of("kafka streams", "Schema Registry"));
		assertThat(again).extracting(StudyTopic::id).first().isEqualTo(added.get(1).id());
		assertThat(this.study.findTopics(this.userId, prep.id())).hasSize(3);

		// Past the most a prep keeps, none of them; one it has still is given back
		this.study.addTopics(this.userId, prep.id(),
				IntStream.rangeClosed(4, StudyTopic.MAX_TOPICS).mapToObj(number -> "Topic " + number).toList());
		refused(PrepErrorCode.TOO_MANY_TOPICS,
				() -> this.study.addTopics(this.userId, prep.id(), List.of("Consumer groups", "One more")));
		assertThat(this.study.findTopics(this.userId, prep.id())).hasSize(StudyTopic.MAX_TOPICS);
		assertThat(this.study.addTopics(this.userId, prep.id(), List.of("Consumer groups"))).hasSize(1);
		assertThatExceptionOfType(PrepNotFoundException.class)
			.isThrownBy(() -> this.study.addTopics(this.otherUserId, prep.id(), List.of("Mine")));
	}

	@Test
	void keepsWhatElseTheAssistantSuggestsLearningInPlaceOfWhatItSuggestedBefore() {
		Prep prep = kafka();
		assertThat(prep.suggestions()).isEmpty();

		this.study.saveSuggestions(this.userId, prep.id(),
				List.of(" Kafka Streams ", "kafka streams", " ", "Schema Registry"));
		assertThat(this.preps.find(this.userId, prep.id()).suggestions()).containsExactly("Kafka Streams", "Schema Registry");

		this.study.saveSuggestions(this.userId, prep.id(),
				IntStream.rangeClosed(1, Prep.MAX_SUGGESTIONS + 1).mapToObj(number -> "Topic " + number).toList());
		assertThat(this.preps.find(this.userId, prep.id()).suggestions()).hasSize(Prep.MAX_SUGGESTIONS)
			.first()
			.isEqualTo("Topic 1");
		refused(PrepErrorCode.TEXT_TOO_LONG, () -> this.study.saveSuggestions(this.userId, prep.id(),
				List.of("x".repeat(Prep.SUGGESTION_MAX_LENGTH + 1))));
		assertThatExceptionOfType(PrepNotFoundException.class)
			.isThrownBy(() -> this.study.saveSuggestions(this.otherUserId, prep.id(), List.of("Mine")));
	}

	@Test
	void keepsTheQuestionsOfAQuizThatMakeSense() {
		Prep prep = kafka();
		StudyTopic groups = topic(prep, "Consumer groups");
		this.preps.ask(this.userId, prep.id(), NewPrepAsk.builder().kind(AskKind.QUIZ).topicId(groups.id()).build());

		Quiz quiz = this.study.addQuiz(this.userId, prep.id(), NewQuiz.builder()
			.topicId(groups.id())
			.title(" ")
			.questions(List.of(single(), multiple(),
					new QuizQuestion("One option?", List.of("Yes"), List.of(0), null),
					new QuizQuestion("All right?", List.of("Yes", "Also yes"), List.of(0, 1), null),
					new QuizQuestion("A blank option?", List.of("Yes", " "), List.of(0), null),
					new QuizQuestion("Nothing right?", List.of("No", "Neither"), List.of(5), null)))
			.build());

		assertThat(quiz.questions()).extracting(QuizQuestion::text)
			.containsExactly("What does a partition keep?", "Which are Kafka’s?");
		// Named after its topic when it has no title
		assertThat(quiz.title()).isEqualTo("Consumer groups");
		assertThat(quiz.topicId()).isEqualTo(groups.id());
		// The quiz asked for is written
		assertThat(this.preps.find(this.userId, prep.id()).asks()).isEmpty();
		refused(PrepErrorCode.QUIZ_WITHOUT_QUESTIONS, () -> this.study.addQuiz(this.userId, prep.id(),
				NewQuiz.builder().title("Empty").questions(List.of()).build()));
		assertThatExceptionOfType(PrepQuizNotFoundException.class)
			.isThrownBy(() -> this.study.findQuiz(this.otherUserId, quiz.id()));
	}

	@Test
	void scoresAQuizAQuestionAtATimeAndPassesItAtSeventyPercent() {
		Prep prep = kafka();
		Quiz quiz = this.study.addQuiz(this.userId, prep.id(),
				NewQuiz.builder().title("Kafka basics").questions(List.of(single(), multiple())).build());

		QuizAttempt attempt = this.study.start(this.userId, quiz.id());
		assertThat(attempt.total()).isEqualTo(2);
		assertThat(attempt.next()).isZero();
		// Taken again before it's finished: where it was left
		assertThat(this.study.start(this.userId, quiz.id()).id()).isEqualTo(attempt.id());
		// Each question's options in an order of the attempt's own, the same each time it's shown
		assertThat(attempt.order(1, 3)).containsExactlyInAnyOrder(0, 1, 2).isEqualTo(attempt.order(1, 3));

		QuizAttempt first = this.study.answer(this.userId, attempt.id(), 0, List.of(0));
		assertThat(first.score()).isEqualTo(1);
		assertThat(first.isFinished()).isFalse();
		assertThat(first.next()).isEqualTo(1);
		// An answer stands; nothing chosen is no answer
		assertThat(this.study.answer(this.userId, attempt.id(), 0, List.of(1)).answer(0)).containsExactly(0);
		assertThat(this.study.answer(this.userId, attempt.id(), 1, List.of()).isAnswered(1)).isFalse();

		// Some of the right options is wrong
		QuizAttempt done = this.study.answer(this.userId, attempt.id(), 1, List.of(1, 9));
		assertThat(done.isFinished()).isTrue();
		assertThat(done.score()).isEqualTo(1);
		assertThat(done.percent()).isEqualTo(50);
		assertThat(done.isPassed()).isFalse();
		assertThat(this.preps.findAll(this.userId).getFirst().passed()).isZero();

		QuizAttempt again = this.study.start(this.userId, quiz.id());
		assertThat(again.id()).isNotEqualTo(attempt.id());
		this.study.answer(this.userId, again.id(), 0, List.of(0));
		QuizAttempt passed = this.study.answer(this.userId, again.id(), 1, List.of(1, 0));
		assertThat(passed.percent()).isEqualTo(100);
		assertThat(passed.isPassed()).isTrue();

		Quiz taken = this.study.findQuiz(this.userId, quiz.id());
		assertThat(taken.finished()).hasSize(2);
		assertThat(taken.best().map(QuizAttempt::id)).contains(passed.id());
		assertThat(taken.isPassed()).isTrue();
		PrepSummary summary = this.preps.findAll(this.userId).getFirst();
		assertThat(summary.quizzes()).isEqualTo(1);
		assertThat(summary.passed()).isEqualTo(1);
		assertThat(summary.readiness()).isEqualTo(100);
		assertThatExceptionOfType(PrepQuizNotFoundException.class)
			.isThrownBy(() -> this.study.answer(this.otherUserId, again.id(), 0, List.of(0)));
	}

	@Test
	void asksForAQuizOnTheMistakesOnceThereAreSome() {
		Prep prep = kafka();
		StudyTopic groups = topic(prep, "Consumer groups");
		Quiz quiz = this.study.addQuiz(this.userId, prep.id(), NewQuiz.builder()
			.topicId(groups.id())
			.title("Kafka basics")
			.questions(List.of(single(), multiple()))
			.build());
		NewPrepAsk mistakes = NewPrepAsk.builder().kind(AskKind.QUIZ).quizId(quiz.id()).build();

		// Not taken yet: nothing to go over
		refused(PrepErrorCode.NO_MISTAKES, () -> this.preps.ask(this.userId, prep.id(), mistakes));
		QuizAttempt attempt = this.study.start(this.userId, quiz.id());
		this.study.answer(this.userId, attempt.id(), 0, List.of(1));
		this.study.answer(this.userId, attempt.id(), 1, List.of(0, 1));

		PrepAsk asked = this.preps.ask(this.userId, prep.id(), mistakes);
		// On the quiz's topic
		assertThat(asked.topicId()).isEqualTo(groups.id());
		this.study.addQuiz(this.userId, prep.id(), NewQuiz.builder()
			.topicId(groups.id())
			.fromQuizId(quiz.id())
			.title("Kafka basics: your mistakes")
			.questions(List.of(single()))
			.build());
		assertThat(this.preps.find(this.userId, prep.id()).asks()).isEmpty();
	}

	@Test
	void keepsATopicsQuizzesWhenItsDeleted() {
		Prep prep = kafka();
		StudyTopic groups = topic(prep, "Consumer groups");
		Quiz quiz = this.study.addQuiz(this.userId, prep.id(),
				NewQuiz.builder().topicId(groups.id()).title("Kafka basics").questions(List.of(single())).build());
		this.preps.ask(this.userId, prep.id(), NewPrepAsk.builder().kind(AskKind.STUDY).topicId(groups.id()).build());

		this.study.deleteTopic(this.userId, groups.id());

		assertThat(this.study.findTopics(this.userId, prep.id())).isEmpty();
		assertThat(this.study.findQuiz(this.userId, quiz.id()).topicId()).isNull();
		// What was asked about it goes with it
		assertThat(this.preps.find(this.userId, prep.id()).asks()).isEmpty();
	}

	private Prep kafka() {
		return this.preps.create(this.userId,
				NewPrep.builder().title("Kafka").kind(PrepKind.TECHNICAL).topic("Kafka").build());
	}

	private StudyTopic topic(Prep prep, String title) {
		return this.study.addTopics(this.userId, prep.id(), List.of(title)).getFirst();
	}

	private static QuizQuestion single() {
		return new QuizQuestion("What does a partition keep?", List.of("Its order", "Nothing"), List.of(0),
				"Each partition is an ordered log.");
	}

	private static QuizQuestion multiple() {
		return new QuizQuestion("Which are Kafka’s?", List.of("Topics", "Partitions", "Tables"), List.of(1, 0), null);
	}

	private static StudyResource resource(String title, String url) {
		return new StudyResource(ResourceKind.DOCS, title, url, null, null, null);
	}

	private static void refused(PrepErrorCode code, ThrowingCallable action) {
		assertThatExceptionOfType(BusinessRuleException.class).isThrownBy(action)
			.satisfies(refused -> assertThat(refused.getErrorCode()).isEqualTo(code));
	}

	private long insertProfile(String name) {
		return this.jdbc.sql("INSERT INTO users (name) VALUES (?) RETURNING id").param(name).query(Long.class).single();
	}

}
