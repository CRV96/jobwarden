package com.jobwarden.prep.repository;

import java.util.List;
import java.util.Optional;

import com.jobwarden.prep.entity.PrepEntity;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PrepRepository extends JpaRepository<PrepEntity, Long> {

	List<PrepEntity> findByUserId(long userId);

	Optional<PrepEntity> findByIdAndUserId(long id, long userId);

	Optional<PrepEntity> findFirstByUserIdAndApplicationIdOrderByIdDesc(long userId, long applicationId);

	long countByUserId(long userId);

}
