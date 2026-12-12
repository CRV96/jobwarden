package com.jobwarden.prep.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.jobwarden.prep.entity.PrepTopicEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PrepTopicRepository extends JpaRepository<PrepTopicEntity, Long> {

	List<PrepTopicEntity> findByPrepIdOrderByIdAsc(long prepId);

	Optional<PrepTopicEntity> findByIdAndUserId(long id, long userId);

	long countByPrepId(long prepId);

	/**
	 * @return for each of the preps, how many study topics it has and how many the profile knows: prep id, count, known
	 */
	@Query("""
			select t.prepId, count(t), sum(case when t.status = com.jobwarden.prep.enums.TopicStatus.KNOWN then 1 else 0 end)
			from PrepTopicEntity t where t.prepId in :prepIds group by t.prepId""")
	List<Object[]> countByPrep(Collection<Long> prepIds);

}
