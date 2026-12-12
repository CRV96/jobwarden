package com.jobwarden.web.controller;

import java.util.List;

import com.jobwarden.common.exception.BusinessRuleException;
import com.jobwarden.identity.dto.User;
import com.jobwarden.prep.dto.NewPrepAsk;
import com.jobwarden.prep.dto.Quiz;
import com.jobwarden.prep.dto.QuizAttempt;
import com.jobwarden.prep.enums.AskKind;
import com.jobwarden.prep.enums.TopicStatus;
import com.jobwarden.prep.exception.PrepQuizNotFoundException;
import com.jobwarden.prep.service.PrepStudyService;
import com.jobwarden.web.constants.ControllerConstants;
import com.jobwarden.web.constants.HtmxHeaders;
import com.jobwarden.web.constants.ModelAttributes;
import com.jobwarden.web.constants.Views;
import com.jobwarden.web.view.FormTexts;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import static com.jobwarden.web.controller.Pages.requireProfile;

/**
 * An interview prep's Quizzes tab: the multiple-choice quizzes the AI Assistant wrote, and taking one, a question at a
 * time: each is marked as it's answered, with why, and the score shows at the end, passed or not. A quiz can be taken
 * again as often as the profile likes; the assistant can make another of the questions it got wrong.
 * <p>
 * The question shown is {@code n}, from 1. Taking a quiz swaps the tab's part (HTMX); its address stays the attempt's,
 * which shows it whole.
 */
@PageController
@RequestMapping(ControllerConstants.PREP + "/{prepId}/quizzes")
@RequiredArgsConstructor
class PrepQuizController {

	private final PrepStudyService study;

	private final PrepViews views;

	private final FormTexts formTexts;

	@GetMapping
	String page(@PathVariable long prepId, Model model) {
		this.views.quizzes(model, requireProfile(model), prepId);
		return Views.PREP;
	}

	/**
	 * The quiz where the profile left it: the attempt it's in the middle of, else its last score, else the list, to
	 * start it from.
	 */
	@GetMapping("/{quizId}")
	String quiz(@PathVariable long prepId, @PathVariable long quizId, Model model) {
		User profile = requireProfile(model);
		Quiz quiz = requireInPrep(profile.id(), prepId, quizId);
		QuizAttempt attempt = quiz.unfinished().or(quiz::last).orElse(null);
		if (attempt == null) {
			this.views.quizzes(model, profile, prepId);
		} else {
			this.views.quiz(model, profile, prepId, attempt, null);
		}
		return Views.PREP;
	}

	/**
	 * Takes the quiz: where it was left, or from its first question. The address becomes the attempt's.
	 */
	@PostMapping("/{quizId}/start")
	String start(@PathVariable long prepId, @PathVariable long quizId, HttpServletResponse response, Model model) {
		User profile = requireProfile(model);
		requireInPrep(profile.id(), prepId, quizId);
		QuizAttempt attempt = this.study.start(profile.id(), quizId);
		response.setHeader(HtmxHeaders.PUSH_URL, attemptUrl(prepId, attempt));
		return this.views.quiz(model, profile, prepId, attempt, null);
	}

	@GetMapping("/{quizId}/attempts/{attemptId}")
	String attempt(@PathVariable long prepId, @PathVariable long quizId, @PathVariable long attemptId,
			@RequestParam(required = false) @Nullable Integer n, Model model) {
		User profile = requireProfile(model);
		this.views.quiz(model, profile, prepId, requireAttempt(profile.id(), prepId, quizId, attemptId), index(n));
		return Views.PREP;
	}

	/**
	 * A question of the attempt, marked if it's answered; without one asked for, the next to answer, or the score.
	 */
	@GetMapping("/{quizId}/attempts/{attemptId}/question")
	String question(@PathVariable long prepId, @PathVariable long quizId, @PathVariable long attemptId,
			@RequestParam(required = false) @Nullable Integer n, Model model) {
		User profile = requireProfile(model);
		return this.views.quiz(model, profile, prepId, requireAttempt(profile.id(), prepId, quizId, attemptId),
				index(n));
	}

	/**
	 * Answers question {@code n} with the options chosen, by their index from 0, and shows it marked; with none chosen,
	 * shows it again, saying so.
	 */
	@PostMapping("/{quizId}/attempts/{attemptId}/answer")
	String answer(@PathVariable long prepId, @PathVariable long quizId, @PathVariable long attemptId,
			@RequestParam int n, @RequestParam(name = "option", required = false) @Nullable List<Integer> options,
			Model model) {
		User profile = requireProfile(model);
		requireAttempt(profile.id(), prepId, quizId, attemptId);
		List<Integer> chosen = (options == null) ? List.of() : options;
		if (chosen.isEmpty()) {
			model.addAttribute(ModelAttributes.PREP_QUIZ_HINT, true);
		}
		QuizAttempt answered = this.study.answer(profile.id(), attemptId, n - 1, chosen);
		return this.views.quiz(model, profile, prepId, answered, n - 1);
	}

	/**
	 * Passed: the quiz's topic is one the profile knows. The score shows again.
	 */
	@PostMapping("/{quizId}/attempts/{attemptId}/known")
	String known(@PathVariable long prepId, @PathVariable long quizId, @PathVariable long attemptId, Model model) {
		User profile = requireProfile(model);
		QuizAttempt attempt = requireAttempt(profile.id(), prepId, quizId, attemptId);
		Long topicId = this.study.findQuiz(profile.id(), quizId).topicId();
		if (topicId != null) {
			this.study.changeStatus(profile.id(), topicId, TopicStatus.KNOWN);
		}
		return this.views.quiz(model, profile, prepId, attempt, null);
	}

	/**
	 * Asks the AI Assistant for a quiz of the questions the profile got wrong, asked another way. The score shows again.
	 */
	@PostMapping("/{quizId}/attempts/{attemptId}/mistakes")
	String mistakes(@PathVariable long prepId, @PathVariable long quizId, @PathVariable long attemptId, Model model) {
		User profile = requireProfile(model);
		QuizAttempt attempt = requireAttempt(profile.id(), prepId, quizId, attemptId);
		try {
			this.views.ask(profile.id(), prepId, List.of(NewPrepAsk.builder().kind(AskKind.QUIZ).quizId(quizId).build()));
		} catch (BusinessRuleException refused) {
			model.addAttribute(ModelAttributes.PREP_ERROR, this.formTexts.message(refused));
		}
		return this.views.quiz(model, profile, prepId, attempt, null);
	}

	/**
	 * Deletes the quiz, with every time it was taken; the list shows again, at its own address.
	 */
	@PostMapping("/{quizId}/delete")
	String delete(@PathVariable long prepId, @PathVariable long quizId, HttpServletResponse response, Model model) {
		User profile = requireProfile(model);
		requireInPrep(profile.id(), prepId, quizId);
		this.study.deleteQuiz(profile.id(), quizId);
		response.setHeader(HtmxHeaders.PUSH_URL, ControllerConstants.PREP + "/" + prepId + "/quizzes");
		return this.views.quizzes(model, profile, prepId);
	}

	private Quiz requireInPrep(long userId, long prepId, long quizId) {
		if (this.study.prepOfQuiz(userId, quizId) != prepId) {
			throw new PrepQuizNotFoundException("quiz " + quizId + " in prep " + prepId);
		}
		return this.study.findQuiz(userId, quizId);
	}

	private QuizAttempt requireAttempt(long userId, long prepId, long quizId, long attemptId) {
		requireInPrep(userId, prepId, quizId);
		QuizAttempt attempt = this.study.findAttempt(userId, attemptId);
		if (attempt.quizId() != quizId) {
			throw new PrepQuizNotFoundException("attempt " + attemptId + " at quiz " + quizId);
		}
		return attempt;
	}

	private static String attemptUrl(long prepId, QuizAttempt attempt) {
		return ControllerConstants.PREP + "/" + prepId + "/quizzes/" + attempt.quizId() + "/attempts/" + attempt.id();
	}

	/**
	 * @return the question's index, from 0, for its number from 1
	 */
	private static @Nullable Integer index(@Nullable Integer n) {
		return (n == null) ? null : n - 1;
	}

}
