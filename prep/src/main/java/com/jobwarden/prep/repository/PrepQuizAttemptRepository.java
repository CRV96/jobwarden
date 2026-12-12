package com.jobwarden.prep.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.jobwarden.prep.entity.PrepQuizAttemptEntity;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PrepQuizAttemptRepository extends JpaRepository<PrepQuizAttemptEntity, Long> {

	List<PrepQuizAttemptEntity> findByQuizIdInOrderByIdDesc(Collection<Long> quizIds);

	List<PrepQuizAttemptEntity> findByQuizIdOrderByIdDesc(long quizId);

	Optional<PrepQuizAttemptEntity> findByIdAndUserId(long id, long userId);

}
