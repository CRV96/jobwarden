package com.jobwarden.web.dto;

import com.jobwarden.prep.dto.NewPrepAsk;
import com.jobwarden.prep.enums.AskKind;
import org.jspecify.annotations.Nullable;

/**
 * Something to ask the AI Assistant for on a prep, as the page's buttons send it.
 *
 * @param topicId for study notes or a quiz: the study topic it's about
 * @param quizId for a quiz: the quiz whose mistakes to go over
 * @param text for a review of the profile's own version: its text as typed, saved first, so the review reads what the
 * field shows even when the field's own save hasn't gone yet
 * @param andQuiz for study notes: whether to ask for a quiz on them too
 */
public record PrepAskForm(AskKind kind, @Nullable Long questionId, @Nullable Long answerId, @Nullable Long topicId,
		@Nullable Long quizId, @Nullable String note, @Nullable String text, @Nullable Boolean andQuiz) {

	/**
	 * @param answerId the version it's about: for a review of the profile's own, the one its text was saved to
	 */
	public NewPrepAsk toAsk(@Nullable Long answerId) {
		return NewPrepAsk.builder()
			.kind(this.kind)
			.questionId(this.questionId)
			.answerId(answerId)
			.topicId(this.topicId)
			.quizId(this.quizId)
			.note(this.note)
			.build();
	}

	public boolean isQuizToo() {
		return Boolean.TRUE.equals(this.andQuiz);
	}

	/**
	 * @return a quiz on what the study notes asked for are about
	 */
	public NewPrepAsk quizOnIt() {
		return NewPrepAsk.builder().kind(AskKind.QUIZ).topicId(this.topicId).note(this.note).build();
	}

}
