package com.jobwarden.prep.mapper;

import java.util.List;
import java.util.Map;

import com.jobwarden.prep.dto.Prep;
import com.jobwarden.prep.dto.PrepAnswer;
import com.jobwarden.prep.dto.PrepAsk;
import com.jobwarden.prep.dto.PrepFeedback;
import com.jobwarden.prep.dto.PrepQuestion;
import com.jobwarden.prep.dto.PrepSummary;
import com.jobwarden.prep.dto.Quiz;
import com.jobwarden.prep.dto.QuizAttempt;
import com.jobwarden.prep.dto.QuizQuestion;
import com.jobwarden.prep.dto.StudyTopic;
import com.jobwarden.prep.entity.PrepAnswerEntity;
import com.jobwarden.prep.entity.PrepAskEntity;
import com.jobwarden.prep.entity.PrepEntity;
import com.jobwarden.prep.entity.PrepFeedbackEntity;
import com.jobwarden.prep.entity.PrepQuestionEntity;
import com.jobwarden.prep.entity.PrepQuizAttemptEntity;
import com.jobwarden.prep.entity.PrepQuizEntity;
import com.jobwarden.prep.entity.PrepTopicEntity;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

/**
 * The prep module's entities as the records its service returns.
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class PrepMapper {

	/**
	 * @param answers each question's versions, by its id, in the order they were written
	 * @param feedback each question's review, by its id
	 */
	public static Prep toPrep(PrepEntity prep, List<PrepQuestionEntity> questions,
			Map<Long, List<PrepAnswerEntity>> answers, Map<Long, PrepFeedbackEntity> feedback, List<PrepAskEntity> asks) {
		return Prep.builder()
			.id(prep.getId())
			.title(prep.getTitle())
			.kind(prep.getKind())
			.topic(prep.getTopic())
			.applicationId(prep.getApplicationId())
			.questions(questions.stream()
				.map(question -> toQuestion(question, answers.getOrDefault(question.getId(), List.of()),
						feedback.get(question.getId())))
				.toList())
			.asks(asks.stream().map(PrepMapper::toAsk).toList())
			.suggestions(prep.getStudySuggestions())
			.updatedAt(prep.getUpdatedAt())
			.build();
	}

	/**
	 * @param counts how many questions it has, how many are ready, how many asks wait, how many study topics it has, how
	 * many the profile knows, how many quizzes it has, how many of them it passed
	 */
	public static PrepSummary toSummary(PrepEntity prep, long[] counts) {
		return PrepSummary.builder()
			.id(prep.getId())
			.title(prep.getTitle())
			.kind(prep.getKind())
			.topic(prep.getTopic())
			.applicationId(prep.getApplicationId())
			.questions(counts[0])
			.ready(counts[1])
			.asks(counts[2])
			.topics(counts[3])
			.known(counts[4])
			.quizzes(counts[5])
			.passed(counts[6])
			.updatedAt(prep.getUpdatedAt())
			.build();
	}

	public static PrepQuestion toQuestion(PrepQuestionEntity question, List<PrepAnswerEntity> answers,
			@Nullable PrepFeedbackEntity feedback) {
		return PrepQuestion.builder()
			.id(question.getId())
			.category(question.getCategory())
			.text(question.getText())
			.lookingFor(question.getLookingFor())
			.keyPoints(question.getKeyPoints())
			.source(question.getSource())
			.sourceUrl(question.getSourceUrl())
			.status(question.getStatus())
			.storyIds(question.getStoryIds())
			.answers(answers.stream().map(PrepMapper::toAnswer).toList())
			.feedback((feedback == null) ? null : toFeedback(feedback))
			.build();
	}

	public static PrepAnswer toAnswer(PrepAnswerEntity answer) {
		return PrepAnswer.builder()
			.id(answer.getId())
			.author(answer.getAuthor())
			.label(answer.getLabel())
			.text(answer.getText())
			.updatedAt(answer.getUpdatedAt())
			.build();
	}

	public static PrepFeedback toFeedback(PrepFeedbackEntity feedback) {
		return PrepFeedback.builder()
			.answerId(feedback.getAnswerId())
			.answerUpdatedAt(feedback.getAnswerUpdatedAt())
			.verdict(feedback.getVerdict())
			.works(feedback.getWorks())
			.fixes(feedback.getFixes())
			.risks(feedback.getRisks())
			.tighter(feedback.getTighter())
			.asked(feedback.getAsked())
			.reply(feedback.getReply())
			.bestAnswerId(feedback.getBestAnswerId())
			.bestWhy(feedback.getBestWhy())
			.createdAt(feedback.getCreatedAt())
			.build();
	}

	public static PrepAsk toAsk(PrepAskEntity ask) {
		return PrepAsk.builder()
			.id(ask.getId())
			.kind(ask.getKind())
			.questionId(ask.getQuestionId())
			.answerId(ask.getAnswerId())
			.topicId(ask.getTopicId())
			.quizId(ask.getQuizId())
			.note(ask.getNote())
			.createdAt(ask.getCreatedAt())
			.build();
	}

	public static StudyTopic toTopic(PrepTopicEntity topic) {
		return StudyTopic.builder()
			.id(topic.getId())
			.title(topic.getTitle())
			.priority(topic.getPriority())
			.why(topic.getWhy())
			.notes(topic.getNotes())
			.keyPoints(topic.getKeyPoints())
			.resources(PrepJson.resources(topic.getResources()))
			.status(topic.getStatus())
			.updatedAt(topic.getUpdatedAt())
			.build();
	}

	/**
	 * @param attempts each time it was taken, the latest first
	 */
	public static Quiz toQuiz(PrepQuizEntity quiz, List<PrepQuizAttemptEntity> attempts) {
		List<QuizQuestion> questions = PrepJson.questions(quiz.getQuestions());
		return Quiz.builder()
			.id(quiz.getId())
			.topicId(quiz.getTopicId())
			.title(quiz.getTitle())
			.questions(questions)
			.attempts(attempts.stream().map(attempt -> toAttempt(attempt, questions.size())).toList())
			.createdAt(quiz.getCreatedAt())
			.build();
	}

	/**
	 * @param total how many questions its quiz has
	 */
	public static QuizAttempt toAttempt(PrepQuizAttemptEntity attempt, int total) {
		return QuizAttempt.builder()
			.id(attempt.getId())
			.quizId(attempt.getQuizId())
			.answers(PrepJson.answers(attempt.getAnswers()))
			.score(attempt.getScore())
			.total(total)
			.finishedAt(attempt.getFinishedAt())
			.createdAt(attempt.getCreatedAt())
			.build();
	}

}
