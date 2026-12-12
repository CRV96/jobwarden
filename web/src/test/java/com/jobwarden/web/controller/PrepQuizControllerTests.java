package com.jobwarden.web.controller;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import com.jobwarden.cv.service.StoryService;
import com.jobwarden.discover.service.DiscoveryService;
import com.jobwarden.identity.dto.User;
import com.jobwarden.identity.service.UserService;
import com.jobwarden.jobs.service.ApplicationService;
import com.jobwarden.jobs.service.JobFitService;
import com.jobwarden.prep.dto.NewPrepAsk;
import com.jobwarden.prep.dto.Prep;
import com.jobwarden.prep.dto.QuizAttempt;
import com.jobwarden.prep.enums.AskKind;
import com.jobwarden.prep.enums.PrepKind;
import com.jobwarden.prep.enums.TopicStatus;
import com.jobwarden.prep.service.PrepService;
import com.jobwarden.prep.service.PrepStudyService;
import com.jobwarden.web.user.CurrentUser;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static com.jobwarden.web.controller.PrepStudyControllerTests.kafka;
import static com.jobwarden.web.controller.PrepStudyControllerTests.quiz;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

/**
 * Taking an interview prep's quizzes: a question at a time, each marked as it's answered, then the score.
 */
@WebMvcTest(PrepQuizController.class)
@Import({ PrepViews.class, StudySuggestions.class })
class PrepQuizControllerTests {

	private static final User ROBERT = new User(1, "Robert", Instant.parse("2026-09-28T10:00:00Z"));

	private static final Instant NOW = Instant.parse("2026-12-01T10:00:00Z");

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private PrepService preps;

	@MockitoBean
	private PrepStudyService study;

	@MockitoBean
	private ApplicationService applications;

	@MockitoBean
	private JobFitService fits;

	@MockitoBean
	private StoryService stories;

	@MockitoBean
	private DiscoveryService discovery;

	@MockitoBean
	private CurrentUser currentUser;

	@MockitoBean
	private UserService users;

	@BeforeEach
	void selectRobert() {
		given(this.currentUser.get()).willReturn(Optional.of(ROBERT));
		given(this.discovery.findLatestPrepRequest(eq(1L), anyLong())).willReturn(Optional.empty());
		given(this.preps.find(1, 9)).willReturn(Prep.builder()
			.id(9)
			.title("Kafka")
			.kind(PrepKind.TECHNICAL)
			.questions(List.of())
			.asks(List.of())
			.updatedAt(NOW)
			.build());
		given(this.study.prepOfQuiz(1, 12)).willReturn(9L);
		given(this.study.findQuiz(1, 12)).willReturn(quiz());
		given(this.study.findTopic(1, 4)).willReturn(kafka(TopicStatus.LEARNING));
	}

	@Test
	void listsTheQuizzesWithTheirBestScore() {
		given(this.study.findQuizzes(1, 9)).willReturn(List.of(quiz(attempt(1, 1, List.of(0), List.of(2)))));

		assertThat(this.mvc.get().uri("/prep/9/quizzes")).hasStatusOk()
			.bodyText()
			.contains("Kafka basics", "2 questions", "taken once", "Best: 50%", "Take it again", "Last score",
					"/prep/9/quizzes/12/attempts/1", "A quiz from the AI Assistant");
	}

	@Test
	void startsAQuizAtItsFirstQuestion() {
		given(this.study.start(1, 12)).willReturn(attempt(50, 0, null, null));

		assertThat(this.mvc.post().uri("/prep/9/quizzes/12/start").header("HX-Request", "true")).hasStatusOk()
			.hasHeader("HX-Push-Url", "/prep/9/quizzes/12/attempts/50")
			.bodyText()
			.contains("Question 1 of 2", "What does a partition keep?", "type=\"radio\"", "name=\"option\"", "Its order",
					"Check", "0 of 2 answered", "Study: Consumer groups")
			.doesNotContain("Choose all that apply");
	}

	@Test
	void asksForEveryRightOptionWhenThereAreMore() {
		given(this.study.findAttempt(1, 50)).willReturn(attempt(50, 1, List.of(0), null));

		assertThat(this.mvc.get().uri("/prep/9/quizzes/12/attempts/50")).hasStatusOk()
			.bodyText()
			.contains("Question 2 of 2", "Which are Kafka’s?", "Choose all that apply", "type=\"checkbox\"", "data-quiz-keys",
					"<kbd", "Keys 1 to 3 choose, Enter checks")
			// Every option, each sent as its index in the quiz, in the attempt's order
			.contains("value=\"0\"", "value=\"1\"", "value=\"2\"", "Topics", "Partitions", "Tables");
	}

	@Test
	void marksTheAnswerWithWhy() {
		given(this.study.findAttempt(1, 50)).willReturn(attempt(50, 0, null, null));
		given(this.study.answer(1, 50, 0, List.of(0))).willReturn(attempt(50, 1, List.of(0), null));

		assertThat(this.mvc.post()
			.uri("/prep/9/quizzes/12/attempts/50/answer")
			.param("n", "1")
			.param("option", "0")
			.header("HX-Request", "true")).hasStatusOk()
			.bodyText()
			.contains("Right", "Your answer", "Why:", "Each partition is an ordered log.", "Next question", "1 right")
			.doesNotContain("See your score", "You missed this");
	}

	@Test
	void marksAWrongAnswerAndShowsTheRightOnes() {
		given(this.study.findAttempt(1, 50)).willReturn(attempt(50, 1, List.of(0), null));
		given(this.study.answer(1, 50, 1, List.of(0, 2))).willReturn(attempt(50, 1, List.of(0), List.of(0, 2)));

		assertThat(this.mvc.post()
			.uri("/prep/9/quizzes/12/attempts/50/answer")
			.param("n", "2")
			.param("option", "0", "2")
			.header("HX-Request", "true")).hasStatusOk()
			.bodyText()
			// The right option not chosen says so
			.contains("Not quite", "ph-x-circle", "You missed this", "See your score", "Question 2: wrong");
	}

	@Test
	void saysToChooseAnAnswerFirst() {
		given(this.study.findAttempt(1, 50)).willReturn(attempt(50, 0, null, null));
		given(this.study.answer(1, 50, 0, List.of())).willReturn(attempt(50, 0, null, null));

		assertThat(this.mvc.post().uri("/prep/9/quizzes/12/attempts/50/answer").param("n", "1").header("HX-Request", "true"))
			.hasStatusOk()
			.bodyText()
			.contains("Choose an answer first.", "Question 1 of 2");
	}

	@Test
	void showsTheScoreNotPassedWithTheMistakesToGoOver() {
		given(this.study.findAttempt(1, 50)).willReturn(attempt(50, 1, List.of(0), List.of(2)));

		assertThat(this.mvc.get().uri("/prep/9/quizzes/12/attempts/50")).hasStatusOk()
			.bodyText()
			.contains("50%", "Not passed yet", "1 of 2 right · 70% passes", "Quiz me on my mistakes",
					"Right answer: Topics · Partitions", "Read the notes again", "Take it again")
			.doesNotContain("I know");
	}

	@Test
	void showsTheScorePassedAndOffersToMarkTheTopicKnown() {
		given(this.study.findAttempt(1, 50)).willReturn(attempt(50, 2, List.of(0), List.of(0, 1)));

		assertThat(this.mvc.get().uri("/prep/9/quizzes/12/attempts/50")).hasStatusOk()
			.bodyText()
			.contains("100%", "Passed", "I know “Consumer groups”")
			.doesNotContain("Quiz me on my mistakes", "Right answer:");
	}

	@Test
	void marksTheTopicKnown() {
		given(this.study.findAttempt(1, 50)).willReturn(attempt(50, 2, List.of(0), List.of(0, 1)));

		assertThat(this.mvc.post().uri("/prep/9/quizzes/12/attempts/50/known").header("HX-Request", "true")).hasStatusOk();

		then(this.study).should().changeStatus(1, 4, TopicStatus.KNOWN);
	}

	@Test
	void asksForAQuizOnTheMistakes() {
		given(this.study.findAttempt(1, 50)).willReturn(attempt(50, 1, List.of(0), List.of(2)));

		assertThat(this.mvc.post().uri("/prep/9/quizzes/12/attempts/50/mistakes").header("HX-Request", "true"))
			.hasStatusOk();

		then(this.preps).should().ask(1, 9, NewPrepAsk.builder().kind(AskKind.QUIZ).quizId(12L).build());
		then(this.discovery).should().createPrepRequest(1, 9);
	}

	@Test
	void showsNoAttemptOfAnotherQuiz() {
		given(this.study.findAttempt(1, 50)).willReturn(new QuizAttempt(50, 13, List.of(), 0, 2, null, NOW));

		assertThat(this.mvc.get().uri("/prep/9/quizzes/12/attempts/50")).hasStatus(404);
	}

	@Test
	void showsNoQuizOfAnotherPrep() {
		given(this.study.prepOfQuiz(1, 12)).willReturn(8L);

		assertThat(this.mvc.post().uri("/prep/9/quizzes/12/start").header("HX-Request", "true")).hasStatus(404);

		then(this.study).should(never()).start(anyLong(), anyLong());
	}

	/**
	 * An attempt at the quiz of two questions: finished once both are answered.
	 */
	private static QuizAttempt attempt(long id, int score, @Nullable List<Integer> first, @Nullable List<Integer> second) {
		List<@Nullable List<Integer>> answers = Arrays.asList(first, second);
		return new QuizAttempt(id, 12, answers, score, 2, (first != null && second != null) ? NOW : null, NOW);
	}

}
