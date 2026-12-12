/**
 * Prep: interview prep. A profile prepares for an interview, or for a kind of interview (HR, a technical topic), with a
 * prep: the questions it may be asked, each answered in its own words in versions, the AI assistant's drafts beside
 * them (never over them) and its reviews of them; and what the profile asked the assistant for, which waits on the
 * prep until a request (the discover module's PREP) does it. What to study for it: topics with notes and where to
 * learn them (documentation, courses, books), and multiple-choice quizzes the profile takes in the page, scored. Owns
 * the {@code preps}, {@code prep_questions}, {@code prep_answers}, {@code prep_feedback}, {@code prep_asks},
 * {@code prep_topics}, {@code prep_quizzes} and {@code prep_quiz_attempts} tables. A prep for a job and a question's
 * stories name them by plain id: the jobs and cv modules keep them.
 * <p>
 * Public API: the {@code dto}, {@code enums}, {@code service} and {@code exception} packages, marked with
 * {@code @NamedInterface}. {@code entity}, {@code repository}, {@code mapper} and {@code service.impl} are internal to
 * the module.
 */
@NullMarked
package com.jobwarden.prep;

import org.jspecify.annotations.NullMarked;
