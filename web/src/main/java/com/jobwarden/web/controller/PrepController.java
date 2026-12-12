package com.jobwarden.web.controller;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.jobwarden.common.exception.BusinessRuleException;
import com.jobwarden.discover.dto.AiRequest;
import com.jobwarden.discover.service.DiscoveryService;
import com.jobwarden.identity.dto.User;
import com.jobwarden.jobs.dto.ApplicationDetails;
import com.jobwarden.jobs.dto.ApplicationSummary;
import com.jobwarden.jobs.enums.ApplicationStatus;
import com.jobwarden.jobs.exception.ApplicationNotFoundException;
import com.jobwarden.jobs.service.ApplicationService;
import com.jobwarden.prep.dto.NewPrep;
import com.jobwarden.prep.dto.NewPrepAsk;
import com.jobwarden.prep.dto.NewPrepQuestion;
import com.jobwarden.prep.dto.Prep;
import com.jobwarden.prep.dto.PrepAnswer;
import com.jobwarden.prep.dto.PrepFeedback;
import com.jobwarden.prep.dto.PrepQuestion;
import com.jobwarden.prep.enums.AnswerAuthor;
import com.jobwarden.prep.enums.AskKind;
import com.jobwarden.prep.enums.PrepKind;
import com.jobwarden.prep.enums.QuestionCategory;
import com.jobwarden.prep.enums.QuestionSource;
import com.jobwarden.prep.enums.QuestionStatus;
import com.jobwarden.prep.service.PrepService;
import com.jobwarden.web.constants.ControllerConstants;
import com.jobwarden.web.constants.HtmxHeaders;
import com.jobwarden.web.constants.ModelAttributes;
import com.jobwarden.web.constants.Views;
import com.jobwarden.web.dto.NewPrepForm;
import com.jobwarden.web.dto.PrepAskForm;
import com.jobwarden.web.dto.PrepForm;
import com.jobwarden.web.enums.PrepTab;
import com.jobwarden.web.view.FormTexts;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

import org.springframework.http.ResponseEntity;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import static com.jobwarden.web.controller.Pages.redirectTo;
import static com.jobwarden.web.controller.Pages.requireProfile;

/**
 * The Interview prep page: preps for HR interviews, technical topics and jobs, each a list of questions answered in
 * versions. The profile writes its own versions, saved as it types; the AI Assistant's go beside them. What the profile
 * asks the assistant for (questions, a draft, a review, a comparison, study notes, a quiz) waits on the prep, and one
 * PREP request does it all; or the profile talks a question through with its assistant, which reads and saves through
 * the MCP server. Its study topics and quizzes have their own tabs (PrepStudyController, PrepQuizController).
 * <p>
 * The questions and the one picked (q) with the version shown (v) swap together after each change (HTMX); the part
 * about the assistant asks again every few seconds while it's on it. What's asked of the assistant comes back to the
 * tab it was asked from (tab).
 */
@PageController
@RequestMapping(ControllerConstants.PREP)
@RequiredArgsConstructor
class PrepController {

	/** The jobs a prep can be for: those still in play, the interviews first. */
	private static final List<ApplicationStatus> JOB_STATUSES = List.of(ApplicationStatus.INTERVIEWING,
			ApplicationStatus.APPLIED, ApplicationStatus.OFFER, ApplicationStatus.SAVED);

	private final PrepService preps;

	private final PrepStarts starts;

	private final PrepViews views;

	private final ApplicationService applications;

	private final DiscoveryService discovery;

	private final FormTexts formTexts;

	@GetMapping
	String list(Model model) {
		return showList(model, requireProfile(model).id(), NewPrepForm.NEW);
	}

	/**
	 * Starts a prep with what it starts with, and for a technical one or a job's, asks the AI Assistant for its
	 * questions at once.
	 */
	@PostMapping
	String create(NewPrepForm form, Model model) {
		long userId = requireProfile(model).id();
		try {
			NewPrep asked = this.starts.of(userId, form);
			return redirectTo(ControllerConstants.PREP + "/" + start(userId, asked).id());
		} catch (BusinessRuleException refused) {
			model.addAttribute(ModelAttributes.PREP_ERROR, this.formTexts.message(refused));
			return showList(model, userId, form);
		}
	}

	/**
	 * From a job's interview brief: the job's prep, started now when it has none.
	 */
	@PostMapping("/for-job/{applicationId}")
	String forJob(@PathVariable long applicationId, Model model) {
		long userId = requireProfile(model).id();
		Prep prep = this.preps.findForJob(userId, applicationId).orElseGet(() -> {
			ApplicationDetails job = this.applications.findById(userId, applicationId)
				.orElseThrow(() -> new ApplicationNotFoundException(applicationId));
			return start(userId, this.starts.forJob(userId, job, null));
		});
		return redirectTo(ControllerConstants.PREP + "/" + prep.id());
	}

	private Prep start(long userId, NewPrep asked) {
		Prep prep = this.preps.create(userId, asked);
		List<AskKind> asks = PrepStarts.asksAtStart(prep.kind());
		asks.forEach(kind -> this.preps.ask(userId, prep.id(), NewPrepAsk.builder().kind(kind).build()));
		if (!asks.isEmpty()) {
			this.discovery.createPrepRequest(userId, prep.id());
		}
		return prep;
	}

	@GetMapping("/{prepId}")
	String page(@PathVariable long prepId, @RequestParam(required = false) @Nullable Long q,
			@RequestParam(required = false) @Nullable Long v, Model model) {
		this.views.questions(model, requireProfile(model), prepId, q, v);
		return Views.PREP;
	}

	/**
	 * Keeps the prep's details; when it can't, the page says why.
	 */
	@PostMapping("/{prepId}")
	String change(@PathVariable long prepId, PrepForm form, Model model) {
		User profile = requireProfile(model);
		try {
			this.preps.change(profile.id(), prepId, form.toChange());
		} catch (BusinessRuleException refused) {
			model.addAttribute(ModelAttributes.PREP_ERROR, this.formTexts.message(refused));
			this.views.questions(model, profile, prepId, null, null);
			return Views.PREP;
		}
		return redirectTo(ControllerConstants.PREP + "/" + prepId);
	}

	/**
	 * Called by HTMX: {@code HX-Redirect} then sends the browser to the list.
	 */
	@PostMapping("/{prepId}/delete")
	ResponseEntity<Void> delete(@PathVariable long prepId, Model model) {
		this.preps.delete(requireProfile(model).id(), prepId);
		return ResponseEntity.noContent().header(HtmxHeaders.REDIRECT, ControllerConstants.PREP).build();
	}

	/**
	 * What waits for the AI Assistant, asked again every few seconds while it's on it. {@code was} is the request open
	 * when it last asked: once that's finished, it says so, with a link to what it wrote.
	 */
	@GetMapping("/{prepId}/assistant")
	String assistant(@PathVariable long prepId, @RequestParam(defaultValue = "QUESTIONS") PrepTab tab,
			@RequestParam(required = false) @Nullable Long q, @RequestParam(required = false) @Nullable Long v,
			@RequestParam(required = false) @Nullable Long was, Model model) {
		this.views.show(model, requireProfile(model), prepId, tab, q, v);
		if (model.getAttribute(ModelAttributes.PREP_ASSISTANT_REQUEST) instanceof AiRequest request && was != null
				&& request.id() == was && !request.status().isOpen()) {
			model.addAttribute(ModelAttributes.PREP_FINISHED, request);
		}
		return Views.PREP_ASSISTANT_FRAGMENT;
	}

	@PostMapping("/{prepId}/questions")
	String addQuestion(@PathVariable long prepId, @RequestParam(defaultValue = "HR") QuestionCategory category,
			@RequestParam(defaultValue = "") String text, Model model) {
		User profile = requireProfile(model);
		try {
			PrepQuestion added = this.preps.addQuestion(profile.id(), prepId,
					NewPrepQuestion.builder().category(category).text(text).source(QuestionSource.MINE).build());
			return this.views.questions(model, profile, prepId, added.id(), null);
		} catch (BusinessRuleException refused) {
			model.addAttribute(ModelAttributes.PREP_ERROR, this.formTexts.message(refused));
			return this.views.questions(model, profile, prepId, null, null);
		}
	}

	@GetMapping("/{prepId}/questions/{questionId}")
	String question(@PathVariable long prepId, @PathVariable long questionId,
			@RequestParam(required = false) @Nullable Long v, Model model) {
		return this.views.questions(model, requireProfile(model), prepId, questionId, v);
	}

	@PostMapping("/{prepId}/questions/{questionId}/status")
	String status(@PathVariable long prepId, @PathVariable long questionId, @RequestParam QuestionStatus status,
			@RequestParam(required = false) @Nullable Long v, Model model) {
		User profile = requireProfile(model);
		this.preps.changeStatus(profile.id(), questionId, status);
		return this.views.questions(model, profile, prepId, questionId, v);
	}

	@PostMapping("/{prepId}/questions/{questionId}/delete")
	String deleteQuestion(@PathVariable long prepId, @PathVariable long questionId, Model model) {
		User profile = requireProfile(model);
		this.preps.deleteQuestion(profile.id(), questionId);
		return this.views.questions(model, profile, prepId, null, null);
	}

	/**
	 * Saves the profile's own version as it types (answerId 0: a new one), and says so; the page then knows the new
	 * version's id.
	 */
	@PostMapping("/{prepId}/questions/{questionId}/answers")
	String saveAnswer(@PathVariable long prepId, @PathVariable long questionId,
			@RequestParam(defaultValue = "0") long answerId, @RequestParam(defaultValue = "") String text, Model model) {
		long userId = requireProfile(model).id();
		try {
			model.addAttribute(ModelAttributes.PREP_SAVED, this.preps.saveAnswer(userId, questionId, answerId, text));
		} catch (BusinessRuleException refused) {
			model.addAttribute(ModelAttributes.PREP_ERROR, this.formTexts.message(refused));
		}
		return Views.PREP_SAVED_FRAGMENT;
	}

	/** A new, empty version of the profile's own, to write another way. */
	@PostMapping("/{prepId}/questions/{questionId}/answers/new")
	String newAnswer(@PathVariable long prepId, @PathVariable long questionId, Model model) {
		return addVersion(model, prepId, questionId, profile -> "");
	}

	/** The AI Assistant's version as the profile's own, to change: the assistant's stays as it wrote it. */
	@PostMapping("/{prepId}/questions/{questionId}/answers/{answerId}/copy")
	String copyAnswer(@PathVariable long prepId, @PathVariable long questionId, @PathVariable long answerId,
			Model model) {
		return addVersion(model, prepId, questionId,
				userId -> this.preps.findQuestion(userId, questionId).answer(answerId).map(PrepAnswer::text).orElse(""));
	}

	/** The tighter version the review suggested, as the profile's own. */
	@PostMapping("/{prepId}/questions/{questionId}/tighter")
	String useTighter(@PathVariable long prepId, @PathVariable long questionId, Model model) {
		return addVersion(model, prepId, questionId, userId -> Optional
			.ofNullable(this.preps.findQuestion(userId, questionId).feedback())
			.map(PrepFeedback::tighter)
			.orElse(""));
	}

	/**
	 * @param text the new version's text, from the profile's id
	 */
	private String addVersion(Model model, long prepId, long questionId, Function<Long, String> text) {
		User profile = requireProfile(model);
		try {
			PrepAnswer added = this.preps.addAnswer(profile.id(), questionId, AnswerAuthor.MINE, null,
					text.apply(profile.id()));
			return this.views.questions(model, profile, prepId, questionId, added.id());
		} catch (BusinessRuleException refused) {
			model.addAttribute(ModelAttributes.PREP_ERROR, this.formTexts.message(refused));
			return this.views.questions(model, profile, prepId, questionId, null);
		}
	}

	@PostMapping("/{prepId}/questions/{questionId}/answers/{answerId}/delete")
	String deleteAnswer(@PathVariable long prepId, @PathVariable long questionId, @PathVariable long answerId,
			Model model) {
		User profile = requireProfile(model);
		this.preps.deleteAnswer(profile.id(), answerId);
		return this.views.questions(model, profile, prepId, questionId, null);
	}

	/**
	 * Asks the AI Assistant for something on the prep, and a request to do it, unless one waits already: a request
	 * hands out every ask waiting when the assistant picks it up. A review of the profile's own version saves the text
	 * typed first, a new version's too (answerId 0), and asks about the version saved. Study notes may bring a quiz on
	 * them along.
	 */
	@PostMapping("/{prepId}/ask")
	String ask(@PathVariable long prepId, PrepAskForm form, @RequestParam(defaultValue = "QUESTIONS") PrepTab tab,
			@RequestParam(required = false) @Nullable Long v, Model model) {
		User profile = requireProfile(model);
		long userId = profile.id();
		Long questionId = form.questionId();
		Long answerId = form.answerId();
		String text = form.text();
		try {
			if (form.kind() == AskKind.REVIEW && text != null && questionId != null) {
				long typedIn = Objects.requireNonNullElse(answerId, 0L);
				if (typedIn != 0 || !text.isBlank()) {
					answerId = this.preps.saveAnswer(userId, questionId, typedIn, text).id();
				}
			}
			this.preps.ask(userId, prepId, form.toAsk(answerId));
			if (form.kind() == AskKind.STUDY && form.isQuizToo()) {
				this.preps.ask(userId, prepId, form.quizOnIt());
			}
			if (openRequest(userId, prepId).isEmpty()) {
				this.discovery.createPrepRequest(userId, prepId);
			}
		} catch (BusinessRuleException refused) {
			model.addAttribute(ModelAttributes.PREP_ERROR, this.formTexts.message(refused));
		}
		return this.views.show(model, profile, prepId, tab, questionId, (v != null) ? v : answerId);
	}

	/**
	 * Takes an ask back; with none left, a request still waiting for the assistant goes too.
	 */
	@PostMapping("/{prepId}/asks/{askId}/delete")
	String deleteAsk(@PathVariable long prepId, @PathVariable long askId,
			@RequestParam(defaultValue = "QUESTIONS") PrepTab tab, @RequestParam(required = false) @Nullable Long q,
			@RequestParam(required = false) @Nullable Long v, Model model) {
		User profile = requireProfile(model);
		this.preps.deleteAsk(profile.id(), askId);
		if (this.preps.find(profile.id(), prepId).asks().isEmpty()) {
			openRequest(profile.id(), prepId).filter(request -> request.startedAt() == null)
				.ifPresent(request -> this.discovery.cancelRequest(profile.id(), request.id()));
		}
		return this.views.show(model, profile, prepId, tab, q, v);
	}

	/** Asks the AI Assistant again for what still waits, e.g. after taking the last request back. */
	@PostMapping("/{prepId}/request")
	String request(@PathVariable long prepId, @RequestParam(defaultValue = "QUESTIONS") PrepTab tab,
			@RequestParam(required = false) @Nullable Long q, @RequestParam(required = false) @Nullable Long v,
			Model model) {
		User profile = requireProfile(model);
		if (openRequest(profile.id(), prepId).isEmpty() && !this.preps.find(profile.id(), prepId).asks().isEmpty()) {
			this.discovery.createPrepRequest(profile.id(), prepId);
		}
		return this.views.show(model, profile, prepId, tab, q, v);
	}

	/** Takes the request back: what it was asked stays on the prep, for later. */
	@PostMapping("/{prepId}/cancel")
	String cancel(@PathVariable long prepId, @RequestParam(defaultValue = "QUESTIONS") PrepTab tab,
			@RequestParam(required = false) @Nullable Long q, @RequestParam(required = false) @Nullable Long v,
			Model model) {
		User profile = requireProfile(model);
		openRequest(profile.id(), prepId).ifPresent(request -> this.discovery.cancelRequest(profile.id(), request.id()));
		return this.views.show(model, profile, prepId, tab, q, v);
	}

	private Optional<AiRequest> openRequest(long userId, long prepId) {
		return this.discovery.findLatestPrepRequest(userId, prepId).filter(request -> request.status().isOpen());
	}

	/**
	 * The list of preps, and the form to start one.
	 */
	private String showList(Model model, long userId, NewPrepForm form) {
		List<ApplicationSummary> jobs = this.applications.findAll(userId, null);
		model.addAttribute(ModelAttributes.PREPS, this.preps.findAll(userId));
		model.addAttribute(ModelAttributes.PREP_JOBS_BY_ID, jobs.stream()
			.collect(Collectors.toMap(ApplicationSummary::id, Function.identity(), (first, second) -> first)));
		model.addAttribute(ModelAttributes.PREP_JOBS, jobs.stream()
			.filter(job -> JOB_STATUSES.contains(job.status()))
			.sorted(Comparator.comparingInt(job -> JOB_STATUSES.indexOf(job.status())))
			.toList());
		model.addAttribute(ModelAttributes.PREP_FORM, form);
		model.addAttribute(ModelAttributes.PREP_KINDS, PrepKind.values());
		model.addAttribute(ModelAttributes.PREP_TOPIC_SUGGESTIONS, this.starts.topicSuggestions(userId));
		return Views.PREP_LIST;
	}

}
