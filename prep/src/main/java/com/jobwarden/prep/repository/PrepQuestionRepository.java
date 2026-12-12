package com.jobwarden.prep.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.jobwarden.prep.entity.PrepQuestionEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PrepQuestionRepository extends JpaRepository<PrepQuestionEntity, Long> {

	List<PrepQuestionEntity> findByPrepIdOrderByIdAsc(long prepId);

	Optional<PrepQuestionEntity> findByIdAndUserId(long id, long userId);

	long countByPrepId(long prepId);

	/**
	 * @return for each of the preps, how many questions it has and how many are ready: prep id, count, ready
	 */
	@Query("""
			select q.prepId, count(q), sum(case when q.status = com.jobwarden.prep.enums.QuestionStatus.READY then 1 else 0 end)
			from PrepQuestionEntity q where q.prepId in :prepIds group by q.prepId""")
	List<Object[]> countByPrep(Collection<Long> prepIds);

}
