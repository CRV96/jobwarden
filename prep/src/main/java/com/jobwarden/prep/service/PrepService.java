package com.jobwarden.prep.service;

import java.util.List;
import java.util.Optional;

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
import com.jobwarden.prep.enums.QuestionStatus;
import org.jspecify.annotations.Nullable;

/**
 * The profile's interview preps: the questions it prepares for, its answers in versions, the AI assistant's drafts and
 * reviews, and what it asked the assistant for, which waits on the prep until a request does it. The profile writes
 * and changes its own versions; the assistant's stay as it wrote them. Every method takes the owning user's id, and
 * finds nothing of another profile.
 *
 * @see com.jobwarden.prep.exception.PrepErrorCode for what it refuses
 */
public interface PrepService {

	/**
	 * @return the profile's preps: those with an interview today or later first, the soonest first; then the others,
	 * those worked on last first
	 */
	List<PrepSummary> findAll(long userId);

	/**
	 * @throws com.jobwarden.prep.exception.PrepNotFoundException if the profile has no such prep
	 */
	Prep find(long userId, long prepId);

	/**
	 * @return the latest prep for the job, if the profile started one
	 */
	Optional<Prep> findForJob(long userId, long applicationId);

	/**
	 * Starts a prep, with the questions given (blank and repeated ones left out).
	 *
	 * @throws com.jobwarden.common.exception.BusinessRuleException without a title, a technical prep without a topic, a
	 * job's prep without its job, or past {@link Prep#MAX_PREPS}
	 */
	Prep create(long userId, NewPrep prep);

	/**
	 * @throws com.jobwarden.prep.exception.PrepNotFoundException if the profile has no such prep
	 * @throws com.jobwarden.common.exception.BusinessRuleException without a title
	 */
	Prep change(long userId, long prepId, PrepChange change);

	/**
	 * Deletes the prep, with its questions, their versions and reviews, and its asks.
	 */
	void delete(long userId, long prepId);

	/**
	 * Adds a question the profile wrote.
	 *
	 * @throws com.jobwarden.common.exception.BusinessRuleException without text, or past {@link Prep#MAX_QUESTIONS}
	 */
	PrepQuestion addQuestion(long userId, long prepId, NewPrepQuestion question);

	/**
	 * Adds the questions the AI assistant wrote, leaving out those the prep has (whatever the case) and those over
	 * {@link Prep#MAX_QUESTIONS}; the prep's asks for questions are done.
	 *
	 * @return the questions added
	 */
	List<PrepQuestion> addQuestions(long userId, long prepId, List<NewPrepQuestion> questions);

	/**
	 * @throws com.jobwarden.prep.exception.PrepQuestionNotFoundException if the profile has no such question
	 */
	PrepQuestion findQuestion(long userId, long questionId);

	/**
	 * @return the prep the question is in
	 * @throws com.jobwarden.prep.exception.PrepQuestionNotFoundException if the profile has no such question
	 */
	long prepOf(long userId, long questionId);

	PrepQuestion changeStatus(long userId, long questionId, QuestionStatus status);

	void deleteQuestion(long userId, long questionId);

	/**
	 * Keeps the text of one of the profile's own versions, or of a new one when {@code answerId} is {@code 0}. Text
	 * written makes a question to do drafted.
	 *
	 * @throws com.jobwarden.common.exception.BusinessRuleException for one of the AI assistant's versions, which stay as
	 * written; a text too long; or a new version past {@link PrepQuestion#MAX_VERSIONS}
	 */
	PrepAnswer saveAnswer(long userId, long questionId, long answerId, String text);

	/**
	 * Adds a version: e.g. the profile's own copy of the AI assistant's draft, to change; or the tighter version a
	 * review suggested.
	 *
	 * @throws com.jobwarden.common.exception.BusinessRuleException past {@link PrepQuestion#MAX_VERSIONS}
	 */
	PrepAnswer addAnswer(long userId, long questionId, AnswerAuthor author, @Nullable String label, String text);

	/**
	 * Adds the AI assistant's draft of an answer, with the stories it tells, when it names some; the question's asks
	 * for a draft are done.
	 */
	PrepAnswer addDraft(long userId, long questionId, @Nullable String label, String text, List<Long> storyIds);

	void deleteAnswer(long userId, long answerId);

	/**
	 * Keeps the AI assistant's review of a question's answer, in place of the one before, with what the profile asked
	 * about it; the question's asks for a review or a comparison are done.
	 *
	 * @throws com.jobwarden.prep.exception.PrepAnswerNotFoundException if it names a version the question hasn't
	 */
	PrepFeedback saveFeedback(long userId, long questionId, NewFeedback feedback);

	void deleteFeedback(long userId, long questionId);

	/**
	 * Asks the AI assistant for something on the prep: it waits there until a request does it. Asked again, the ask is
	 * the same one, with the latest note.
	 *
	 * @throws com.jobwarden.common.exception.BusinessRuleException a review of an empty version, a comparison of fewer
	 * than two versions, a quiz on the mistakes of a quiz without any, a study plan or a quiz with no room for it, or past
	 * {@link Prep#MAX_ASKS}
	 * @throws com.jobwarden.prep.exception.PrepTopicNotFoundException if it names a study topic the prep hasn't
	 * @throws com.jobwarden.prep.exception.PrepQuizNotFoundException if it names a quiz the prep hasn't
	 */
	PrepAsk ask(long userId, long prepId, NewPrepAsk ask);

	void deleteAsk(long userId, long askId);

}
