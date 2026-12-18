package com.smartkrishi.repository;

import com.smartkrishi.entity.LoginOtpChallenge;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;

public interface LoginOtpChallengeRepository extends JpaRepository<LoginOtpChallenge, String> {
    long countByDestinationAndCreatedAtAfter(String destination, LocalDateTime after);
}
