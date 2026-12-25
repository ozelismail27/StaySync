package com.staysync.repository;

import com.staysync.domain.entity.HousekeepingTask;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HousekeepingTaskRepository extends JpaRepository<HousekeepingTask, Long> {
    List<HousekeepingTask> findByStatusOrderByCreatedAtDesc(String status);
}
