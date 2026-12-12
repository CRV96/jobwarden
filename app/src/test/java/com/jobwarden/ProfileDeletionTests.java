package com.jobwarden;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.jobwarden.cv.dto.Story;
import com.jobwarden.cv.service.StoryService;
import com.jobwarden.discover.dto.AiRequirements;
import com.jobwarden.discover.enums.AiRequestKind;
import com.jobwarden.discover.service.DiscoveryService;
import com.jobwarden.identity.dto.User;
import com.jobwarden.identity.exception.UserNotFoundException;
import com.jobwarden.identity.service.UserService;
import com.jobwarden.jobs.dto.CompanyResearch;
import com.jobwarden.jobs.dto.JobOffer;
import com.jobwarden.jobs.dto.NewApplication;
import com.jobwarden.jobs.dto.OfferExtra;
import com.jobwarden.jobs.enums.ApplicationStatus;
import com.jobwarden.jobs.enums.OfferExtraKind;
import com.jobwarden.jobs.enums.PayFrequency;
import com.jobwarden.jobs.service.ApplicationService;
import com.jobwarden.jobs.service.CompanyResearchService;
import com.jobwarden.jobs.service.OfferService;
import com.jobwarden.prep.dto.NewFeedback;
import com.jobwarden.prep.dto.NewPrep;
import com.jobwarden.prep.dto.NewPrepAsk;
import com.jobwarden.prep.dto.NewPrepQuestion;
import com.jobwarden.prep.dto.NewQuiz;
import com.jobwarden.prep.dto.Prep;
import com.jobwarden.prep.dto.PrepAnswer;
import com.jobwarden.prep.dto.Quiz;
import com.jobwarden.prep.dto.QuizQuestion;
import com.jobwarden.prep.dto.StudyTopic;
import com.jobwarden.prep.enums.AskKind;
import com.jobwarden.prep.enums.PrepKind;
import com.jobwarden.prep.enums.QuestionCategory;
import com.jobwarden.prep.enums.QuestionSource;
import com.jobwarden.prep.enums.Verdict;
import com.jobwarden.prep.service.PrepService;
import com.jobwarden.prep.service.PrepStudyService;
import com.jobwarden.search.SearchCriteria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Deleting a profile, across the modules: everything of it goes, in every table, and nothing of another profile does.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class ProfileDeletionTests {

	/** Each table, how many rows a profile has in it: by its user_id, or through its jobs' application_id. */
	private static final String TABLES_OF_A_PROFILE = """
			SELECT table_name, column_name FROM information_schema.columns
			WHERE table_schema = 'public' AND column_name IN ('user_id', 'application_id')
			ORDER BY table_name, column_name
			""";

	@Autowired
	private UserService users;

	@Autowired
	private ApplicationService applications;

	@Autowired
	private OfferService offers;

	@Autowired
	private CompanyResearchService research;

	@Autowired
	private DiscoveryService discovery;

	@Autowired
	private StoryService stories;

	@Autowired
	private PrepService preps;

	@Autowired
	private PrepStudyService study;

	@Autowired
	private JdbcClient jdbc;

	@BeforeEach
	void noProfiles() {
		this.jdbc.sql("TRUNCATE users CASCADE").update();
	}

	@Test
	void deletesEverythingOfTheProfileAndNothingOfAnother() {
		User robert = this.users.create("Robert");
		User ana = this.users.create("Ana");
		fill(robert);
		fill(ana);
		Map<String, Long> anasRows = rows(ana.id(), jobs(ana.id()));
		// His jobs' ids before they go: what hung off them is counted by them after
		List<Long> robertsJobs = jobs(robert.id());
		assertThat(rows(robert.id(), robertsJobs)).as("Robert's rows before").containsValue(1L);

		this.users.delete(robert.id());

		assertThat(this.users.findById(robert.id())).isEmpty();
		assertThat(rows(robert.id(), robertsJobs)).as("Robert's rows after")
			.allSatisfy((table, count) -> assertThat(count).as(table).isZero());
		assertThat(this.jdbc.sql("SELECT count(*) FROM job_offer_extras").query(Long.class).single())
			.as("Ana's offer extras alone")
			.isEqualTo(1);
		assertThat(rows(ana.id(), jobs(ana.id()))).isEqualTo(anasRows);
		assertThatExceptionOfType(UserNotFoundException.class).isThrownBy(() -> this.users.delete(robert.id()));
	}

	/**
	 * A job at Offer with its terms and its company's research, a saved search, requests for the assistant, a story, and
	 * the job's interview prep: a question answered, reviewed, and something asked of the assistant; a study topic, and a
	 * quiz on it, taken.
	 */
	private void fill(User user) {
		long job = this.applications.create(NewApplication.builder()
			.userId(user.id())
			.title("Java Developer")
			.company("Acme")
			.link("https://example.com/jobs/" + user.id())
			.initialStatus(ApplicationStatus.OFFER)
			.initialStatusDate(LocalDate.now())
			.build());
		this.offers.save(user.id(), job, JobOffer.builder()
			.baseSalaryAmount(new BigDecimal("80000"))
			.baseSalaryCurrency("EUR")
			.extras(List.of(new OfferExtra(OfferExtraKind.MEAL_VOUCHERS, BigDecimal.TEN, "EUR", PayFrequency.WORKING_DAY, null)))
			.build());
		this.discovery.saveSearch(user.id(), "Java", SearchCriteria.builder().titles(List.of("Java Developer")).build());
		this.discovery.createRequest(user.id(), AiRequestKind.FIND_JOBS, AiRequirements.NONE);
		this.discovery.createRequest(user.id(), AiRequestKind.SCORE_JOB, job);
		this.discovery.createRequest(user.id(), AiRequestKind.RESEARCH_COMPANY, job);
		this.research.save(user.id(), job, CompanyResearch.builder()
			.company("Acme makes payment terminals.")
			.ratings(List.of("Glassdoor 3.9/5 (210 reviews)"))
			.build());
		this.stories.save(user.id(), Story.builder().title("Moved the payments to Kafka").skills(List.of("Kafka")).build());
		Prep prep = this.preps.create(user.id(), NewPrep.builder()
			.title("Acme: Java Developer")
			.kind(PrepKind.JOB)
			.applicationId(job)
			.questions(List.of(NewPrepQuestion.builder()
				.category(QuestionCategory.HR)
				.text("Tell me about yourself.")
				.source(QuestionSource.CLASSIC)
				.build()))
			.build());
		long question = prep.questions().getFirst().id();
		PrepAnswer answer = this.preps.saveAnswer(user.id(), question, 0, "I build payment systems.");
		this.preps.saveFeedback(user.id(), question, NewFeedback.builder().answerId(answer.id()).verdict(Verdict.GOOD).build());
		this.preps.ask(user.id(), prep.id(), NewPrepAsk.builder().kind(AskKind.DRAFT).questionId(question).build());
		this.discovery.createPrepRequest(user.id(), prep.id());
		StudyTopic topic = this.study.addTopics(user.id(), prep.id(), List.of("Kafka consumer groups")).getFirst();
		Quiz quiz = this.study.addQuiz(user.id(), prep.id(), NewQuiz.builder()
			.topicId(topic.id())
			.title("Kafka basics")
			.questions(List.of(new QuizQuestion("What does a partition keep?", List.of("Its order", "Nothing"), List.of(0), null)))
			.build());
		this.study.answer(user.id(), this.study.start(user.id(), quiz.id()).id(), 0, List.of(0));
	}

	private List<Long> jobs(long userId) {
		return this.jdbc.sql("SELECT id FROM applications WHERE user_id = :userId").param("userId", userId).query(Long.class).list();
	}

	/** Every table with a profile's rows, and how many of its rows it has: by its id, or by its jobs' ids. */
	private Map<String, Long> rows(long userId, List<Long> jobs) {
		Map<String, Long> rows = new LinkedHashMap<>();
		List<Map<String, Object>> columns = this.jdbc.sql(TABLES_OF_A_PROFILE).query().listOfRows();
		for (Map<String, Object> column : columns) {
			String table = (String) column.get("table_name");
			long count = "user_id".equals(column.get("column_name"))
					? this.jdbc.sql("SELECT count(*) FROM " + table + " WHERE user_id = :userId")
						.param("userId", userId)
						.query(Long.class)
						.single()
					: jobs.isEmpty() ? 0 : this.jdbc.sql("SELECT count(*) FROM " + table + " WHERE application_id IN (:jobs)")
						.param("jobs", jobs)
						.query(Long.class)
						.single();
			rows.merge(table, count, Math::max);
		}
		return rows;
	}

}
