package com.jobwarden.prep.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.jobwarden.prep.entity.PrepAskEntity;
import com.jobwarden.prep.enums.AskKind;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface PrepAskRepository extends JpaRepository<PrepAskEntity, Long> {

	List<PrepAskEntity> findByPrepIdOrderByIdAsc(long prepId);

	Optional<PrepAskEntity> findByIdAndUserId(long id, long userId);

	long countByPrepId(long prepId);

	/**
	 * @return for each of the preps, how many asks wait on it: prep id, count
	 */
	@Query("select a.prepId, count(a) from PrepAskEntity a where a.prepId in :prepIds group by a.prepId")
	List<Object[]> countByPrep(Collection<Long> prepIds);

	List<PrepAskEntity> findByPrepIdAndKind(long prepId, AskKind kind);

	List<PrepAskEntity> findByQuestionIdAndKindIn(long questionId, Collection<AskKind> kinds);

	List<PrepAskEntity> findByPrepIdAndKindOrderByIdAsc(long prepId, AskKind kind);

	@Modifying
	@Query("delete from PrepAskEntity a where a.userId = :userId and a.id = :id")
	int deleteOwned(long userId, long id);

}
