package com.jobwarden.prep;

import java.util.List;

import com.jobwarden.TestcontainersConfiguration;
import com.jobwarden.common.exception.BusinessRuleException;
import com.jobwarden.prep.dto.NewFeedback;
import com.jobwarden.prep.dto.NewPrep;
import com.jobwarden.prep.dto.NewPrepAsk;
import com.jobwarden.prep.dto.NewPrepQuestion;
import com.jobwarden.prep.dto.Prep;
import com.jobwarden.prep.dto.PrepAnswer;
import com.jobwarden.prep.dto.PrepAsk;
import com.jobwarden.prep.dto.PrepChange;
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
import com.jobwarden.prep.exception.PrepNotFoundException;
import com.jobwarden.prep.exception.PrepQuestionNotFoundException;
import com.jobwarden.prep.service.PrepService;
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
 * The prep module starts here alone, so the profiles and their jobs are inserted with SQL.
 */
@ApplicationModuleTest
@Import(TestcontainersConfiguration.class)
class PrepServiceTests {

	@Autowired
	private PrepService preps;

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
	void startsPrepsWithTheirQuestionsAndKeepsThemToTheProfile() {
		Prep hr = this.preps.create(this.userId, NewPrep.builder()
			.title(" HR interview ")
			.kind(PrepKind.HR)
			.questions(List.of(question("Tell me about yourself."), question("TELL ME ABOUT YOURSELF. "),
					question("Why do you want to work here?"), question(" ")))
			.build());

		// The same question twice, or a blank one, is left out
		assertThat(hr.questions()).extracting(PrepQuestion::text)
			.containsExactly("Tell me about yourself.", "Why do you want to work here?");
		assertThat(hr.questions()).extracting(PrepQuestion::status).containsOnly(QuestionStatus.TODO);
		assertThat(hr.title()).isEqualTo("HR interview");
		assertThat(this.preps.find(this.userId, hr.id())).isEqualTo(hr);
		assertThat(this.preps.findAll(this.otherUserId)).isEmpty();
		assertThatExceptionOfType(PrepNotFoundException.class).isThrownBy(() -> this.preps.find(this.otherUserId, hr.id()));
		assertThatExceptionOfType(PrepQuestionNotFoundException.class)
			.isThrownBy(() -> this.preps.findQuestion(this.otherUserId, hr.questions().getFirst().id()));

		// A prep needs its title; a technical one its topic, a job's its job
		refused(PrepErrorCode.PREP_WITHOUT_TITLE,
				() -> this.preps.create(this.userId, NewPrep.builder().title(" ").kind(PrepKind.HR).build()));
		refused(PrepErrorCode.PREP_WITHOUT_TOPIC,
				() -> this.preps.create(this.userId, NewPrep.builder().title("Java").kind(PrepKind.TECHNICAL).topic(" ").build()));
		refused(PrepErrorCode.PREP_WITHOUT_JOB,
				() -> this.preps.create(this.userId, NewPrep.builder().title("Acme").kind(PrepKind.JOB).build()));
		long job = insertJob(this.userId, "Backend engineer");
		Prep acme = this.preps.create(this.userId,
				NewPrep.builder().title("Acme: Backend engineer").kind(PrepKind.JOB).applicationId(job).build());
		assertThat(this.preps.findForJob(this.userId, job)).contains(acme);
		assertThat(this.preps.findForJob(this.otherUserId, job)).isEmpty();

		// The one worked on last first, with how ready the profile is
		this.preps.change(this.userId, acme.id(), new PrepChange("Acme", null));
		Prep renamed = this.preps.change(this.userId, hr.id(), new PrepChange("HR round", null));
		assertThat(renamed.title()).isEqualTo("HR round");
		List<PrepSummary> all = this.preps.findAll(this.userId);
		assertThat(all).extracting(PrepSummary::title).containsExactly("HR round", "Acme");
		assertThat(all.getFirst().questions()).isEqualTo(2);
		assertThat(all.getFirst().readiness()).isZero();

		// Deleting the job keeps its prep, no longer tied to it
		this.jdbc.sql("DELETE FROM applications WHERE id = ?").param(job).update();
		assertThat(this.preps.find(this.userId, acme.id()).applicationId()).isNull();
		this.preps.delete(this.otherUserId, acme.id());
		assertThat(this.preps.findAll(this.userId)).hasSize(2);
		this.preps.delete(this.userId, acme.id());
		assertThat(this.preps.findAll(this.userId)).extracting(PrepSummary::id).containsExactly(hr.id());
	}

	@Test
	void keepsTheProfilesVersionsBesideTheAssistantsNeverOverThem() {
		Prep prep = hrPrep();
		long questionId = prep.questions().getFirst().id();

		// The profile's own: saved as typed, new the first time, then rewritten
		PrepAnswer mine = this.preps.saveAnswer(this.userId, questionId, 0, " I build payment systems. ");
		assertThat(mine.author()).isEqualTo(AnswerAuthor.MINE);
		assertThat(mine.text()).isEqualTo("I build payment systems.");
		assertThat(this.preps.saveAnswer(this.userId, questionId, mine.id(), "I build payment systems at Acme.").id())
			.isEqualTo(mine.id());
		assertThat(this.preps.findQuestion(this.userId, questionId).status()).isEqualTo(QuestionStatus.DRAFTED);

		// The assistant's goes beside it, and stays as it wrote it
		PrepAnswer draft = this.preps.addDraft(this.userId, questionId, "Shorter", "Payments engineer, eight years.", List.of());
		refused(PrepErrorCode.AI_ANSWER_READ_ONLY, () -> this.preps.saveAnswer(this.userId, questionId, draft.id(), "Mine now."));
		PrepQuestion question = this.preps.findQuestion(this.userId, questionId);
		assertThat(question.answers()).extracting(PrepAnswer::author).containsExactly(AnswerAuthor.MINE, AnswerAuthor.AI);
		assertThat(question.mainAnswer()).map(PrepAnswer::id).contains(mine.id());

		// Up to the versions an answer keeps
		for (int i = question.answers().size(); i < PrepQuestion.MAX_VERSIONS; i++) {
			this.preps.addAnswer(this.userId, questionId, AnswerAuthor.MINE, null, "Version " + i);
		}
		refused(PrepErrorCode.TOO_MANY_VERSIONS, () -> this.preps.saveAnswer(this.userId, questionId, 0, "One more."));
		refused(PrepErrorCode.TEXT_TOO_LONG,
				() -> this.preps.saveAnswer(this.userId, questionId, mine.id(), "x".repeat(PrepAnswer.TEXT_MAX_LENGTH + 1)));

		this.preps.deleteAnswer(this.otherUserId, draft.id());
		assertThat(this.preps.findQuestion(this.userId, questionId).answers()).hasSize(PrepQuestion.MAX_VERSIONS);
		this.preps.deleteAnswer(this.userId, draft.id());
		assertThat(this.preps.findQuestion(this.userId, questionId).answers()).extracting(PrepAnswer::id).doesNotContain(draft.id());

		assertThat(this.preps.changeStatus(this.userId, questionId, QuestionStatus.READY).status()).isEqualTo(QuestionStatus.READY);
		assertThat(this.preps.find(this.userId, prep.id()).ready()).isEqualTo(1);
	}

	@Test
	void keepsWhatsAskedOfTheAssistantUntilItsDone() {
		Prep prep = hrPrep();
		long questionId = prep.questions().getFirst().id();
		long otherQuestion = prep.questions().get(1).id();

		// A review needs a version with something written, a comparison two
		refused(PrepErrorCode.NOTHING_TO_REVIEW, () -> this.preps.ask(this.userId, prep.id(), ask(AskKind.REVIEW, questionId, null, null)));
		PrepAnswer empty = this.preps.saveAnswer(this.userId, questionId, 0, " ");
		refused(PrepErrorCode.NOTHING_TO_REVIEW,
				() -> this.preps.ask(this.userId, prep.id(), ask(AskKind.REVIEW, questionId, empty.id(), null)));
		PrepAnswer mine = this.preps.saveAnswer(this.userId, questionId, empty.id(), "I build payment systems.");
		refused(PrepErrorCode.NOTHING_TO_COMPARE, () -> this.preps.ask(this.userId, prep.id(), ask(AskKind.COMPARE, questionId, null, null)));

		// The same ask twice is one, with its latest note
		this.preps.ask(this.userId, prep.id(), ask(AskKind.QUESTIONS, null, null, "About Kafka"));
		this.preps.ask(this.userId, prep.id(), ask(AskKind.DRAFT, otherQuestion, null, null));
		this.preps.ask(this.userId, prep.id(), ask(AskKind.REVIEW, questionId, mine.id(), "Too long?"));
		this.preps.ask(this.userId, prep.id(), ask(AskKind.REVIEW, questionId, mine.id(), "Is it too long?"));
		List<PrepAsk> asks = this.preps.find(this.userId, prep.id()).asks();
		assertThat(asks).extracting(PrepAsk::kind).containsExactly(AskKind.QUESTIONS, AskKind.DRAFT, AskKind.REVIEW);
		assertThat(asks.getLast().note()).isEqualTo("Is it too long?");
		assertThat(this.preps.find(this.userId, prep.id()).isAsked(questionId)).isTrue();

		// Doing each takes its ask away: the review keeps what was asked
		PrepFeedback review = this.preps.saveFeedback(this.userId, questionId, NewFeedback.builder()
			.answerId(mine.id())
			.verdict(Verdict.GOOD)
			.works(List.of("Concrete.", " "))
			.fixes(List.of("Say which payments."))
			.reply("No: about forty seconds.")
			.build());
		assertThat(review.asked()).isEqualTo("Is it too long?");
		assertThat(review.works()).containsExactly("Concrete.");
		assertThat(review.isOlderThan(mine)).isFalse();
		this.preps.addDraft(this.userId, otherQuestion, null, "Because of the product.", List.of());
		this.preps.addQuestions(this.userId, prep.id(), List.of(question("What does Kafka guarantee?")));
		assertThat(this.preps.find(this.userId, prep.id()).asks()).isEmpty();
		assertThat(this.preps.find(this.userId, prep.id()).questions()).hasSize(3);

		// Changed since, the review says it read an older version
		PrepAnswer changed = this.preps.saveAnswer(this.userId, questionId, mine.id(), "I build card payment systems.");
		assertThat(this.preps.findQuestion(this.userId, questionId).feedback().isOlderThan(changed)).isTrue();

		// Taking an ask back, and another profile's asks
		PrepAsk again = this.preps.ask(this.userId, prep.id(), ask(AskKind.DRAFT, questionId, null, null));
		assertThatExceptionOfType(PrepNotFoundException.class)
			.isThrownBy(() -> this.preps.ask(this.otherUserId, prep.id(), ask(AskKind.QUESTIONS, null, null, null)));
		this.preps.deleteAsk(this.otherUserId, again.id());
		assertThat(this.preps.find(this.userId, prep.id()).asks()).hasSize(1);
		this.preps.deleteAsk(this.userId, again.id());
		assertThat(this.preps.find(this.userId, prep.id()).asks()).isEmpty();
	}

	private Prep hrPrep() {
		return this.preps.create(this.userId, NewPrep.builder()
			.title("HR round")
			.kind(PrepKind.HR)
			.questions(List.of(question("Tell me about yourself."), question("Why do you want to work here?")))
			.build());
	}

	private static NewPrepQuestion question(String text) {
		return NewPrepQuestion.builder().category(QuestionCategory.HR).text(text).source(QuestionSource.CLASSIC).build();
	}

	private static NewPrepAsk ask(AskKind kind, Long questionId, Long answerId, String note) {
		return NewPrepAsk.builder().kind(kind).questionId(questionId).answerId(answerId).note(note).build();
	}

	private static void refused(PrepErrorCode code, ThrowingCallable action) {
		assertThatExceptionOfType(BusinessRuleException.class).isThrownBy(action)
			.satisfies(refused -> assertThat(refused.getErrorCode()).isEqualTo(code));
	}

	private long insertJob(long userId, String title) {
		return this.jdbc.sql("""
				INSERT INTO applications (user_id, title, current_status, captured_at) VALUES (?, ?, 'SAVED', now())
				RETURNING id""").param(userId).param(title).query(Long.class).single();
	}

	private long insertProfile(String name) {
		return this.jdbc.sql("INSERT INTO users (name) VALUES (?) RETURNING id").param(name).query(Long.class).single();
	}

}
