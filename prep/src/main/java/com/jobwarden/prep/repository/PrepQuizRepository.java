package com.jobwarden.prep.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.jobwarden.prep.entity.PrepQuizEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PrepQuizRepository extends JpaRepository<PrepQuizEntity, Long> {

	List<PrepQuizEntity> findByPrepIdOrderByIdDesc(long prepId);

	Optional<PrepQuizEntity> findByIdAndUserId(long id, long userId);

	long countByPrepId(long prepId);

	/**
	 * @return for each of the preps, how many quizzes it has, and how many of them were finished at least once with
	 * {@code passPercent} right, rounded down as {@link com.jobwarden.prep.dto.QuizAttempt#percent()} is: prep id, count,
	 * passed
	 */
	@Query(nativeQuery = true, value = """
			SELECT q.prep_id, count(*), count(*) FILTER (WHERE EXISTS (
			    SELECT 1 FROM prep_quiz_attempts a
			    WHERE a.quiz_id = q.id AND a.finished_at IS NOT NULL
			      AND a.score * 100 >= :passPercent * jsonb_array_length(q.questions)))
			FROM prep_quizzes q
			WHERE q.prep_id IN (:prepIds)
			GROUP BY q.prep_id""")
	List<Object[]> countByPrep(Collection<Long> prepIds, int passPercent);

}
