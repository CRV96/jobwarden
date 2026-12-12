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
import com.jobwarden.prep.dto.Quiz;
import com.jobwarden.prep.dto.StudyTopic;
import com.jobwarden.prep.entity.PrepAnswerEntity;
import com.jobwarden.prep.entity.PrepAskEntity;
import com.jobwarden.prep.entity.PrepEntity;
import com.jobwarden.prep.entity.PrepFeedbackEntity;
import com.jobwarden.prep.entity.PrepQuestionEntity;
import com.jobwarden.prep.entity.PrepQuizEntity;
import com.jobwarden.prep.entity.PrepTopicEntity;
import com.jobwarden.prep.enums.AnswerAuthor;
import com.jobwarden.prep.enums.AskKind;
import com.jobwarden.prep.enums.PrepKind;
import com.jobwarden.prep.enums.QuestionStatus;
import com.jobwarden.prep.exception.PrepAnswerNotFoundException;
import com.jobwarden.prep.exception.PrepErrorCode;
import com.jobwarden.prep.exception.PrepNotFoundException;
import com.jobwarden.prep.exception.PrepQuestionNotFoundException;
import com.jobwarden.prep.exception.PrepQuizNotFoundException;
import com.jobwarden.prep.exception.PrepTopicNotFoundException;
import com.jobwarden.prep.mapper.PrepMapper;
import com.jobwarden.prep.repository.PrepAnswerRepository;
import com.jobwarden.prep.repository.PrepAskRepository;
import com.jobwarden.prep.repository.PrepFeedbackRepository;
import com.jobwarden.prep.repository.PrepQuestionRepository;
import com.jobwarden.prep.repository.PrepQuizAttemptRepository;
import com.jobwarden.prep.repository.PrepQuizRepository;
import com.jobwarden.prep.repository.PrepRepository;
import com.jobwarden.prep.repository.PrepTopicRepository;
import com.jobwarden.prep.service.PrepService;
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
class DefaultPrepService implements PrepService {

	/** The longest link a question keeps to where it was read. */
	private static final int SOURCE_URL_MAX_LENGTH = 2000;

	private static final Set<AskKind> REVIEWS = Set.of(AskKind.REVIEW, AskKind.COMPARE);

	private final PrepRepository preps;

	private final PrepQuestionRepository questions;

	private final PrepAnswerRepository answers;

	private final PrepFeedbackRepository feedback;

	private final PrepAskRepository asks;

	private final PrepTopicRepository topics;

	private final PrepQuizRepository quizzes;

	private final PrepQuizAttemptRepository attempts;

	@Override
	public List<PrepSummary> findAll(long userId) {
		List<PrepEntity> found = this.preps.findByUserId(userId);
		if (found.isEmpty()) {
			return List.of();
		}
		List<Long> ids = found.stream().map(PrepEntity::getId).toList();
		Map<Long, long[]> questionCounts = new HashMap<>();
		for (Object[] row : this.questions.countByPrep(ids)) {
			questionCounts.put((Long) row[0], new long[] { ((Number) row[1]).longValue(), ((Number) row[2]).longValue() });
		}
		Map<Long, Long> askCounts = new HashMap<>();
		for (Object[] row : this.asks.countByPrep(ids)) {
			askCounts.put((Long) row[0], ((Number) row[1]).longValue());
		}
		Map<Long, long[]> topicCounts = new HashMap<>();
		for (Object[] row : this.topics.countByPrep(ids)) {
			topicCounts.put((Long) row[0], new long[] { ((Number) row[1]).longValue(), ((Number) row[2]).longValue() });
		}
		Map<Long, long[]> quizCounts = new HashMap<>();
		for (Object[] row : this.quizzes.countByPrep(ids, Quiz.PASS_PERCENT)) {
			quizCounts.put(((Number) row[0]).longValue(),
					new long[] { ((Number) row[1]).longValue(), ((Number) row[2]).longValue() });
		}
		Comparator<PrepEntity> latestFirst = Comparator.comparing(PrepEntity::getUpdatedAt, Comparator.reverseOrder())
			.thenComparing(PrepEntity::getId, Comparator.reverseOrder());
		return found.stream().sorted(latestFirst).map(prep -> {
			long[] questionsReady = questionCounts.getOrDefault(prep.getId(), new long[] { 0, 0 });
			long[] topicsKnown = topicCounts.getOrDefault(prep.getId(), new long[] { 0, 0 });
			long[] quizzesPassed = quizCounts.getOrDefault(prep.getId(), new long[] { 0, 0 });
			return PrepMapper.toSummary(prep, new long[] { questionsReady[0], questionsReady[1],
					askCounts.getOrDefault(prep.getId(), 0L), topicsKnown[0], topicsKnown[1], quizzesPassed[0],
					quizzesPassed[1] });
		}).toList();
	}

	@Override
	public Prep find(long userId, long prepId) {
		return toPrep(ownedPrep(userId, prepId));
	}

	@Override
	public Optional<Prep> findForJob(long userId, long applicationId) {
		return this.preps.findFirstByUserIdAndApplicationIdOrderByIdDesc(userId, applicationId).map(this::toPrep);
	}

	@Override
	@Transactional
	public Prep create(long userId, NewPrep prep) {
		if (this.preps.countByUserId(userId) >= Prep.MAX_PREPS) {
			throw new BusinessRuleException(PrepErrorCode.TOO_MANY_PREPS, "The profile has as many preps as it keeps",
					String.valueOf(Prep.MAX_PREPS));
		}
		String topic = limited(text(prep.topic()), Prep.TOPIC_MAX_LENGTH);
		if (prep.kind() == PrepKind.TECHNICAL && topic == null) {
			throw new BusinessRuleException(PrepErrorCode.PREP_WITHOUT_TOPIC, "A technical prep has no topic");
		}
		if (prep.kind() == PrepKind.JOB && prep.applicationId() == null) {
			throw new BusinessRuleException(PrepErrorCode.PREP_WITHOUT_JOB, "A job's prep names no job");
		}
		PrepEntity entity = new PrepEntity(userId, prep.kind(), prep.applicationId());
		entity.change(title(prep.title()), topic);
		PrepEntity saved = this.preps.saveAndFlush(entity);
		List<PrepQuestionEntity> added = addNew(saved, prep.questions());
		log.info("Profile {} started prep {} ({}) with {} questions", userId, saved.getId(), prep.kind(), added.size());
		return toPrep(saved);
	}

	@Override
	@Transactional
	public Prep change(long userId, long prepId, PrepChange change) {
		PrepEntity prep = ownedPrep(userId, prepId);
		prep.change(title(change.title()), limited(text(change.topic()), Prep.TOPIC_MAX_LENGTH));
		log.info("Changed prep {} of profile {}", prepId, userId);
		return toPrep(prep);
	}

	@Override
	@Transactional
	public void delete(long userId, long prepId) {
		this.preps.findByIdAndUserId(prepId, userId).ifPresent(prep -> {
			this.preps.delete(prep);
			log.info("Deleted prep {} of profile {}", prepId, userId);
		});
	}

	@Override
	@Transactional
	public PrepQuestion addQuestion(long userId, long prepId, NewPrepQuestion question) {
		PrepEntity prep = ownedPrep(userId, prepId);
		if (this.questions.countByPrepId(prepId) >= Prep.MAX_QUESTIONS) {
			throw new BusinessRuleException(PrepErrorCode.TOO_MANY_QUESTIONS, "The prep has as many questions as it keeps",
					String.valueOf(Prep.MAX_QUESTIONS));
		}
		PrepQuestionEntity saved = this.questions.save(new PrepQuestionEntity(prepId, userId, tidied(question)));
		prep.touch();
		log.info("Added question {} to prep {} of profile {}", saved.getId(), prepId, userId);
		return PrepMapper.toQuestion(saved, List.of(), null);
	}

	@Override
	@Transactional
	public List<PrepQuestion> addQuestions(long userId, long prepId, List<NewPrepQuestion> written) {
		PrepEntity prep = ownedPrep(userId, prepId);
		List<PrepQuestionEntity> added = addNew(prep, written);
		this.asks.deleteAll(this.asks.findByPrepIdAndKind(prepId, AskKind.QUESTIONS));
		prep.touch();
		log.info("Added {} of the {} questions the assistant wrote to prep {} of profile {}", added.size(), written.size(),
				prepId, userId);
		return added.stream().map(question -> PrepMapper.toQuestion(question, List.of(), null)).toList();
	}

	/**
	 * The questions that are new to the prep, whatever their case, as many as it has room for; the blank ones left out.
	 */
	private List<PrepQuestionEntity> addNew(PrepEntity prep, List<NewPrepQuestion> written) {
		List<PrepQuestionEntity> kept = this.questions.findByPrepIdOrderByIdAsc(prep.getId());
		Set<String> texts = new HashSet<>(kept.stream().map(question -> key(question.getText())).toList());
		int room = Prep.MAX_QUESTIONS - kept.size();
		List<PrepQuestionEntity> added = new ArrayList<>();
		for (NewPrepQuestion question : written) {
			if (added.size() >= room) {
				break;
			}
			String text = text(question.text());
			if (text == null || !texts.add(key(text))) {
				continue;
			}
			added.add(this.questions.save(new PrepQuestionEntity(prep.getId(), prep.getUserId(), tidied(question))));
		}
		return added;
	}

	@Override
	public PrepQuestion findQuestion(long userId, long questionId) {
		return toQuestion(ownedQuestion(userId, questionId));
	}

	@Override
	public long prepOf(long userId, long questionId) {
		return ownedQuestion(userId, questionId).getPrepId();
	}

	@Override
	@Transactional
	public PrepQuestion changeStatus(long userId, long questionId, QuestionStatus status) {
		PrepQuestionEntity question = ownedQuestion(userId, questionId);
		question.changeStatus(status);
		touch(question);
		return toQuestion(question);
	}

	@Override
	@Transactional
	public void deleteQuestion(long userId, long questionId) {
		this.questions.findByIdAndUserId(questionId, userId).ifPresent(question -> {
			this.questions.delete(question);
			touch(question);
			log.info("Deleted question {} of prep {} of profile {}", questionId, question.getPrepId(), userId);
		});
	}

	@Override
	@Transactional
	public PrepAnswer saveAnswer(long userId, long questionId, long answerId, String text) {
		PrepQuestionEntity question = ownedQuestion(userId, questionId);
		String kept = answerText(text);
		PrepAnswerEntity answer;
		if (answerId == 0) {
			answer = new PrepAnswerEntity(questionId, userId, AnswerAuthor.MINE, null, kept);
			requireRoomForVersion(questionId);
		} else {
			answer = ownedAnswer(userId, questionId, answerId);
			if (answer.getAuthor() != AnswerAuthor.MINE) {
				throw new BusinessRuleException(PrepErrorCode.AI_ANSWER_READ_ONLY, "The assistant's versions stay as written");
			}
			answer.rewrite(kept);
		}
		PrepAnswerEntity saved = this.answers.saveAndFlush(answer);
		if (!kept.isBlank()) {
			question.drafted();
		}
		touch(question);
		log.debug("Saved answer {} of question {} of profile {}", saved.getId(), questionId, userId);
		return PrepMapper.toAnswer(saved);
	}

	@Override
	@Transactional
	public PrepAnswer addAnswer(long userId, long questionId, AnswerAuthor author, @Nullable String label, String text) {
		PrepQuestionEntity question = ownedQuestion(userId, questionId);
		PrepAnswerEntity saved = addVersion(question, author, label, text);
		log.info("Added answer {} to question {} of profile {}", saved.getId(), questionId, userId);
		return PrepMapper.toAnswer(saved);
	}

	@Override
	@Transactional
	public PrepAnswer addDraft(long userId, long questionId, @Nullable String label, String text, List<Long> storyIds) {
		PrepQuestionEntity question = ownedQuestion(userId, questionId);
		PrepAnswerEntity saved = addVersion(question, AnswerAuthor.AI, label, text);
		if (!storyIds.isEmpty()) {
			question.changeStories(storyIds.stream().distinct().toList());
		}
		this.asks.deleteAll(this.asks.findByQuestionIdAndKindIn(questionId, Set.of(AskKind.DRAFT)));
		log.info("Added the assistant's draft {} to question {} of profile {}", saved.getId(), questionId, userId);
		return PrepMapper.toAnswer(saved);
	}

	private PrepAnswerEntity addVersion(PrepQuestionEntity question, AnswerAuthor author, @Nullable String label,
			String text) {
		requireRoomForVersion(question.getId());
		String kept = answerText(text);
		PrepAnswerEntity saved = this.answers.saveAndFlush(new PrepAnswerEntity(question.getId(), question.getUserId(),
				author, limited(text(label), PrepAnswer.LABEL_MAX_LENGTH), kept));
		if (!kept.isBlank()) {
			question.drafted();
		}
		touch(question);
		return saved;
	}

	@Override
	@Transactional
	public void deleteAnswer(long userId, long answerId) {
		this.answers.findByIdAndUserId(answerId, userId).ifPresent(answer -> {
			this.answers.delete(answer);
			this.questions.findById(answer.getQuestionId()).ifPresent(this::touch);
			log.info("Deleted answer {} of question {} of profile {}", answerId, answer.getQuestionId(), userId);
		});
	}

	@Override
	@Transactional
	public PrepFeedback saveFeedback(long userId, long questionId, NewFeedback written) {
		PrepQuestionEntity question = ownedQuestion(userId, questionId);
		PrepAnswerEntity reviewed = (written.answerId() == null) ? null
				: ownedAnswer(userId, questionId, written.answerId());
		if (written.bestAnswerId() != null) {
			ownedAnswer(userId, questionId, written.bestAnswerId());
		}
		List<PrepAskEntity> answered = this.asks.findByQuestionIdAndKindIn(questionId, REVIEWS);
		String asked = answered.stream()
			.map(PrepAskEntity::getNote)
			.filter(Objects::nonNull)
			.distinct()
			.collect(Collectors.collectingAndThen(Collectors.joining("\n"), notes -> notes.isEmpty() ? null : notes));
		PrepFeedbackEntity entity = this.feedback.findByQuestionId(questionId)
			.orElseGet(() -> new PrepFeedbackEntity(questionId, userId));
		entity.replace(tidied(written), (reviewed == null) ? null : reviewed.getUpdatedAt(), asked);
		PrepFeedbackEntity saved = this.feedback.save(entity);
		this.asks.deleteAll(answered);
		touch(question);
		log.info("Saved the assistant's review of question {} of profile {}", questionId, userId);
		return PrepMapper.toFeedback(saved);
	}

	@Override
	@Transactional
	public void deleteFeedback(long userId, long questionId) {
		if (this.feedback.deleteOwned(userId, questionId) > 0) {
			log.info("Deleted the review of question {} of profile {}", questionId, userId);
		}
	}

	@Override
	@Transactional
	public PrepAsk ask(long userId, long prepId, NewPrepAsk ask) {
		PrepEntity prep = ownedPrep(userId, prepId);
		Long questionId = null;
		Long answerId = null;
		if (ask.kind().isAboutAQuestion()) {
			PrepQuestionEntity question = ownedQuestion(userId, Objects.requireNonNullElse(ask.questionId(), 0L));
			if (question.getPrepId() != prepId) {
				throw new PrepQuestionNotFoundException(question.getId());
			}
			questionId = question.getId();
			List<PrepAnswerEntity> versions = this.answers.findByQuestionIdOrderByIdAsc(questionId);
			if (ask.kind() == AskKind.REVIEW) {
				long reviewed = Objects.requireNonNullElse(ask.answerId(), 0L);
				if (reviewed == 0) {
					throw new BusinessRuleException(PrepErrorCode.NOTHING_TO_REVIEW, "No version to review");
				}
				PrepAnswerEntity answer = versions.stream()
					.filter(version -> version.getId() == reviewed)
					.findFirst()
					.orElseThrow(() -> new PrepAnswerNotFoundException(reviewed));
				if (answer.getText().isBlank()) {
					throw new BusinessRuleException(PrepErrorCode.NOTHING_TO_REVIEW, "The version is empty");
				}
				answerId = answer.getId();
			} else if (ask.kind() == AskKind.COMPARE
					&& versions.stream().filter(version -> !version.getText().isBlank()).count() < 2) {
				throw new BusinessRuleException(PrepErrorCode.NOTHING_TO_COMPARE, "Fewer than two versions to compare");
			}
		}
		Long quizId = (ask.kind() == AskKind.QUIZ) ? quizToGoOver(userId, prepId, ask.quizId()) : null;
		Long topicId = ask.kind().mayNameATopic() ? topicOf(userId, prepId, ask.topicId(), quizId) : null;
		if (ask.kind() == AskKind.QUIZ && this.quizzes.countByPrepId(prepId) >= Quiz.MAX_QUIZZES) {
			throw new BusinessRuleException(PrepErrorCode.TOO_MANY_QUIZZES, "The prep has as many quizzes as it keeps",
					String.valueOf(Quiz.MAX_QUIZZES));
		}
		if (ask.kind() == AskKind.STUDY && topicId == null
				&& this.topics.countByPrepId(prepId) >= StudyTopic.MAX_TOPICS) {
			throw new BusinessRuleException(PrepErrorCode.TOO_MANY_TOPICS, "The prep has as many topics as it keeps",
					String.valueOf(StudyTopic.MAX_TOPICS));
		}
		String note = limited(text(ask.note()), PrepAsk.NOTE_MAX_LENGTH);
		List<PrepAskEntity> waiting = this.asks.findByPrepIdOrderByIdAsc(prepId);
		Long sameQuestion = questionId;
		Long sameAnswer = answerId;
		Optional<PrepAskEntity> same = waiting.stream()
			.filter(waits -> waits.getKind() == ask.kind() && Objects.equals(waits.getQuestionId(), sameQuestion)
					&& Objects.equals(waits.getAnswerId(), sameAnswer) && Objects.equals(waits.getTopicId(), topicId)
					&& Objects.equals(waits.getQuizId(), quizId))
			.findFirst();
		PrepAskEntity entity;
		if (same.isPresent()) {
			entity = same.get();
		} else {
			if (waiting.size() >= Prep.MAX_ASKS) {
				throw new BusinessRuleException(PrepErrorCode.TOO_MANY_ASKS, "As many asks wait as a prep keeps",
						String.valueOf(Prep.MAX_ASKS));
			}
			entity = new PrepAskEntity(prepId, userId, ask.kind(), questionId, answerId, topicId, quizId);
		}
		String noted = entity.getNote();
		boolean forThePrep = questionId == null && topicId == null && quizId == null;
		if (same.isPresent() && forThePrep && note != null && noted != null) {
			// Asked for the whole prep again, about something else: Kafka, then Docker. It does both.
			if (!noted.contains(note)) {
				entity.changeNote(limited(noted + "; " + note, PrepAsk.NOTE_MAX_LENGTH));
			}
		} else if (note != null || same.isEmpty()) {
			entity.changeNote(note);
		}
		PrepAskEntity saved = this.asks.save(entity);
		prep.touch();
		log.info("Profile {} asked for {} on prep {} (ask {})", userId, ask.kind(), prepId, saved.getId());
		return PrepMapper.toAsk(saved);
	}

	/**
	 * @return the prep's quiz whose mistakes to go over, if the ask names one
	 * @throws BusinessRuleException unless the profile finished it, with something wrong
	 */
	private @Nullable Long quizToGoOver(long userId, long prepId, @Nullable Long quizId) {
		if (quizId == null) {
			return null;
		}
		PrepQuizEntity quiz = this.quizzes.findByIdAndUserId(quizId, userId)
			.filter(found -> found.getPrepId() == prepId)
			.orElseThrow(() -> new PrepQuizNotFoundException("quiz " + quizId));
		boolean missedSome = PrepMapper.toQuiz(quiz, this.attempts.findByQuizIdOrderByIdDesc(quiz.getId()))
			.last()
			.filter(attempt -> attempt.score() < attempt.total())
			.isPresent();
		if (!missedSome) {
			throw new BusinessRuleException(PrepErrorCode.NO_MISTAKES, "No mistakes to go over in quiz " + quizId);
		}
		return quiz.getId();
	}

	/**
	 * @return the prep's study topic the ask names; for a quiz on another's mistakes, that one's topic
	 */
	private @Nullable Long topicOf(long userId, long prepId, @Nullable Long topicId, @Nullable Long quizId) {
		if (topicId != null) {
			return this.topics.findByIdAndUserId(topicId, userId)
				.filter(topic -> topic.getPrepId() == prepId)
				.map(PrepTopicEntity::getId)
				.orElseThrow(() -> new PrepTopicNotFoundException(topicId));
		}
		return (quizId == null) ? null : this.quizzes.findById(quizId).map(PrepQuizEntity::getTopicId).orElse(null);
	}

	@Override
	@Transactional
	public void deleteAsk(long userId, long askId) {
		if (this.asks.deleteOwned(userId, askId) > 0) {
			log.info("Took back ask {} of profile {}", askId, userId);
		}
	}

	private Prep toPrep(PrepEntity prep) {
		List<PrepQuestionEntity> found = this.questions.findByPrepIdOrderByIdAsc(prep.getId());
		List<Long> ids = found.stream().map(PrepQuestionEntity::getId).toList();
		Map<Long, List<PrepAnswerEntity>> versions = ids.isEmpty() ? Map.of()
				: this.answers.findByQuestionIdInOrderByIdAsc(ids)
					.stream()
					.collect(Collectors.groupingBy(PrepAnswerEntity::getQuestionId));
		Map<Long, PrepFeedbackEntity> reviews = ids.isEmpty() ? Map.of()
				: this.feedback.findByQuestionIdIn(ids)
					.stream()
					.collect(Collectors.toMap(PrepFeedbackEntity::getQuestionId, review -> review));
		return PrepMapper.toPrep(prep, found, versions, reviews, this.asks.findByPrepIdOrderByIdAsc(prep.getId()));
	}

	private PrepQuestion toQuestion(PrepQuestionEntity question) {
		return PrepMapper.toQuestion(question, this.answers.findByQuestionIdOrderByIdAsc(question.getId()),
				this.feedback.findByQuestionId(question.getId()).orElse(null));
	}

	/** The question's prep was worked on now: the list of preps shows it first. */
	private void touch(PrepQuestionEntity question) {
		this.preps.findById(question.getPrepId()).ifPresent(PrepEntity::touch);
	}

	private PrepEntity ownedPrep(long userId, long prepId) {
		return this.preps.findByIdAndUserId(prepId, userId).orElseThrow(() -> new PrepNotFoundException(prepId));
	}

	private PrepQuestionEntity ownedQuestion(long userId, long questionId) {
		return this.questions.findByIdAndUserId(questionId, userId)
			.orElseThrow(() -> new PrepQuestionNotFoundException(questionId));
	}

	/**
	 * @throws PrepAnswerNotFoundException unless it's a version of that question
	 */
	private PrepAnswerEntity ownedAnswer(long userId, long questionId, long answerId) {
		return this.answers.findByIdAndUserId(answerId, userId)
			.filter(answer -> answer.getQuestionId() == questionId)
			.orElseThrow(() -> new PrepAnswerNotFoundException(answerId));
	}

	private void requireRoomForVersion(long questionId) {
		if (this.answers.countByQuestionId(questionId) >= PrepQuestion.MAX_VERSIONS) {
			throw new BusinessRuleException(PrepErrorCode.TOO_MANY_VERSIONS, "The answer has as many versions as it keeps",
					String.valueOf(PrepQuestion.MAX_VERSIONS));
		}
	}

	/**
	 * @throws BusinessRuleException without a title, or with one too long
	 */
	private static String title(String title) {
		String kept = text(title);
		if (kept == null) {
			throw new BusinessRuleException(PrepErrorCode.PREP_WITHOUT_TITLE, "The prep has no title");
		}
		return Objects.requireNonNull(limited(kept, Prep.TITLE_MAX_LENGTH));
	}

	/**
	 * An answer as typed, but its ends' blank lines and spaces.
	 *
	 * @throws BusinessRuleException when it's too long
	 */
	private static String answerText(String text) {
		return Objects.requireNonNull(limited(text.strip(), PrepAnswer.TEXT_MAX_LENGTH));
	}

	/**
	 * @throws BusinessRuleException without text, or with a part too long
	 */
	private static NewPrepQuestion tidied(NewPrepQuestion question) {
		String text = text(question.text());
		if (text == null) {
			throw new BusinessRuleException(PrepErrorCode.QUESTION_WITHOUT_TEXT, "The question has no text");
		}
		return NewPrepQuestion.builder()
			.category(question.category())
			.text(Objects.requireNonNull(limited(text, PrepQuestion.TEXT_MAX_LENGTH)))
			.lookingFor(limited(text(question.lookingFor()), PrepQuestion.LOOKING_FOR_MAX_LENGTH))
			.keyPoints(items(question.keyPoints(), PrepQuestion.KEY_POINTS_MAX, PrepQuestion.KEY_POINT_MAX_LENGTH))
			.source(question.source())
			.sourceUrl(link(limited(text(question.sourceUrl()), SOURCE_URL_MAX_LENGTH)))
			.build();
	}

	private static NewFeedback tidied(NewFeedback feedback) {
		return NewFeedback.builder()
			.answerId(feedback.answerId())
			.verdict(feedback.verdict())
			.works(items(feedback.works(), PrepFeedback.ITEMS_MAX, PrepFeedback.ITEM_MAX_LENGTH))
			.fixes(items(feedback.fixes(), PrepFeedback.ITEMS_MAX, PrepFeedback.ITEM_MAX_LENGTH))
			.risks(items(feedback.risks(), PrepFeedback.ITEMS_MAX, PrepFeedback.ITEM_MAX_LENGTH))
			.tighter(limited(text(feedback.tighter()), PrepAnswer.TEXT_MAX_LENGTH))
			.reply(limited(text(feedback.reply()), PrepFeedback.REPLY_MAX_LENGTH))
			.bestAnswerId(feedback.bestAnswerId())
			.bestWhy(limited(text(feedback.bestWhy()), PrepFeedback.ITEM_MAX_LENGTH))
			.build();
	}

}
