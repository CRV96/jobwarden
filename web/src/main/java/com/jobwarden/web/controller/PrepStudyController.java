package com.jobwarden.web.controller;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.jobwarden.common.exception.BusinessRuleException;
import com.jobwarden.identity.dto.User;
import com.jobwarden.prep.dto.NewPrepAsk;
import com.jobwarden.prep.dto.PrepAsk;
import com.jobwarden.prep.dto.StudyTopic;
import com.jobwarden.prep.enums.AskKind;
import com.jobwarden.prep.enums.TopicStatus;
import com.jobwarden.prep.exception.PrepTopicNotFoundException;
import com.jobwarden.prep.service.PrepStudyService;
import com.jobwarden.web.constants.ControllerConstants;
import com.jobwarden.web.constants.ModelAttributes;
import com.jobwarden.web.constants.Views;
import com.jobwarden.web.view.FormTexts;
import lombok.RequiredArgsConstructor;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import static com.jobwarden.web.controller.Pages.requireProfile;

/**
 * An interview prep's Study tab: the topics to study, each with notes to read, key points, and where to learn more
 * (documentation, courses, books), which the AI Assistant writes; how far along the profile is with each; and a quiz
 * on each, or a lesson in a conversation with its assistant. What's asked of the assistant goes through the prep's own
 * ask (PrepController), from this tab.
 */
@PageController
@RequestMapping(ControllerConstants.PREP + "/{prepId}/study")
@RequiredArgsConstructor
class PrepStudyController {

	private final PrepStudyService study;

	private final PrepViews views;

	private final FormTexts formTexts;

	@GetMapping
	String page(@PathVariable long prepId, Model model) {
		this.views.study(model, requireProfile(model), prepId);
		return Views.PREP;
	}

	/**
	 * Topics the profile wants to study, typed or picked from the suggestions. With {@code ask}, the AI Assistant is
	 * asked for notes and a quiz on each that has no notes yet. When they can't be added, they stay in the field.
	 */
	@PostMapping("/topics")
	String addTopics(@PathVariable long prepId, @RequestParam(defaultValue = "") List<String> titles,
			@RequestParam(defaultValue = "false") boolean ask, Model model) {
		User profile = requireProfile(model);
		long userId = profile.id();
		List<StudyTopic> added;
		try {
			added = this.study.addTopics(userId, prepId, titles);
		} catch (BusinessRuleException refused) {
			model.addAttribute(ModelAttributes.PREP_ERROR, this.formTexts.message(refused));
			model.addAttribute(ModelAttributes.PREP_TYPED_TOPICS, titles);
			return this.views.study(model, profile, prepId);
		}
		if (ask) {
			try {
				this.views.ask(userId, prepId, added.stream()
					.filter(topic -> !topic.hasNotes())
					.flatMap(topic -> Stream.of(AskKind.STUDY, AskKind.QUIZ)
						.map(kind -> NewPrepAsk.builder().kind(kind).topicId(topic.id()).build()))
					.toList());
			} catch (BusinessRuleException refused) {
				model.addAttribute(ModelAttributes.PREP_ERROR, this.formTexts.message(refused));
			}
		}
		return this.views.study(model, profile, prepId);
	}

	/**
	 * A study plan from the AI Assistant, on the topics typed in the field when there are some, else on what the prep is
	 * for; with {@code ask}, a quiz on it too.
	 */
	@PostMapping("/plan")
	String plan(@PathVariable long prepId, @RequestParam(defaultValue = "") List<String> titles,
			@RequestParam(defaultValue = "false") boolean ask, Model model) {
		User profile = requireProfile(model);
		long userId = profile.id();
		String on = titles.stream()
			.map(String::strip)
			.filter(title -> !title.isEmpty())
			.distinct()
			.collect(Collectors.joining(", "));
		String note = on.isEmpty() ? null
				: (on.length() <= PrepAsk.NOTE_MAX_LENGTH) ? on : on.substring(0, PrepAsk.NOTE_MAX_LENGTH - 1).strip() + "…";
		try {
			this.views.ask(userId, prepId, Stream.of(AskKind.STUDY, AskKind.QUIZ)
				.filter(kind -> ask || kind == AskKind.STUDY)
				.map(kind -> NewPrepAsk.builder().kind(kind).note(note).build())
				.toList());
		} catch (BusinessRuleException refused) {
			model.addAttribute(ModelAttributes.PREP_ERROR, this.formTexts.message(refused));
			model.addAttribute(ModelAttributes.PREP_TYPED_TOPICS, titles);
		}
		return this.views.study(model, profile, prepId);
	}

	@PostMapping("/topics/{topicId}/status")
	String status(@PathVariable long prepId, @PathVariable long topicId, @RequestParam TopicStatus status,
			Model model) {
		User profile = requireProfile(model);
		requireInPrep(profile.id(), prepId, topicId);
		this.study.changeStatus(profile.id(), topicId, status);
		return this.views.study(model, profile, prepId);
	}

	@PostMapping("/topics/{topicId}/delete")
	String delete(@PathVariable long prepId, @PathVariable long topicId, Model model) {
		User profile = requireProfile(model);
		requireInPrep(profile.id(), prepId, topicId);
		this.study.deleteTopic(profile.id(), topicId);
		return this.views.study(model, profile, prepId);
	}

	private void requireInPrep(long userId, long prepId, long topicId) {
		if (this.study.prepOfTopic(userId, topicId) != prepId) {
			throw new PrepTopicNotFoundException(topicId);
		}
	}

}
