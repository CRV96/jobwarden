package com.jobwarden.prep.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.jobwarden.prep.entity.PrepAnswerEntity;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PrepAnswerRepository extends JpaRepository<PrepAnswerEntity, Long> {

	List<PrepAnswerEntity> findByQuestionIdInOrderByIdAsc(Collection<Long> questionIds);

	List<PrepAnswerEntity> findByQuestionIdOrderByIdAsc(long questionId);

	Optional<PrepAnswerEntity> findByIdAndUserId(long id, long userId);

	long countByQuestionId(long questionId);

}
