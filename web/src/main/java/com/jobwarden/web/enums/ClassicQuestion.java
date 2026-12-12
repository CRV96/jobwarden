package com.jobwarden.web.enums;

import com.jobwarden.prep.enums.QuestionCategory;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * The questions nearly every interview asks, which a prep for HR or for a job starts with: about the person and the
 * move, the behavioral ones answered with a story, and a few to ask them. Their texts are messages, so a prep starts
 * in its profile's language: {@code interviewPrep.classic.<key>.question}, and {@code interviewPrep.classic.<key>.looks}
 * for what they want to hear.
 */
@Getter
@RequiredArgsConstructor
public enum ClassicQuestion {

	ABOUT_YOU(QuestionCategory.HR, "aboutYou"),
	WALK_THROUGH_CV(QuestionCategory.HR, "walkThroughCv"),
	WHY_COMPANY(QuestionCategory.HR, "whyCompany"),
	WHY_ROLE(QuestionCategory.HR, "whyRole"),
	WHY_LEAVING(QuestionCategory.HR, "whyLeaving"),
	STRENGTHS(QuestionCategory.HR, "strengths"),
	WEAKNESS(QuestionCategory.HR, "weakness"),
	WHY_YOU(QuestionCategory.HR, "whyYou"),
	PROUDEST(QuestionCategory.HR, "proudest"),
	COLLEAGUES(QuestionCategory.HR, "colleagues"),
	MOTIVATION(QuestionCategory.HR, "motivation"),
	FIVE_YEARS(QuestionCategory.HR, "fiveYears"),
	SALARY(QuestionCategory.HR, "salary"),
	START(QuestionCategory.HR, "start"),

	DISAGREEMENT(QuestionCategory.BEHAVIORAL, "disagreement"),
	FAILURE(QuestionCategory.BEHAVIORAL, "failure"),
	DEADLINE(QuestionCategory.BEHAVIORAL, "deadline"),
	LEADING(QuestionCategory.BEHAVIORAL, "leading"),
	HARD_PROBLEM(QuestionCategory.BEHAVIORAL, "hardProblem"),
	CRITICISM(QuestionCategory.BEHAVIORAL, "criticism"),
	CONVINCING(QuestionCategory.BEHAVIORAL, "convincing"),
	PRIORITIES(QuestionCategory.BEHAVIORAL, "priorities"),

	SUCCESS(QuestionCategory.ASK_THEM, "success"),
	TEAM_WEEK(QuestionCategory.ASK_THEM, "teamWeek"),
	CHALLENGES(QuestionCategory.ASK_THEM, "challenges"),
	NEXT_STEPS(QuestionCategory.ASK_THEM, "nextSteps");

	private final QuestionCategory category;

	private final String key;

	public String questionKey() {
		return "interviewPrep.classic." + this.key + ".question";
	}

	public String looksForKey() {
		return "interviewPrep.classic." + this.key + ".looks";
	}

}
