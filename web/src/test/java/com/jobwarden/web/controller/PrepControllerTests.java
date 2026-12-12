package com.jobwarden.web.controller;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.jobwarden.common.exception.BusinessRuleException;
import com.jobwarden.cv.dto.Cv;
import com.jobwarden.cv.dto.CvDetails;
import com.jobwarden.cv.service.CvService;
import com.jobwarden.cv.service.StoryService;
import com.jobwarden.discover.dto.AiRequest;
import com.jobwarden.discover.dto.AiRequirements;
import com.jobwarden.discover.enums.AiRequestKind;
import com.jobwarden.discover.enums.AiRequestStatus;
import com.jobwarden.discover.service.DiscoveryService;
import com.jobwarden.identity.dto.User;
import com.jobwarden.identity.service.UserService;
import com.jobwarden.jobs.dto.ApplicationDetails;
import com.jobwarden.jobs.dto.ApplicationSummary;
import com.jobwarden.jobs.dto.InterviewBrief;
import com.jobwarden.jobs.enums.ApplicationStatus;
import com.jobwarden.jobs.service.ApplicationService;
import com.jobwarden.jobs.service.InterviewBriefService;
import com.jobwarden.jobs.service.JobFitService;
import com.jobwarden.prep.dto.NewPrep;
import com.jobwarden.prep.dto.NewPrepAsk;
import com.jobwarden.prep.dto.Prep;
import com.jobwarden.prep.dto.PrepAnswer;
import com.jobwarden.prep.dto.PrepAsk;
import com.jobwarden.prep.dto.PrepFeedback;
import com.jobwarden.prep.dto.PrepQuestion;
import com.jobwarden.prep.dto.PrepSummary;
import com.jobwarden.prep.enums.AnswerAuthor;
import com.jobwarden.prep.enums.AskKind;
import com.jobwarden.prep.enums.PrepKind;
import com.jobwarden.prep.enums.QuestionCategory;
import com.jobwarden.prep.enums.QuestionSource;
import com.jobwarden.prep.enums.QuestionStatus;
import com.jobwarden.prep.enums.Verdict;
import com.jobwarden.prep.exception.PrepErrorCode;
import com.jobwarden.prep.service.PrepService;
import com.jobwarden.prep.service.PrepStudyService;
import com.jobwarden.web.user.CurrentUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

@WebMvcTest(PrepController.class)
@Import({ PrepStarts.class, PrepViews.class, StudySuggestions.class })
class PrepControllerTests {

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
	private InterviewBriefService briefs;

	@MockitoBean
	private StoryService stories;

	@MockitoBean
	private CvService cvs;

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
		given(this.cvs.find(1)).willReturn(new Cv(null, CvDetails.builder().skills(List.of("Java", "Spring Boot", " ")).build()));
	}

	@Test
	void listsThePrepsAndOffersToStartOne() {
		given(this.preps.findAll(1)).willReturn(List.of(PrepSummary.builder()
			.id(9)
			.title("HR round")
			.kind(PrepKind.HR)
			.questions(26)
			.ready(5)
			.topics(6)
			.known(2)
			.quizzes(3)
			.passed(1)
			.updatedAt(NOW)
			.build()));
		given(this.applications.findAll(1, null)).willReturn(List.of(ApplicationSummary.builder()
			.id(7)
			.title("Backend engineer")
			.company("Acme")
			.status(ApplicationStatus.INTERVIEWING)
			.capturedAt(NOW)
			.build()));

		assertThat(this.mvc.get().uri("/prep")).hasStatusOk()
			.bodyText()
			.contains("Interview prep", "HR round", "/prep/9", "22% ready", "5 of 26 ready", "5/26", "2 of 6 topics known", "2/6",
					"1 of 3 quizzes passed", "1/3", "Start preparing", "Technical topic", "Backend engineer · Acme (Interviewing)")
			// The topic: chips, typed or picked from the CV's skills, then the technologies the Study tab knows
			.contains("data-tag-field=\"topics\"", "Type or pick, e.g. Java, Spring Boot", "data-value=\"Spring Boot\"",
					"From your CV", "data-value=\"Kafka\"", "data-value=\"Kubernetes\"", "Title (optional)")
			.containsOnlyOnce("data-value=\"Java\"")
			.doesNotContain("Interview day", "type=\"date\"");
	}

	@Test
	void keepsTheTopicsTypedWhenThePrepCantStart() {
		given(this.preps.create(eq(1L), any()))
			.willThrow(new BusinessRuleException(PrepErrorCode.TOO_MANY_PREPS, "The profile has as many preps as it keeps", "50"));

		assertThat(this.mvc.post().uri("/prep").param("kind", "TECHNICAL").param("topics", "Kafka", "Kafka Streams"))
			.hasStatusOk()
			.bodyText()
			.contains("role=\"alert\"", "50", "name=\"topics\" value=\"Kafka\"", "name=\"topics\" value=\"Kafka Streams\"");
	}

	@Test
	void startsAnHrPrepWithTheClassicQuestionsInTheProfilesLanguage() {
		given(this.preps.create(eq(1L), any())).willReturn(prep(List.of(), List.of()));

		assertThat(this.mvc.post().uri("/prep").param("kind", "HR").param("topics", "Java").header("Accept-Language", "de"))
			.hasStatus3xxRedirection()
			.hasRedirectedUrl("/prep/9");

		ArgumentCaptor<NewPrep> started = ArgumentCaptor.forClass(NewPrep.class);
		then(this.preps).should().create(eq(1L), started.capture());
		assertThat(started.getValue().title()).isEqualTo("HR-Gespräch");
		assertThat(started.getValue().topic()).isNull();
		assertThat(started.getValue().questions()).hasSize(26);
		assertThat(started.getValue().questions().getFirst().text()).isEqualTo("Erzählen Sie etwas über sich.");
		// The classic questions are there already: nothing to ask the assistant for
		then(this.preps).should(never()).ask(anyLong(), anyLong(), any());
		then(this.discovery).should(never()).createPrepRequest(anyLong(), anyLong());
	}

	@Test
	void startsATechnicalPrepAndAsksTheAssistantForItsQuestionsNotesAndAQuiz() {
		given(this.preps.create(eq(1L), any())).willReturn(prep(PrepKind.TECHNICAL, List.of(), List.of()));

		assertThat(this.mvc.post().uri("/prep").param("kind", "TECHNICAL").param("topics", "Java", " Spring Boot ", "java"))
			.hasStatus3xxRedirection()
			.hasRedirectedUrl("/prep/9");

		ArgumentCaptor<NewPrep> started = ArgumentCaptor.forClass(NewPrep.class);
		then(this.preps).should().create(eq(1L), started.capture());
		// Its chips together, each once
		assertThat(started.getValue().title()).isEqualTo("Java, Spring Boot");
		assertThat(started.getValue().topic()).isEqualTo("Java, Spring Boot");
		assertThat(started.getValue().questions()).isEmpty();
		then(this.preps).should().ask(1, 9, NewPrepAsk.builder().kind(AskKind.QUESTIONS).build());
		then(this.preps).should().ask(1, 9, NewPrepAsk.builder().kind(AskKind.STUDY).build());
		then(this.preps).should().ask(1, 9, NewPrepAsk.builder().kind(AskKind.QUIZ).build());
		then(this.discovery).should().createPrepRequest(1, 9);
	}

	@Test
	void opensTheJobsPrepFromItsBriefOrStartsIt() {
		given(this.preps.findForJob(1, 7)).willReturn(Optional.empty());
		given(this.applications.findById(1, 7)).willReturn(Optional.of(ApplicationDetails.builder()
			.id(7)
			.title("Backend engineer")
			.company("Acme")
			.status(ApplicationStatus.INTERVIEWING)
			.capturedAt(NOW)
			.timeline(List.of())
			.build()));
		given(this.briefs.find(1, 7)).willReturn(Optional.of(InterviewBrief.builder()
			.company("Acme makes payment terminals.")
			.questions(List.of("How would you make a payment idempotent?"))
			.askThem(List.of("What does on-call look like?"))
			.build()));
		given(this.preps.create(eq(1L), any())).willReturn(prep(PrepKind.JOB, List.of(), List.of()));

		assertThat(this.mvc.post().uri("/prep/for-job/7")).hasStatus3xxRedirection().hasRedirectedUrl("/prep/9");

		ArgumentCaptor<NewPrep> started = ArgumentCaptor.forClass(NewPrep.class);
		then(this.preps).should().create(eq(1L), started.capture());
		assertThat(started.getValue().title()).isEqualTo("Acme: Backend engineer");
		assertThat(started.getValue().applicationId()).isEqualTo(7);
		assertThat(started.getValue().questions()).hasSize(28);
		assertThat(started.getValue().questions().getLast().category()).isEqualTo(QuestionCategory.ASK_THEM);
		assertThat(started.getValue().questions().getLast().source()).isEqualTo(QuestionSource.BRIEF);
		then(this.discovery).should().createPrepRequest(1, 9);
	}

	@Test
	void showsTheQuestionWithItsVersionsAndTheAssistantsReview() {
		PrepAnswer mine = new PrepAnswer(41, AnswerAuthor.MINE, null, "I build payment systems.", NOW);
		PrepAnswer draft = new PrepAnswer(42, AnswerAuthor.AI, "Shorter", "Payments engineer, eight years.", NOW);
		PrepFeedback review = PrepFeedback.builder()
			.answerId(41L)
			.answerUpdatedAt(NOW)
			.verdict(Verdict.NEEDS_WORK)
			.fixes(List.of("Say which payments."))
			.asked("Is it too long?")
			.reply("No: about forty seconds.")
			.tighter("I build card payments at Acme.")
			.createdAt(NOW)
			.build();
		given(this.preps.find(1, 9)).willReturn(prep(List.of(question(List.of(mine, draft), review)), List.of()));

		assertThat(this.mvc.get().uri("/prep/9?q=5")).hasStatusOk()
			.bodyText()
			.contains("Tell me about yourself.", "Who you are at work.", "Version 1", "Version 2", "· Shorter",
					"I build payment systems.", "id=\"answer-id\"", "value=\"41\"", "Needs work", "You asked: Is it too long?",
					"No: about forty seconds.", "Say which payments.", "Make it a version of mine", "Which version should I use?",
					"Open in Claude", "call%20get_prep%20with%20profile_id%201%2C%20prep_id%209%20and%20question_id%205");
	}

	@Test
	void showsTheAssistantsVersionAsItWroteIt() {
		PrepAnswer draft = new PrepAnswer(42, AnswerAuthor.AI, null, "Payments engineer, eight years.", NOW);
		given(this.preps.find(1, 9)).willReturn(prep(List.of(question(List.of(draft), null)), List.of()));

		assertThat(this.mvc.get().uri("/prep/9/questions/5?v=42")).hasStatusOk()
			.bodyText()
			.contains("readonly", "Payments engineer, eight years.", "Make it mine", "/prep/9/questions/5/answers/42/copy")
			.doesNotContain("id=\"answer-id\"");
	}

	@Test
	void savesTheAnswerAsTypedAndSaysWhichVersion() {
		given(this.preps.saveAnswer(1, 5, 0, "I build payment systems."))
			.willReturn(new PrepAnswer(41, AnswerAuthor.MINE, null, "I build payment systems.", NOW));

		assertThat(this.mvc.post()
			.uri("/prep/9/questions/5/answers")
			.param("answerId", "0")
			.param("text", "I build payment systems.")
			.header("HX-Request", "true")).hasStatusOk()
			.bodyText()
			.contains("id=\"answer-id\"", "value=\"41\"", "hx-swap-oob", "Saved");
	}

	@Test
	void reviewsANewVersionOnceItsSaved() {
		given(this.preps.saveAnswer(1, 5, 0, "I build payment systems."))
			.willReturn(new PrepAnswer(41, AnswerAuthor.MINE, null, "I build payment systems.", NOW));
		AiRequest waiting = AiRequest.builder()
			.id(31)
			.kind(AiRequestKind.PREP)
			.prepId(9L)
			.requirements(AiRequirements.NONE)
			.status(AiRequestStatus.WAITING)
			.createdAt(NOW)
			.build();
		given(this.discovery.createPrepRequest(1, 9)).willReturn(waiting);
		PrepAsk asked = new PrepAsk(3, AskKind.REVIEW, 5L, 41L, null, null, "Is it too long?", NOW);
		given(this.preps.find(1, 9)).willReturn(prep(List.of(question(List.of(), null)), List.of(asked)));

		assertThat(this.mvc.post()
			.uri("/prep/9/ask")
			.param("kind", "REVIEW")
			.param("questionId", "5")
			.param("answerId", "0")
			.param("text", "I build payment systems.")
			.param("note", "Is it too long?")
			.header("HX-Request", "true")).hasStatusOk()
			.bodyText()
			.contains("A review", "Is it too long?");

		then(this.preps).should()
			.ask(1, 9, NewPrepAsk.builder().kind(AskKind.REVIEW).questionId(5L).answerId(41L).note("Is it too long?").build());
		then(this.discovery).should().createPrepRequest(1, 9);
	}

	@Test
	void followsTheAssistantAndSaysWhenItsDone() {
		AiRequest done = AiRequest.builder()
			.id(31)
			.kind(AiRequestKind.PREP)
			.prepId(9L)
			.requirements(AiRequirements.NONE)
			.status(AiRequestStatus.DONE)
			.summary("Drafted 1 answer.")
			.createdAt(NOW)
			.build();
		given(this.discovery.findLatestPrepRequest(1, 9)).willReturn(Optional.of(done));
		given(this.preps.find(1, 9)).willReturn(prep(List.of(question(List.of(), null)), List.of()));

		assertThat(this.mvc.get().uri("/prep/9/assistant?q=5&was=31").header("HX-Request", "true")).hasStatusOk()
			.bodyText()
			.contains("Drafted 1 answer.", "Show what it wrote")
			.doesNotContain("every 5s");
	}

	@Test
	void deletesThePrepAndGoesBackToTheList() {
		assertThat(this.mvc.post().uri("/prep/9/delete").header("HX-Request", "true")).hasStatus(204)
			.headers()
			.hasValue("HX-Redirect", "/prep");
		then(this.preps).should().delete(1, 9);
	}

	private static Prep prep(List<PrepQuestion> questions, List<PrepAsk> asks) {
		return prep(PrepKind.HR, questions, asks);
	}

	private static Prep prep(PrepKind kind, List<PrepQuestion> questions, List<PrepAsk> asks) {
		return Prep.builder()
			.id(9)
			.title("HR round")
			.kind(kind)
			.questions(questions)
			.asks(asks)
			.updatedAt(NOW)
			.build();
	}

	private static PrepQuestion question(List<PrepAnswer> answers, PrepFeedback feedback) {
		return PrepQuestion.builder()
			.id(5)
			.category(QuestionCategory.HR)
			.text("Tell me about yourself.")
			.lookingFor("Who you are at work.")
			.source(QuestionSource.CLASSIC)
			.status(QuestionStatus.DRAFTED)
			.answers(answers)
			.feedback(feedback)
			.build();
	}

}
