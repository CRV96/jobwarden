package com.jobwarden.prep.service;

import java.util.List;

import com.jobwarden.prep.dto.NewQuiz;
import com.jobwarden.prep.dto.NewStudyTopic;
import com.jobwarden.prep.dto.Quiz;
import com.jobwarden.prep.dto.QuizAttempt;
import com.jobwarden.prep.dto.StudyTopic;
import com.jobwarden.prep.enums.TopicStatus;

/**
 * What the profile studies for a prep, and the quizzes it takes on it. The AI assistant writes the topics' notes and
 * where to learn them, and the quizzes; the profile says how far along it is with each topic, and takes the quizzes in
 * the page, as often as it likes. Asking the assistant for either goes through {@link PrepService#ask}. Every method
 * takes the owning user's id, and finds nothing of another profile.
 *
 * @see com.jobwarden.prep.exception.PrepErrorCode for what it refuses
 */
public interface PrepStudyService {

	/**
	 * @return the prep's study topics, those that matter most first, then in the order they were added
	 * @throws com.jobwarden.prep.exception.PrepNotFoundException if the profile has no such prep
	 */
	List<StudyTopic> findTopics(long userId, long prepId);

	/**
	 * @throws com.jobwarden.prep.exception.PrepTopicNotFoundException if the profile has no such topic
	 */
	StudyTopic findTopic(long userId, long topicId);

	/**
	 * @return the prep the topic is in
	 * @throws com.jobwarden.prep.exception.PrepTopicNotFoundException if the profile has no such topic
	 */
	long prepOfTopic(long userId, long topicId);

	/**
	 * Adds topics the profile wants to study, by their titles: the AI assistant can write the rest. A title the prep has
	 * already, whatever the case, isn't added again.
	 *
	 * @return the topics of the titles, in their order: those added, and those the prep had
	 * @throws com.jobwarden.common.exception.BusinessRuleException without a title, or when they'd make more than
	 * {@link StudyTopic#MAX_TOPICS}
	 */
	List<StudyTopic> addTopics(long userId, long prepId, List<String> titles);

	/**
	 * Keeps what else the AI assistant suggests learning for the prep, in place of what it suggested before: each once,
	 * at most {@link com.jobwarden.prep.dto.Prep#MAX_SUGGESTIONS}.
	 *
	 * @throws com.jobwarden.common.exception.BusinessRuleException when one is longer than
	 * {@link com.jobwarden.prep.dto.Prep#SUGGESTION_MAX_LENGTH}
	 */
	void saveSuggestions(long userId, long prepId, List<String> suggestions);

	/**
	 * Keeps the topics the AI assistant wrote: each fills in the topic it names, or the one with the same title (whatever
	 * the case), else it's added, while there's room; the profile's progress with a topic stays. Resources that aren't web
	 * pages are left out. The prep's asks for these topics' notes are done, and its asks for a study plan when it wrote
	 * new ones.
	 *
	 * @return the topics kept
	 */
	List<StudyTopic> saveTopics(long userId, long prepId, List<NewStudyTopic> topics);

	StudyTopic changeStatus(long userId, long topicId, TopicStatus status);

	/**
	 * Deletes the topic, and what's asked about it; its quizzes stay, on no topic.
	 */
	void deleteTopic(long userId, long topicId);

	/**
	 * @return the prep's quizzes, the latest first, each with every time it was taken
	 * @throws com.jobwarden.prep.exception.PrepNotFoundException if the profile has no such prep
	 */
	List<Quiz> findQuizzes(long userId, long prepId);

	/**
	 * @throws com.jobwarden.prep.exception.PrepQuizNotFoundException if the profile has no such quiz
	 */
	Quiz findQuiz(long userId, long quizId);

	/**
	 * @return the prep the quiz is in
	 * @throws com.jobwarden.prep.exception.PrepQuizNotFoundException if the profile has no such quiz
	 */
	long prepOfQuiz(long userId, long quizId);

	/**
	 * Keeps a quiz the AI assistant wrote, with the questions that make sense: a text, two to six options, and right
	 * ones among them. The prep's ask for it is done: the one for the same topic and mistakes, else the oldest.
	 *
	 * @throws com.jobwarden.common.exception.BusinessRuleException with no such question, past {@link Quiz#MAX_QUIZZES},
	 * or a text too long
	 * @throws com.jobwarden.prep.exception.PrepTopicNotFoundException if it names a topic the prep hasn't
	 */
	Quiz addQuiz(long userId, long prepId, NewQuiz quiz);

	void deleteQuiz(long userId, long quizId);

	/**
	 * Takes the quiz: the attempt the profile is in the middle of, else a new one.
	 */
	QuizAttempt start(long userId, long quizId);

	/**
	 * @throws com.jobwarden.prep.exception.PrepQuizNotFoundException if the profile has no such attempt
	 */
	QuizAttempt findAttempt(long userId, long attemptId);

	/**
	 * Answers a question of the quiz: the options chosen, by their index from 0. A question answered stays as it was
	 * answered; nothing chosen answers nothing. The last question answered finishes the attempt.
	 *
	 * @param index the question's, from 0
	 */
	QuizAttempt answer(long userId, long attemptId, int index, List<Integer> chosen);

}
