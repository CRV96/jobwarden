package com.jobwarden.prep.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.jobwarden.prep.entity.PrepFeedbackEntity;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface PrepFeedbackRepository extends JpaRepository<PrepFeedbackEntity, Long> {

	List<PrepFeedbackEntity> findByQuestionIdIn(Collection<Long> questionIds);

	Optional<PrepFeedbackEntity> findByQuestionId(long questionId);

	@Modifying
	@Query("delete from PrepFeedbackEntity f where f.userId = :userId and f.questionId = :questionId")
	int deleteOwned(long userId, long questionId);

}
