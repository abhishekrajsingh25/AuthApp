package com.auth.Identra.repository;

import com.auth.Identra.entity.PasswordHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PasswordHistoryRepository extends JpaRepository<PasswordHistory, UUID> {

    List<PasswordHistory> findTop3ByUser_IdOrderByCreatedAtDesc(
            UUID userId
    );
}
