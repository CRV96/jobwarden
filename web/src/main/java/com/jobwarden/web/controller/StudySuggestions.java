package com.jobwarden.web.controller;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import com.jobwarden.jobs.dto.ApplicationDetails;
import com.jobwarden.jobs.dto.FitRequirement;
import com.jobwarden.jobs.dto.JobFit;
import com.jobwarden.jobs.enums.RequirementImportance;
import com.jobwarden.jobs.enums.RequirementMatch;
import com.jobwarden.jobs.service.JobFitService;
import com.jobwarden.prep.dto.Prep;
import com.jobwarden.prep.dto.StudyTopic;
import com.jobwarden.prep.enums.PrepKind;
import com.jobwarden.web.dto.TagSuggestion;
import com.jobwarden.web.enums.StudyCatalog;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

/**
 * What the Study tab suggests learning, to pick in its field of topics, in this order: what the AI Assistant suggested
 * for the prep; for a job's, what its fit found missing from the CV, the must-haves first; for HR, what every interview
 * needs; the catalog's topics on the technologies the prep, the job's title, its fit and its posting mention, the first
 * of each in turn, then the second; and for a job's, what every interview needs. Never a topic the prep has.
 */
@Component
@RequiredArgsConstructor
class StudySuggestions {

	/** The most suggestions: the field shows a few at a time, those that match what's typed. */
	static final int MAX = 40;

	/** The job's requirements suggested at most: a posting lists many. */
	static final int GAPS_MAX = 4;

	/** How many topics every interview needs there are, by their message keys' numbers. */
	static final int GENERAL = 6;

	private final JobFitService fits;

	private final MessageSource messages;

	/**
	 * @param job the job the prep is for, while the profile has it
	 * @param topics those the prep has
	 */
	List<TagSuggestion> of(long userId, Prep prep, @Nullable ApplicationDetails job, List<StudyTopic> topics) {
		Set<String> had = topics.stream().map(topic -> key(topic.title())).collect(Collectors.toCollection(HashSet::new));
		Map<String, TagSuggestion> found = new LinkedHashMap<>();
		String fromAssistant = message("interviewPrep.study.suggestion.assistant");
		prep.suggestions().forEach(suggestion -> add(found, had, suggestion, fromAssistant));
		List<FitRequirement> gaps = gaps(userId, job);
		gaps.forEach(gap -> add(found, had, gap.text(), message("interviewPrep.study.suggestion." + gap.match())));
		if (prep.kind() == PrepKind.HR) {
			general(found, had);
		}
		for (StudyCatalog technology : mentioned(prep, job, gaps)) {
			technology.getTopics().forEach(topic -> add(found, had, topic, technology.getTechnology()));
		}
		List<TagSuggestion> suggested = new ArrayList<>(found.values());
		if (prep.kind() == PrepKind.JOB) {
			Map<String, TagSuggestion> general = new LinkedHashMap<>();
			general(general, had);
			general.forEach((key, suggestion) -> {
				if (!found.containsKey(key)) {
					suggested.add(suggestion);
				}
			});
		}
		return interleaved(suggested).stream().limit(MAX).toList();
	}

	/**
	 * @return what the job's fit found missing from the CV or partly there, the must-haves first; short enough to be a
	 * topic's title
	 */
	private List<FitRequirement> gaps(long userId, @Nullable ApplicationDetails job) {
		if (job == null) {
			return List.of();
		}
		return this.fits.find(userId, job.id())
			.map(JobFit::requirements)
			.orElse(List.of())
			.stream()
			.filter(requirement -> requirement.match() != RequirementMatch.MET)
			.filter(requirement -> requirement.text().length() <= StudyTopic.TITLE_MAX_LENGTH)
			.sorted(Comparator.comparing((FitRequirement requirement) -> requirement.importance() != RequirementImportance.MUST))
			.limit(GAPS_MAX)
			.toList();
	}

	/**
	 * @return the technologies mentioned, those that say most what the prep is for first: its topic and title, then the
	 * job's title, its fit's gaps and its posting; each in the order the text mentions them
	 */
	private static List<StudyCatalog> mentioned(Prep prep, @Nullable ApplicationDetails job, List<FitRequirement> gaps) {
		List<String> texts = new ArrayList<>();
		texts.add(Objects.toString(prep.topic(), "") + " " + prep.title());
		if (job != null) {
			texts.add(job.title());
			texts.add(gaps.stream().map(FitRequirement::text).collect(Collectors.joining(" ")));
			texts.add(Objects.toString(job.description(), ""));
		}
		List<StudyCatalog> found = new ArrayList<>();
		for (String text : texts) {
			Arrays.stream(StudyCatalog.values())
				.filter(technology -> !found.contains(technology) && technology.mentionedAt(text) >= 0)
				.sorted(Comparator.comparingInt(technology -> technology.mentionedAt(text)))
				.forEach(found::add);
		}
		return found;
	}

	/**
	 * The catalog's topics, a few of each technology in turn: the first of each, then the second; the others where they
	 * were. So the first few suggestions shown cover every technology, not all of the first's.
	 */
	private static List<TagSuggestion> interleaved(List<TagSuggestion> suggestions) {
		Set<String> technologies = Arrays.stream(StudyCatalog.values())
			.map(StudyCatalog::getTechnology)
			.collect(Collectors.toSet());
		Map<String, List<TagSuggestion>> byTechnology = new LinkedHashMap<>();
		List<TagSuggestion> ordered = new ArrayList<>();
		int first = -1;
		for (TagSuggestion suggestion : suggestions) {
			String detail = suggestion.detail();
			if (detail != null && technologies.contains(detail)) {
				if (first < 0) {
					first = ordered.size();
				}
				byTechnology.computeIfAbsent(detail, technology -> new ArrayList<>()).add(suggestion);
			} else {
				ordered.add(suggestion);
			}
		}
		List<TagSuggestion> inTurn = new ArrayList<>();
		int most = byTechnology.values().stream().mapToInt(List::size).max().orElse(0);
		for (int at = 0; at < most; at++) {
			for (List<TagSuggestion> topics : byTechnology.values()) {
				if (at < topics.size()) {
					inTurn.add(topics.get(at));
				}
			}
		}
		ordered.addAll((first < 0) ? ordered.size() : first, inTurn);
		return ordered;
	}

	private void general(Map<String, TagSuggestion> found, Set<String> had) {
		for (int number = 1; number <= GENERAL; number++) {
			add(found, had, message("interviewPrep.study.general." + number), null);
		}
	}

	private static void add(Map<String, TagSuggestion> found, Set<String> had, String topic, @Nullable String detail) {
		String title = topic.strip();
		String key = key(title);
		if (!title.isEmpty() && !had.contains(key)) {
			found.putIfAbsent(key, new TagSuggestion(title, title, detail, null));
		}
	}

	/** What makes two topics the same, whatever the case and the spaces: as the prep module compares them. */
	private static String key(String title) {
		return title.strip().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
	}

	private String message(String code) {
		String text = this.messages.getMessage(code, null, code, LocaleContextHolder.getLocale());
		return (text == null) ? code : text;
	}

}
