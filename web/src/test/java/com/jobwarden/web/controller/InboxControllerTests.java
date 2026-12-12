package com.jobwarden.web.controller;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.jobwarden.common.exception.BusinessRuleException;
import com.jobwarden.discover.dto.AiRequest;
import com.jobwarden.discover.dto.AiRequirements;
import com.jobwarden.discover.enums.AiRequestKind;
import com.jobwarden.discover.enums.AiRequestStatus;
import com.jobwarden.discover.service.DiscoveryService;
import com.jobwarden.identity.dto.User;
import com.jobwarden.identity.service.UserService;
import com.jobwarden.inbox.dto.EmailUpdate;
import com.jobwarden.inbox.dto.MailAccount;
import com.jobwarden.inbox.dto.NewMailAccount;
import com.jobwarden.inbox.enums.InboxAutomation;
import com.jobwarden.inbox.enums.MailProblem;
import com.jobwarden.inbox.enums.UpdateDecider;
import com.jobwarden.inbox.enums.UpdateDecision;
import com.jobwarden.inbox.exception.InboxErrorCode;
import com.jobwarden.inbox.service.InboxService;
import com.jobwarden.jobs.dto.ApplicationSummary;
import com.jobwarden.jobs.enums.ApplicationStatus;
import com.jobwarden.jobs.service.ApplicationService;
import com.jobwarden.web.user.CurrentUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

@WebMvcTest(InboxController.class)
class InboxControllerTests {

	private static final User ROBERT = new User(1, "Robert", Instant.parse("2026-09-28T10:00:00Z"));

	private static final EmailUpdate REJECTION = EmailUpdate.builder()
		.id(5)
		.receivedAt(Instant.parse("2026-10-30T12:05:00Z"))
		.sender("Ana Pop <ana@acme.com>")
		.subject("Your application to Acme")
		.excerpt("We have decided to move forward with other candidates.")
		.applicationId(7L)
		.jobTitle("Backend engineer")
		.company("Acme")
		.status(ApplicationStatus.REJECTED)
		.decision(UpdateDecision.PENDING)
		.build();

	/** One that names none of the jobs: a job has to be picked for it. */
	private static final EmailUpdate INTERVIEW = EmailUpdate.builder()
		.id(6)
		.receivedAt(Instant.parse("2026-10-31T09:00:00Z"))
		.sender("Mihai <mihai@globex.com>")
		.subject("Let's talk")
		.status(ApplicationStatus.INTERVIEWING)
		.decision(UpdateDecision.PENDING)
		.build();

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private InboxService inbox;

	@MockitoBean
	private ApplicationService applications;

	@MockitoBean
	private DiscoveryService discovery;

	@MockitoBean
	private CurrentUser currentUser;

	@MockitoBean
	private UserService users;

	@BeforeEach
	void selectRobert() {
		given(this.currentUser.get()).willReturn(Optional.of(ROBERT));
		given(this.inbox.localServerHost()).willReturn("127.0.0.1");
		given(this.applications.findAll(1, null)).willReturn(List.of(
				job(7, "Backend engineer", ApplicationStatus.APPLIED), job(8, "Platform engineer", ApplicationStatus.SAVED),
				job(9, "Old one", ApplicationStatus.REJECTED)));
	}

	@Test
	void offersToConnectAMailbox() {
		assertThat(this.mvc.get().uri("/inbox")).hasStatusOk()
			.hasViewName("inbox/inbox")
			.bodyText()
			.contains("Inbox", "Connect your mailbox", "data-mail-provider", "data-host=\"imap.gmail.com\"",
					"name=\"password\"", "App password", "never sends, deletes or marks an email as read");
	}

	@Test
	void offersProtonMailBridgeOnThisComputer() {
		assertThat(this.mvc.get().uri("/inbox")).hasStatusOk()
			.bodyText()
			.contains("Proton Mail (Bridge)", "data-host=\"127.0.0.1\" data-port=\"1143\" data-local=\"true\"",
					"Bridge password", "Proton Mail Bridge has to be open on this computer");
	}

	@Test
	void offersProtonMailBridgeOnTheComputerWhenJobWardenRunsInAContainer() {
		given(this.inbox.localServerHost()).willReturn("host.docker.internal");

		assertThat(this.mvc.get().uri("/inbox")).hasStatusOk()
			.bodyText()
			.contains("data-host=\"host.docker.internal\" data-port=\"1143\" data-local=\"true\"");
	}

	@Test
	void startsTheFormThatCameBackOnItsProvider() {
		willThrow(new BusinessRuleException(InboxErrorCode.LOCAL_SERVER_DOWN, "refused", "127.0.0.1", "1143"))
			.given(this.inbox).connect(eq(1L), any());

		assertThat(this.mvc.post()
			.uri("/inbox/account")
			.param("host", "127.0.0.1")
			.param("port", "1143")
			.param("username", "robert@proton.me")
			.param("password", "bridge password")
			.param("folder", "Labels/Jobs")
			.header("HX-Request", "true")).hasStatusOk()
			.bodyText()
			.contains("Nothing answers at 127.0.0.1, port 1143. If your mail comes through an app on this computer, such as Proton Mail Bridge",
					"data-local=\"true\"\n                        selected=\"selected\">Proton Mail (Bridge)",
					"value=\"127.0.0.1\"", "value=\"1143\"", "value=\"Labels/Jobs\"")
			.doesNotContain("bridge password");
	}

	@Test
	void saysWhatWentWrongWithBridgeInTheProfilesLanguage() {
		given(this.inbox.findAccount(1)).willReturn(Optional.of(new MailAccount("127.0.0.1", 1143, "robert@proton.me",
				"INBOX", "49:BF:C9", Instant.parse("2026-11-03T12:40:00Z"), "Connection refused",
				MailProblem.LOCAL_SERVER_DOWN, 10, InboxAutomation.ASK)));

		assertThat(this.mvc.get().uri("/inbox")).hasStatusOk()
			.bodyText()
			.contains("nothing answered on this computer. If your mail comes through an app here, such as Proton Mail Bridge",
					"JobWarden trusts only the certificate it showed", "SHA-256 49:BF:C9")
			.doesNotContain("Connection refused");
	}

	@Test
	void listsTheEmailsWaitingWithTheJobTheyMatched() {
		given(this.inbox.findAccount(1)).willReturn(Optional.of(new MailAccount("imap.gmail.com", 993, "robert@gmail.com",
				"INBOX", null, Instant.parse("2026-11-02T17:40:00Z"), null, null, 10, InboxAutomation.ASK)));
		given(this.inbox.findPending(1)).willReturn(List.of(REJECTION));

		assertThat(this.mvc.get().uri("/inbox")).hasStatusOk()
			.bodyText()
			.contains("robert@gmail.com", "Check now", "Your application to Acme", "Ana Pop &lt;ana@acme.com&gt;",
					"We have decided to move forward with other candidates.", "<option value=\"7\" selected=\"selected\">",
					"Platform engineer", "hx-post=\"/inbox/updates/apply\"", "name=\"ids\" value=\"5\"", "name=\"job-5\"",
					"name=\"status-5\"", "/inbox/updates/5/dismiss", "data-select-all", "data-select-row", "Apply selected",
					"Dismiss selected", "hx-post=\"/inbox/updates/dismiss\"")
			// Only the jobs still in play
			.doesNotContain("Old one", "name=\"password\"");
	}

	@Test
	void showsWhyAMailboxCouldntBeConnectedWithoutItsPassword() {
		willThrow(new BusinessRuleException(InboxErrorCode.MAILBOX_NOT_REACHED, "refused", "Invalid credentials"))
			.given(this.inbox).connect(eq(1L), any());

		assertThat(this.mvc.post()
			.uri("/inbox/account")
			.param("host", "imap.gmail.com")
			.param("port", "993")
			.param("username", "robert@gmail.com")
			.param("password", "wrong password")
			.param("folder", "")
			.header("HX-Request", "true")).hasStatusOk()
			.bodyText()
			.contains("Couldn’t read the mailbox: Invalid credentials", "value=\"robert@gmail.com\"")
			.doesNotContain("wrong password");
		then(this.inbox).should().connect(1, new NewMailAccount("imap.gmail.com", 993, "robert@gmail.com", "wrong password",
				"INBOX"));
	}

	@Test
	void connectsSaysSoAndReadsTheMailboxInTheBackground() {
		given(this.inbox.findAccount(1)).willReturn(Optional.of(new MailAccount("imap.gmail.com", 993, "robert@gmail.com",
				"INBOX", null, null, null, null, 10, InboxAutomation.ASK)));

		assertThat(this.mvc.post()
			.uri("/inbox/account")
			.param("host", "imap.gmail.com")
			.param("port", "993")
			.param("username", "robert@gmail.com")
			.param("password", "app password")
			.param("folder", "INBOX")
			.header("HX-Request", "true")).hasStatusOk()
			.bodyText()
			.contains("Your mailbox is connected. JobWarden is reading the emails of the last 30 days.", "data-toast",
					"Reading your emails…", "/inbox/account?readSince=", "every 3s")
			.doesNotContain("name=\"password\"");
		then(this.inbox).should().checkSoon(1);
		then(this.inbox).should(never()).check(anyLong());
	}

	@Test
	void waitsForTheReadingThenSaysHowItWent() {
		Instant started = Instant.now().minusSeconds(5);
		given(this.inbox.findAccount(1)).willReturn(Optional.of(new MailAccount("imap.gmail.com", 993, "robert@gmail.com",
				"INBOX", null, started.minusSeconds(3600), null, null, 10, InboxAutomation.ASK)));

		assertThat(this.mvc.get().uri("/inbox/account?readSince=" + started).header("HX-Request", "true")).hasStatusOk()
			.bodyText()
			.contains("Reading your emails…", "every 3s")
			.doesNotContain("data-toast");

		given(this.inbox.findAccount(1)).willReturn(Optional.of(new MailAccount("imap.gmail.com", 993, "robert@gmail.com",
				"INBOX", null, started.plusSeconds(2), null, null, 10, InboxAutomation.ASK)));
		given(this.inbox.countPending(1)).willReturn(2L);

		MvcTestResult read = this.mvc.get().uri("/inbox/account?readSince=" + started).header("HX-Request", "true").exchange();
		assertThat(read).hasStatusOk().headers().hasValue("HX-Trigger", "inbox-read");
		assertThat(read).bodyText()
			.contains("Your mailbox is read: 2 emails about your jobs are waiting.")
			.doesNotContain("Reading your emails…", "every 3s");
	}

	@Test
	void appliesAnUpdateToTheJobPickedNotingTheEmail() {
		given(this.inbox.findPending(1)).willReturn(List.of(REJECTION));

		assertThat(this.mvc.post()
			.uri("/inbox/updates/apply")
			.param("ids", "5")
			.param("job-5", "8")
			.param("status-5", "REJECTED")
			.header("HX-Request", "true")).hasStatusOk()
			.headers()
			.hasValue("HX-Trigger", "applications-changed");
		then(this.inbox).should().apply(1, 5, 8, ApplicationStatus.REJECTED,
				"From the email “Your application to Acme”, sent by Ana Pop <ana@acme.com>", UpdateDecider.YOU);
	}

	@Test
	void appliesNothingWithoutAJob() {
		given(this.inbox.findPending(1)).willReturn(List.of(INTERVIEW));

		assertThat(this.mvc.post().uri("/inbox/updates/apply").param("ids", "6").param("status-6", "INTERVIEWING")
			.header("HX-Request", "true"))
			.hasStatusOk()
			.bodyText()
			.contains("1 email names none of your jobs: pick the one it’s about, then apply it.");
		then(this.inbox).should(never()).apply(anyLong(), anyLong(), anyLong(), any(), any(), any());
	}

	/**
	 * Those ticked go together, each to the job and with the status its card shows, else those it matched; one with no
	 * job stays, and the answer says so. A status an email can't say is the one it matched.
	 */
	@Test
	void appliesTheUpdatesTickedEachAsItsCardShows() {
		EmailUpdate offer = REJECTION.toBuilder().id(7).subject("An offer").status(ApplicationStatus.OFFER).build();
		given(this.inbox.findPending(1)).willReturn(List.of(REJECTION, INTERVIEW, offer));

		assertThat(this.mvc.post()
			.uri("/inbox/updates/apply")
			.param("ids", "5", "6", "7", "99")
			.param("job-5", "8")
			.param("status-5", "INTERVIEWING")
			.param("status-6", "INTERVIEWING")
			.param("status-7", "SAVED")
			.header("HX-Request", "true")).hasStatusOk()
			.headers()
			.hasValue("HX-Trigger", "applications-changed");
		assertThat(this.mvc.post()
			.uri("/inbox/updates/apply")
			.param("ids", "5", "6", "7")
			.header("HX-Request", "true")).bodyText()
			.contains("2 emails applied to their jobs.", "1 email names none of your jobs");

		then(this.inbox).should().apply(eq(1L), eq(5L), eq(8L), eq(ApplicationStatus.INTERVIEWING), any(), eq(UpdateDecider.YOU));
		then(this.inbox).should(times(2)).apply(eq(1L), eq(7L), eq(7L), eq(ApplicationStatus.OFFER),
				eq("From the email “An offer”, sent by Ana Pop <ana@acme.com>"), eq(UpdateDecider.YOU));
		then(this.inbox).should(never()).apply(anyLong(), eq(6L), anyLong(), any(), any(), any());
	}

	@Test
	void dismissesTheUpdatesTicked() {
		given(this.inbox.findPending(1)).willReturn(List.of(REJECTION, INTERVIEW));

		assertThat(this.mvc.post()
			.uri("/inbox/updates/dismiss")
			.param("ids", "5", "6", "6", "99")
			.header("HX-Request", "true")).hasStatusOk()
			.bodyText()
			.contains("2 emails dismissed.");

		then(this.inbox).should().dismiss(1, 5, UpdateDecider.YOU);
		then(this.inbox).should().dismiss(1, 6, UpdateDecider.YOU);
		then(this.inbox).should(never()).dismiss(1, 99, UpdateDecider.YOU);
	}

	@Test
	void saysHowOftenTheMailboxIsReadAndWhatBecomesOfTheUpdates() {
		given(this.inbox.findAccount(1)).willReturn(Optional.of(new MailAccount("imap.gmail.com", 993, "robert@gmail.com",
				"INBOX", null, null, null, null, 30, InboxAutomation.CLAUDE)));

		assertThat(this.mvc.get().uri("/inbox")).hasStatusOk()
			.bodyText()
			.contains("Read every 30 minutes.", "JobWarden applies those it matches to a job; the assistant sorts the others.",
					"href=\"/settings#inbox\"");
	}

	@Test
	void asksClaudeToSortTheUpdatesWaiting() {
		given(this.inbox.findPending(1)).willReturn(List.of(REJECTION));
		given(this.discovery.findLatestRequest(1, AiRequestKind.SORT_INBOX)).willReturn(Optional.empty())
			.willReturn(Optional.of(sorting(AiRequestStatus.WAITING)));

		assertThat(this.mvc.post().uri("/inbox/sort").header("HX-Request", "true")).hasStatusOk()
			.bodyText()
			.contains("Do JobWarden request 9: call get_request with request_id 9 and profile_id 1",
					"hx-get=\"/inbox/sort\" hx-trigger=\"every 5s\"", "Waiting for the AI Assistant");
		then(this.discovery).should().createRequest(1, AiRequestKind.SORT_INBOX, AiRequirements.NONE);
	}

	@Test
	void offersClaudeTheUpdatesWaitingButOnlyOnce() {
		given(this.inbox.findPending(1)).willReturn(List.of(REJECTION));
		given(this.discovery.findLatestRequest(1, AiRequestKind.SORT_INBOX))
			.willReturn(Optional.of(sorting(AiRequestStatus.WORKING)));

		assertThat(this.mvc.post().uri("/inbox/sort").header("HX-Request", "true")).hasStatusOk()
			.bodyText()
			.contains("The AI Assistant is on it")
			.doesNotContain("Ask the AI Assistant to sort them");
		then(this.discovery).should(never()).createRequest(anyLong(), any(AiRequestKind.class), any(AiRequirements.class));
	}

	@Test
	void loadsTheUpdatesAnewOnceClaudeIsDone() {
		given(this.discovery.findLatestRequest(1, AiRequestKind.SORT_INBOX))
			.willReturn(Optional.of(sorting(AiRequestStatus.DONE)));

		assertThat(this.mvc.get().uri("/inbox/sort").header("HX-Request", "true")).hasStatusOk()
			.bodyText()
			.contains("hx-get=\"/inbox/updates\" hx-trigger=\"load\"", "The assistant, the last time: Applied 3, dismissed 1.")
			.doesNotContain("every 5s");
	}

	@Test
	void showsWhatJobWardenAndClaudeDidOnTheirOwn() {
		given(this.inbox.findDecidedForYou(eq(1L), any())).willReturn(List.of(
				REJECTION.toBuilder().decision(UpdateDecision.APPLIED).decidedBy(UpdateDecider.JOBWARDEN)
					.decidedAt(Instant.now()).build(),
				REJECTION.toBuilder().id(6).subject("Weekly jobs for you").applicationId(null).decision(UpdateDecision.DISMISSED)
					.decidedBy(UpdateDecider.CLAUDE).decidedAt(Instant.now()).build()));

		assertThat(this.mvc.get().uri("/inbox")).hasStatusOk()
			.bodyText()
			.contains("Done for you lately", "Done by JobWarden, on its own", "href=\"/applications/7\"",
					"Done by the AI Assistant", "Weekly jobs for you", "/inbox/updates/6/reopen", "Bring back");
	}

	@Test
	void bringsBackAnUpdateClaudeDismissed() {
		assertThat(this.mvc.post().uri("/inbox/updates/6/reopen").header("HX-Request", "true")).hasStatusOk();
		then(this.inbox).should().reopen(1, 6);
	}

	private static AiRequest sorting(AiRequestStatus status) {
		return new AiRequest(9, AiRequestKind.SORT_INBOX, AiRequirements.NONE, status,
				(status == AiRequestStatus.DONE) ? "Applied 3, dismissed 1." : null, 0, Instant.now(), null, null, null, null);
	}

	private static ApplicationSummary job(long id, String title, ApplicationStatus status) {
		return ApplicationSummary.builder()
			.id(id)
			.title(title)
			.company("Acme")
			.status(status)
			.capturedAt(Instant.now())
			.build();
	}

}
