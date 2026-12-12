package com.jobwarden.prep.service.impl;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.jobwarden.common.exception.BusinessRuleException;
import com.jobwarden.prep.dto.NewQuiz;
import com.jobwarden.prep.dto.NewStudyTopic;
import com.jobwarden.prep.dto.Prep;
import com.jobwarden.prep.dto.Quiz;
import com.jobwarden.prep.dto.QuizAttempt;
import com.jobwarden.prep.dto.QuizQuestion;
import com.jobwarden.prep.dto.StudyResource;
import com.jobwarden.prep.dto.StudyTopic;
import com.jobwarden.prep.entity.PrepAskEntity;
import com.jobwarden.prep.entity.PrepEntity;
import com.jobwarden.prep.entity.PrepQuizAttemptEntity;
import com.jobwarden.prep.entity.PrepQuizEntity;
import com.jobwarden.prep.entity.PrepTopicEntity;
import com.jobwarden.prep.enums.AskKind;
import com.jobwarden.prep.enums.TopicPriority;
import com.jobwarden.prep.enums.TopicStatus;
import com.jobwarden.prep.exception.PrepErrorCode;
import com.jobwarden.prep.exception.PrepNotFoundException;
import com.jobwarden.prep.exception.PrepQuizNotFoundException;
import com.jobwarden.prep.exception.PrepTopicNotFoundException;
import com.jobwarden.prep.mapper.PrepJson;
import com.jobwarden.prep.mapper.PrepMapper;
import com.jobwarden.prep.repository.PrepAskRepository;
import com.jobwarden.prep.repository.PrepQuizAttemptRepository;
import com.jobwarden.prep.repository.PrepQuizRepository;
import com.jobwarden.prep.repository.PrepRepository;
import com.jobwarden.prep.repository.PrepTopicRepository;
import com.jobwarden.prep.service.PrepStudyService;
import lombok.CustomLog;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static com.jobwarden.prep.service.impl.PrepTexts.items;
import static com.jobwarden.prep.service.impl.PrepTexts.key;
import static com.jobwarden.prep.service.impl.PrepTexts.limited;
import static com.jobwarden.prep.service.impl.PrepTexts.link;
import static com.jobwarden.prep.service.impl.PrepTexts.text;

@Service
@Transactional(readOnly = true)
@CustomLog
@RequiredArgsConstructor
class DefaultPrepStudyService implements PrepStudyService {

	/** A quiz without a title is called after its first question, this long at most. */
	private static final int TITLE_FROM_QUESTION_LENGTH = 80;

	private static final Comparator<PrepTopicEntity> MOST_NEEDED_FIRST = Comparator
		.comparing(PrepTopicEntity::getPriority)
		.thenComparingLong(PrepTopicEntity::getId);

	private final PrepRepository preps;

	private final PrepTopicRepository topics;

	private final PrepQuizRepository quizzes;

	private final PrepQuizAttemptRepository attempts;

	private final PrepAskRepository asks;

	@Override
	public List<StudyTopic> findTopics(long userId, long prepId) {
		ownedPrep(userId, prepId);
		return this.topics.findByPrepIdOrderByIdAsc(prepId)
			.stream()
			.sorted(MOST_NEEDED_FIRST)
			.map(PrepMapper::toTopic)
			.toList();
	}

	@Override
	public StudyTopic findTopic(long userId, long topicId) {
		return PrepMapper.toTopic(ownedTopic(userId, topicId));
	}

	@Override
	public long prepOfTopic(long userId, long topicId) {
		return ownedTopic(userId, topicId).getPrepId();
	}

	@Override
	@Transactional
	public List<StudyTopic> addTopics(long userId, long prepId, List<String> titles) {
		PrepEntity prep = ownedPrep(userId, prepId);
		List<String> wanted = items(titles, titles.size(), StudyTopic.TITLE_MAX_LENGTH);
		if (wanted.isEmpty()) {
			throw new BusinessRuleException(PrepErrorCode.TOPIC_WITHOUT_TITLE, "The topic has no title");
		}
		List<PrepTopicEntity> kept = this.topics.findByPrepIdOrderByIdAsc(prepId);
		Map<String, PrepTopicEntity> byTitle = new HashMap<>();
		kept.forEach(topic -> byTitle.putIfAbsent(key(topic.getTitle()), topic));
		long adding = wanted.stream().filter(title -> !byTitle.containsKey(key(title))).count();
		if (kept.size() + adding > StudyTopic.MAX_TOPICS) {
			throw new BusinessRuleException(PrepErrorCode.TOO_MANY_TOPICS, "The prep has as many topics as it keeps",
					String.valueOf(StudyTopic.MAX_TOPICS));
		}
		List<StudyTopic> added = new ArrayList<>();
		for (String title : wanted) {
			PrepTopicEntity topic = byTitle.get(key(title));
			added.add(PrepMapper.toTopic((topic != null) ? topic
					: this.topics.save(new PrepTopicEntity(prepId, userId, title))));
		}
		prep.touch();
		log.info("Added {} study topics to prep {} of profile {}", adding, prepId, userId);
		return added;
	}

	@Override
	@Transactional
	public void saveSuggestions(long userId, long prepId, List<String> suggestions) {
		PrepEntity prep = ownedPrep(userId, prepId);
		List<String> kept = items(suggestions, Prep.MAX_SUGGESTIONS, Prep.SUGGESTION_MAX_LENGTH);
		prep.suggest(kept);
		log.info("Kept {} suggestions of what to learn for prep {} of profile {}", kept.size(), prepId, userId);
	}

	@Override
	@Transactional
	public List<StudyTopic> saveTopics(long userId, long prepId, List<NewStudyTopic> written) {
		PrepEntity prep = ownedPrep(userId, prepId);
		List<PrepTopicEntity> kept = this.topics.findByPrepIdOrderByIdAsc(prepId);
		Map<Long, PrepTopicEntity> byId = kept.stream()
			.collect(Collectors.toMap(PrepTopicEntity::getId, topic -> topic));
		Map<String, PrepTopicEntity> byTitle = new HashMap<>();
		kept.forEach(topic -> byTitle.putIfAbsent(key(topic.getTitle()), topic));
		int room = StudyTopic.MAX_TOPICS - kept.size();
		List<PrepTopicEntity> saved = new ArrayList<>();
		Set<Long> filledIn = new HashSet<>();
		boolean planned = false;
		for (NewStudyTopic topic : written) {
			String title = limited(text(topic.title()), StudyTopic.TITLE_MAX_LENGTH);
			if (title == null) {
				continue;
			}
			Long id = topic.id();
			PrepTopicEntity entity = (id == null) ? null : byId.get(id);
			if (entity == null) {
				entity = byTitle.get(key(title));
			}
			if (entity == null) {
				if (room <= 0) {
					continue;
				}
				room--;
				entity = new PrepTopicEntity(prepId, userId, title);
				byTitle.put(key(title), entity);
			}
			if (topic.id() == null) {
				planned = true;
			}
			entity.fill(title, Objects.requireNonNullElse(topic.priority(), TopicPriority.SHOULD),
					limited(text(topic.why()), StudyTopic.WHY_MAX_LENGTH),
					limited(text(topic.notes()), StudyTopic.NOTES_MAX_LENGTH),
					items(topic.keyPoints(), StudyTopic.KEY_POINTS_MAX, StudyTopic.KEY_POINT_MAX_LENGTH),
					PrepJson.write(resources(topic.resources())));
			PrepTopicEntity done = this.topics.save(entity);
			filledIn.add(done.getId());
			saved.add(done);
		}
		boolean plan = planned;
		this.asks.deleteAll(this.asks.findByPrepIdAndKindOrderByIdAsc(prepId, AskKind.STUDY)
			.stream()
			.filter(ask -> (ask.getTopicId() == null) ? plan : filledIn.contains(ask.getTopicId()))
			.toList());
		prep.touch();
		log.info("Kept {} of the {} study topics the assistant wrote for prep {} of profile {}", saved.size(),
				written.size(), prepId, userId);
		return saved.stream().map(PrepMapper::toTopic).toList();
	}

	@Override
	@Transactional
	public StudyTopic changeStatus(long userId, long topicId, TopicStatus status) {
		PrepTopicEntity topic = ownedTopic(userId, topicId);
		topic.changeStatus(status);
		touch(topic.getPrepId());
		return PrepMapper.toTopic(topic);
	}

	@Override
	@Transactional
	public void deleteTopic(long userId, long topicId) {
		this.topics.findByIdAndUserId(topicId, userId).ifPresent(topic -> {
			this.topics.delete(topic);
			touch(topic.getPrepId());
			log.info("Deleted study topic {} of prep {} of profile {}", topicId, topic.getPrepId(), userId);
		});
	}

	@Override
	public List<Quiz> findQuizzes(long userId, long prepId) {
		ownedPrep(userId, prepId);
		List<PrepQuizEntity> found = this.quizzes.findByPrepIdOrderByIdDesc(prepId);
		if (found.isEmpty()) {
			return List.of();
		}
		Map<Long, List<PrepQuizAttemptEntity>> taken = this.attempts
			.findByQuizIdInOrderByIdDesc(found.stream().map(PrepQuizEntity::getId).toList())
			.stream()
			.collect(Collectors.groupingBy(PrepQuizAttemptEntity::getQuizId));
		return found.stream()
			.map(quiz -> PrepMapper.toQuiz(quiz, taken.getOrDefault(quiz.getId(), List.of())))
			.toList();
	}

	@Override
	public Quiz findQuiz(long userId, long quizId) {
		PrepQuizEntity quiz = ownedQuiz(userId, quizId);
		return PrepMapper.toQuiz(quiz, this.attempts.findByQuizIdOrderByIdDesc(quizId));
	}

	@Override
	public long prepOfQuiz(long userId, long quizId) {
		return ownedQuiz(userId, quizId).getPrepId();
	}

	@Override
	@Transactional
	public Quiz addQuiz(long userId, long prepId, NewQuiz quiz) {
		PrepEntity prep = ownedPrep(userId, prepId);
		if (this.quizzes.countByPrepId(prepId) >= Quiz.MAX_QUIZZES) {
			throw new BusinessRuleException(PrepErrorCode.TOO_MANY_QUIZZES, "The prep has as many quizzes as it keeps",
					String.valueOf(Quiz.MAX_QUIZZES));
		}
		Long topicId = quiz.topicId();
		PrepTopicEntity topic = (topicId == null) ? null
				: this.topics.findByIdAndUserId(topicId, userId)
					.filter(found -> found.getPrepId() == prepId)
					.orElseThrow(() -> new PrepTopicNotFoundException(topicId));
		List<QuizQuestion> questions = quiz.questions()
			.stream()
			.map(DefaultPrepStudyService::tidied)
			.flatMap(Optional::stream)
			.limit(Quiz.MAX_QUESTIONS)
			.toList();
		if (questions.isEmpty()) {
			throw new BusinessRuleException(PrepErrorCode.QUIZ_WITHOUT_QUESTIONS, "The quiz has no question to ask");
		}
		String title = Optional.ofNullable(limited(text(quiz.title()), Quiz.TITLE_MAX_LENGTH))
			.or(() -> Optional.ofNullable(topic).map(PrepTopicEntity::getTitle))
			.orElseGet(() -> shortened(questions.getFirst().text(), TITLE_FROM_QUESTION_LENGTH));
		PrepQuizEntity saved = this.quizzes.save(new PrepQuizEntity(prepId, userId,
				(topic == null) ? null : topic.getId(), title, PrepJson.write(questions)));
		List<PrepAskEntity> waiting = this.asks.findByPrepIdAndKindOrderByIdAsc(prepId, AskKind.QUIZ);
		waiting.stream()
			.filter(ask -> Objects.equals(ask.getTopicId(), saved.getTopicId())
					&& Objects.equals(ask.getQuizId(), quiz.fromQuizId()))
			.findFirst()
			.or(() -> waiting.stream().findFirst())
			.ifPresent(this.asks::delete);
		prep.touch();
		log.info("Added the assistant's quiz {} of {} questions to prep {} of profile {}", saved.getId(),
				questions.size(), prepId, userId);
		return PrepMapper.toQuiz(saved, List.of());
	}

	@Override
	@Transactional
	public void deleteQuiz(long userId, long quizId) {
		this.quizzes.findByIdAndUserId(quizId, userId).ifPresent(quiz -> {
			this.quizzes.delete(quiz);
			log.info("Deleted quiz {} of prep {} of profile {}", quizId, quiz.getPrepId(), userId);
		});
	}

	@Override
	@Transactional
	public QuizAttempt start(long userId, long quizId) {
		Quiz quiz = findQuiz(userId, quizId);
		return quiz.unfinished().orElseGet(() -> {
			PrepQuizAttemptEntity saved = this.attempts.save(new PrepQuizAttemptEntity(quizId, userId));
			log.info("Profile {} started quiz {} (attempt {})", userId, quizId, saved.getId());
			return PrepMapper.toAttempt(saved, quiz.questions().size());
		});
	}

	@Override
	public QuizAttempt findAttempt(long userId, long attemptId) {
		PrepQuizAttemptEntity attempt = ownedAttempt(userId, attemptId);
		return PrepMapper.toAttempt(attempt, questionsOf(attempt).size());
	}

	@Override
	@Transactional
	public QuizAttempt answer(long userId, long attemptId, int index, List<Integer> chosen) {
		PrepQuizAttemptEntity attempt = ownedAttempt(userId, attemptId);
		List<QuizQuestion> questions = questionsOf(attempt);
		List<@Nullable List<Integer>> answers = new ArrayList<>(PrepJson.answers(attempt.getAnswers()));
		if (index < 0 || index >= questions.size()) {
			throw new PrepQuizNotFoundException("question " + index + " in attempt " + attemptId);
		}
		List<Integer> options = chosen.stream()
			.filter(option -> option >= 0 && option < questions.get(index).options().size())
			.distinct()
			.sorted()
			.toList();
		boolean answered = index < answers.size() && answers.get(index) != null;
		if (answered || options.isEmpty()) {
			return PrepMapper.toAttempt(attempt, questions.size());
		}
		while (answers.size() < questions.size()) {
			answers.add(null);
		}
		answers.set(index, options);
		int score = 0;
		for (int at = 0; at < questions.size(); at++) {
			if (questions.get(at).isRight(answers.get(at))) {
				score++;
			}
		}
		boolean finished = answers.stream().allMatch(Objects::nonNull);
		attempt.answered(PrepJson.write(answers), score, finished);
		PrepQuizAttemptEntity saved = this.attempts.save(attempt);
		if (finished) {
			log.info("Profile {} finished quiz {}: {} of {} right", userId, attempt.getQuizId(), score,
					questions.size());
		}
		return PrepMapper.toAttempt(saved, questions.size());
	}

	/**
	 * @return the question, if it makes sense: a text, two to six options with something in each, and right ones among
	 * them, each once
	 */
	private static Optional<QuizQuestion> tidied(QuizQuestion question) {
		String text = text(question.text());
		List<String> options = new ArrayList<>();
		for (String option : question.options()) {
			String kept = text(option);
			if (kept == null) {
				return Optional.empty();
			}
			options.add(kept);
		}
		List<Integer> correct = question.correct()
			.stream()
			.filter(Objects::nonNull)
			.filter(option -> option >= 0 && option < options.size())
			.distinct()
			.sorted()
			.toList();
		if (text == null || options.size() < QuizQuestion.MIN_OPTIONS || options.size() > QuizQuestion.MAX_OPTIONS
				|| correct.isEmpty() || correct.size() == options.size()) {
			return Optional.empty();
		}
		return Optional.of(QuizQuestion.builder()
			.text(Objects.requireNonNull(limited(text, QuizQuestion.TEXT_MAX_LENGTH)))
			.options(options.stream()
				.map(option -> Objects.requireNonNull(limited(option, QuizQuestion.OPTION_MAX_LENGTH)))
				.toList())
			.correct(correct)
			.explanation(limited(text(question.explanation()), QuizQuestion.EXPLANATION_MAX_LENGTH))
			.build());
	}

	/**
	 * @return the resources that are web pages, with a title, each once (by link), at most {@link StudyTopic#RESOURCES_MAX}
	 */
	private static List<StudyResource> resources(List<StudyResource> written) {
		Set<String> links = new HashSet<>();
		List<StudyResource> kept = new ArrayList<>();
		for (StudyResource resource : written) {
			String url = link(text(resource.url()));
			String title = text(resource.title());
			if (url == null || title == null || url.length() > StudyResource.URL_MAX_LENGTH || !links.add(url)) {
				continue;
			}
			kept.add(StudyResource.builder()
				.kind(resource.kind())
				.title(Objects.requireNonNull(limited(title, StudyResource.TITLE_MAX_LENGTH)))
				.url(url)
				.provider(limited(text(resource.provider()), StudyResource.PROVIDER_MAX_LENGTH))
				.free(resource.free())
				.note(limited(text(resource.note()), StudyResource.NOTE_MAX_LENGTH))
				.build());
			if (kept.size() == StudyTopic.RESOURCES_MAX) {
				break;
			}
		}
		return kept;
	}

	private static String shortened(String text, int maxLength) {
		return (text.length() <= maxLength) ? text : text.substring(0, maxLength - 1).strip() + "…";
	}

	private List<QuizQuestion> questionsOf(PrepQuizAttemptEntity attempt) {
		return this.quizzes.findById(attempt.getQuizId())
			.map(quiz -> PrepJson.questions(quiz.getQuestions()))
			.orElseThrow(() -> new PrepQuizNotFoundException("quiz " + attempt.getQuizId()));
	}

	/** The prep was worked on now: the list of preps shows it first. */
	private void touch(long prepId) {
		this.preps.findById(prepId).ifPresent(PrepEntity::touch);
	}

	private PrepEntity ownedPrep(long userId, long prepId) {
		return this.preps.findByIdAndUserId(prepId, userId).orElseThrow(() -> new PrepNotFoundException(prepId));
	}

	private PrepTopicEntity ownedTopic(long userId, long topicId) {
		return this.topics.findByIdAndUserId(topicId, userId).orElseThrow(() -> new PrepTopicNotFoundException(topicId));
	}

	private PrepQuizEntity ownedQuiz(long userId, long quizId) {
		return this.quizzes.findByIdAndUserId(quizId, userId)
			.orElseThrow(() -> new PrepQuizNotFoundException("quiz " + quizId));
	}

	private PrepQuizAttemptEntity ownedAttempt(long userId, long attemptId) {
		return this.attempts.findByIdAndUserId(attemptId, userId)
			.orElseThrow(() -> new PrepQuizNotFoundException("attempt " + attemptId));
	}

}
