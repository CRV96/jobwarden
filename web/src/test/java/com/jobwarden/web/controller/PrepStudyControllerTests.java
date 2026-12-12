package com.jobwarden.web.controller;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.jobwarden.common.exception.BusinessRuleException;
import com.jobwarden.cv.service.CvService;
import com.jobwarden.cv.service.StoryService;
import com.jobwarden.discover.service.DiscoveryService;
import com.jobwarden.identity.dto.User;
import com.jobwarden.identity.service.UserService;
import com.jobwarden.jobs.dto.ApplicationDetails;
import com.jobwarden.jobs.dto.FitRequirement;
import com.jobwarden.jobs.dto.JobFit;
import com.jobwarden.jobs.enums.ApplicationStatus;
import com.jobwarden.jobs.enums.RequirementImportance;
import com.jobwarden.jobs.enums.RequirementMatch;
import com.jobwarden.jobs.service.ApplicationService;
import com.jobwarden.jobs.service.InterviewBriefService;
import com.jobwarden.jobs.service.JobFitService;
import com.jobwarden.prep.dto.NewPrepAsk;
import com.jobwarden.prep.dto.Prep;
import com.jobwarden.prep.dto.PrepAsk;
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
import com.jobwarden.prep.service.PrepService;
import com.jobwarden.prep.service.PrepStudyService;
import com.jobwarden.web.user.CurrentUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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

/**
 * An interview prep's Study tab, and asking the AI Assistant for notes and quizzes from it (PrepController's ask).
 */
@WebMvcTest({ PrepStudyController.class, PrepController.class })
@Import({ PrepStarts.class, PrepViews.class, StudySuggestions.class })
class PrepStudyControllerTests {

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
	private CvService cvs;

	@MockitoBean
	private InterviewBriefService briefs;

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
		given(this.preps.find(1, 9)).willReturn(prep(List.of()));
	}

	@Test
	void saysWhatTheTabIsForBeforeThereIsAnythingToStudy() {
		assertThat(this.mvc.get().uri("/prep/9/study")).hasStatusOk()
			.bodyText()
			.contains("Nothing to study yet", "data-sticky-bar", "Topics to learn", "data-tag-field=\"titles\"",
					"Plan it with the AI Assistant", "With notes and a quiz from the AI Assistant", "aria-current=\"page\"",
					"data-add-to=\"titles\" data-value=\"Topics, partitions and offsets\"",
					"data-value=\"Consumer groups and rebalancing\"")
			.doesNotContain("id=\"prep-courses\"", "Interview day");
	}

	@Test
	void showsTheTopicsWithTheirNotesKeyPointsCoursesAndBestQuiz() {
		given(this.study.findTopics(1, 9)).willReturn(List.of(kafka(TopicStatus.LEARNING)));
		given(this.study.findQuizzes(1, 9)).willReturn(List.of(quiz(finished(1, 2), finished(2, 2))));

		assertThat(this.mvc.get().uri("/prep/9/study")).hasStatusOk()
			.bodyText()
			.contains("id=\"topic-4\"", "Consumer groups", "Must know", "The posting asks for Kafka.",
					"<strong>Partitions</strong> keep order.", "· 1 min read", "Be able to say", "One consumer per partition in a group.",
					"Apache Kafka documentation", "Kafka for Beginners", "Paid", "id=\"prep-courses\"", "href=\"#prep-courses\"",
					"For: Consumer groups", "Best quiz: 100%",
					"Kafka basics", "Another quiz", "Better notes", "Learn it in Claude",
					"call%20get_prep%20with%20profile_id%201%2C%20prep_id%209%20and%20topic_id%204")
			.doesNotContain("Nothing to study yet", "javascript:");
	}

	@Test
	void saysWhatWaitsForTheAssistantOnATopic() {
		given(this.preps.find(1, 9)).willReturn(prep(List.of(new PrepAsk(3, AskKind.QUIZ, null, null, 4L, null, null, NOW),
				new PrepAsk(6, AskKind.STUDY, null, null, 4L, null, "Go deeper", NOW))));
		given(this.study.findTopics(1, 9)).willReturn(List.of(kafka(TopicStatus.TO_LEARN)));

		assertThat(this.mvc.get().uri("/prep/9/study")).hasStatusOk()
			.bodyText()
			.contains("Quiz asked", "A quiz", "/prep/9/study#topic-4", "Take it back: A quiz", "/prep/9/asks/3/delete",
					"Take it back: Study notes", "/prep/9/asks/6/delete", "Go deeper")
			.doesNotContain("Quiz me on this");
	}

	@Test
	void changesHowWellTheProfileKnowsATopic() {
		given(this.study.prepOfTopic(1, 4)).willReturn(9L);

		assertThat(this.mvc.post()
			.uri("/prep/9/study/topics/4/status")
			.param("status", "KNOWN")
			.header("HX-Request", "true")).hasStatusOk();

		then(this.study).should().changeStatus(1, 4, TopicStatus.KNOWN);
	}

	@Test
	void changesNoTopicOfAnotherPrep() {
		given(this.study.prepOfTopic(1, 4)).willReturn(8L);

		assertThat(this.mvc.post().uri("/prep/9/study/topics/4/delete").header("HX-Request", "true")).hasStatus(404);

		then(this.study).should(never()).deleteTopic(anyLong(), anyLong());
	}

	@Test
	void suggestsWhatToLearnFromTheAssistantTheJobsGapsAndWhatItMentionsButNoTopicItHas() throws Exception {
		given(this.preps.find(1, 9)).willReturn(Prep.builder()
			.id(9)
			.title("Acme: Senior Java Developer")
			.kind(PrepKind.JOB)
			.applicationId(7L)
			.suggestions(List.of("Kafka Streams", "consumer groups"))
			.updatedAt(NOW)
			.build());
		given(this.applications.findById(1, 7)).willReturn(Optional.of(ApplicationDetails.builder()
			.id(7)
			.title("Senior Java Developer")
			.company("Acme")
			.description("You build Spring Boot services on Kafka.")
			.status(ApplicationStatus.INTERVIEWING)
			.capturedAt(NOW)
			.timeline(List.of())
			.build()));
		given(this.fits.find(1, 7)).willReturn(Optional.of(new JobFit(BigDecimal.valueOf(3.5), null, List.of(
				new FitRequirement("5+ years of Java", RequirementImportance.MUST, RequirementMatch.MET, null),
				new FitRequirement("GraphQL", RequirementImportance.NICE, RequirementMatch.PARTIAL, null),
				new FitRequirement("Kubernetes in production", RequirementImportance.MUST, RequirementMatch.MISSING, null)),
				NOW)));
		given(this.study.findTopics(1, 9)).willReturn(List.of(kafka(TopicStatus.LEARNING)));

		String body = this.mvc.get().uri("/prep/9/study").exchange().getResponse().getContentAsString();

		assertThat(body).contains("title=\"Suggested by the AI Assistant\"", "title=\"Not in your CV\"",
				"title=\"Partly in your CV\"", "data-value=\"Collections and their complexity\"",
				"data-value=\"Dependency injection and bean scopes\"", "data-value=\"Questions to ask them\"")
			.doesNotContain("data-value=\"consumer groups\"", "data-value=\"5+ years of Java\"");
		// The assistant's first, then what the CV lacks, the must-haves first, then the first of each technology in turn
		assertThat(body.indexOf("data-value=\"Kafka Streams\"")).isLessThan(body.indexOf("data-value=\"Kubernetes in production\""));
		assertThat(body.indexOf("data-value=\"Kubernetes in production\"")).isLessThan(body.indexOf("data-value=\"GraphQL\""));
		assertThat(body.indexOf("data-value=\"Collections and their complexity\""))
			.isLessThan(body.indexOf("data-value=\"Dependency injection and bean scopes\""))
			.isLessThan(body.indexOf("data-value=\"equals, hashCode and immutability\""));
	}

	@Test
	void addsTheTopicsTypedAndAsksForNotesAndAQuizOnEachWithoutNotes() {
		given(this.study.addTopics(1, 9, List.of("Kafka Streams", "Consumer groups")))
			.willReturn(List.of(StudyTopic.builder()
				.id(5)
				.title("Kafka Streams")
				.priority(TopicPriority.SHOULD)
				.status(TopicStatus.TO_LEARN)
				.updatedAt(NOW)
				.build(), kafka(TopicStatus.LEARNING)));

		assertThat(this.mvc.post()
			.uri("/prep/9/study/topics")
			.param("titles", "Kafka Streams", "Consumer groups")
			.param("ask", "true")
			.header("HX-Request", "true")).hasStatusOk();

		then(this.preps).should().ask(1, 9, NewPrepAsk.builder().kind(AskKind.STUDY).topicId(5L).build());
		then(this.preps).should().ask(1, 9, NewPrepAsk.builder().kind(AskKind.QUIZ).topicId(5L).build());
		then(this.preps).should(never()).ask(1, 9, NewPrepAsk.builder().kind(AskKind.STUDY).topicId(4L).build());
		then(this.discovery).should().createPrepRequest(1, 9);
	}

	@Test
	void addsTheTopicsAloneWhenTheBoxIsntTicked() {
		assertThat(this.mvc.post().uri("/prep/9/study/topics").param("titles", "Kafka Streams").header("HX-Request", "true"))
			.hasStatusOk();

		then(this.study).should().addTopics(1, 9, List.of("Kafka Streams"));
		then(this.preps).should(never()).ask(anyLong(), anyLong(), any());
	}

	@Test
	void keepsTheTopicsTypedInTheFieldWhenTheyCantBeAdded() {
		given(this.study.addTopics(1, 9, List.of("Kafka Streams"))).willThrow(
				new BusinessRuleException(PrepErrorCode.TOO_MANY_TOPICS, "The prep has as many topics as it keeps", "30"));

		assertThat(this.mvc.post()
			.uri("/prep/9/study/topics")
			.param("titles", "Kafka Streams")
			.param("ask", "true")
			.header("HX-Request", "true")).hasStatusOk()
			.bodyText()
			.contains("30", "<input type=\"hidden\" name=\"titles\" value=\"Kafka Streams\">");

		then(this.preps).should(never()).ask(anyLong(), anyLong(), any());
	}

	@Test
	void asksForAStudyPlanOnTheTopicsTypedAndAQuizOnIt() {
		assertThat(this.mvc.post()
			.uri("/prep/9/study/plan")
			.param("titles", "Kafka Streams", " Schema Registry ", "Kafka Streams")
			.param("ask", "true")
			.header("HX-Request", "true")).hasStatusOk();

		NewPrepAsk.NewPrepAskBuilder on = NewPrepAsk.builder().note("Kafka Streams, Schema Registry");
		then(this.preps).should().ask(1, 9, on.kind(AskKind.STUDY).build());
		then(this.preps).should().ask(1, 9, on.kind(AskKind.QUIZ).build());
		then(this.discovery).should().createPrepRequest(1, 9);
	}

	@Test
	void asksForAStudyPlanOnWhatThePrepIsForWithNothingTyped() {
		assertThat(this.mvc.post().uri("/prep/9/study/plan").header("HX-Request", "true")).hasStatusOk();

		then(this.preps).should().ask(1, 9, NewPrepAsk.builder().kind(AskKind.STUDY).build());
		then(this.preps).should(never()).ask(1, 9, NewPrepAsk.builder().kind(AskKind.QUIZ).build());
	}

	@Test
	void asksForAStudyPlanAndAQuizOnItAndStaysOnTheTab() {
		assertThat(this.mvc.post()
			.uri("/prep/9/ask?tab=STUDY")
			.param("kind", "STUDY")
			.param("note", "Kafka")
			.param("andQuiz", "true")
			.header("HX-Request", "true")).hasStatusOk()
			.bodyText()
			.contains("Plan it with the AI Assistant", "aria-current=\"page\"");

		then(this.preps).should().ask(1, 9, NewPrepAsk.builder().kind(AskKind.STUDY).note("Kafka").build());
		then(this.preps).should().ask(1, 9, NewPrepAsk.builder().kind(AskKind.QUIZ).note("Kafka").build());
		then(this.discovery).should().createPrepRequest(1, 9);
	}

	@Test
	void asksForAQuizOnATopic() {
		assertThat(this.mvc.post()
			.uri("/prep/9/ask?tab=STUDY")
			.param("kind", "QUIZ")
			.param("topicId", "4")
			.header("HX-Request", "true")).hasStatusOk();

		then(this.preps).should().ask(1, 9, NewPrepAsk.builder().kind(AskKind.QUIZ).topicId(4L).build());
	}

	private static Prep prep(List<PrepAsk> asks) {
		return Prep.builder()
			.id(9)
			.title("Kafka")
			.kind(PrepKind.TECHNICAL)
			.topic("Kafka")
			.questions(List.of())
			.asks(asks)
			.updatedAt(NOW)
			.build();
	}

	static StudyTopic kafka(TopicStatus status) {
		return StudyTopic.builder()
			.id(4)
			.title("Consumer groups")
			.priority(TopicPriority.MUST)
			.why("The posting asks for Kafka.")
			.notes("**Partitions** keep order.\n\n- A group shares the partitions.")
			.keyPoints(List.of("One consumer per partition in a group."))
			.resources(List.of(
					new StudyResource(ResourceKind.DOCS, "Apache Kafka documentation", "https://kafka.apache.org/documentation/",
							"Apache", true, null),
					new StudyResource(ResourceKind.COURSE, "Kafka for Beginners", "https://www.udemy.com/course/kafka/", "Udemy",
							false, "Sections 1 to 5")))
			.status(status)
			.updatedAt(NOW)
			.build();
	}

	static Quiz quiz(QuizAttempt... attempts) {
		return Quiz.builder()
			.id(12)
			.topicId(4L)
			.title("Kafka basics")
			.questions(List.of(
					new QuizQuestion("What does a partition keep?", List.of("Its order", "Nothing"), List.of(0),
							"Each partition is an ordered log."),
					new QuizQuestion("Which are Kafka’s?", List.of("Topics", "Partitions", "Tables"), List.of(0, 1), null)))
			.attempts(List.of(attempts))
			.createdAt(NOW)
			.build();
	}

	static QuizAttempt finished(long id, int score) {
		return new QuizAttempt(id, 12, List.of(List.of(0), (score == 2) ? List.of(0, 1) : List.of(2)), score, 2, NOW, NOW);
	}

}
