package com.smartkrishi.repository;

import com.smartkrishi.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    Optional<User> findByPhone(String phone);
    Optional<User> findFirstByPhoneEndsWith(String digits);
    Optional<User> findByEmployeeIdIgnoreCase(String employeeId);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByPhone(String phone);
    boolean existsByEmployeeIdIgnoreCase(String employeeId);
    boolean existsByFarmerIdIgnoreCase(String farmerId);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
    List<User> findByRoleOrderByCreatedAtDesc(String role);
    long countByRole(String role);

    @Query("SELECT u FROM User u WHERE u.role = :role AND (u.deleted IS NULL OR u.deleted = false) ORDER BY u.createdAt DESC")
    List<User> findNonDeletedByRole(@Param("role") String role);

    @Query("SELECT u FROM User u WHERE u.role = :role AND u.deleted = true ORDER BY u.deletedAt DESC")
    List<User> findDeletedByRole(@Param("role") String role);

    @Query("SELECT COUNT(u) FROM User u WHERE u.role = :role AND (u.deleted IS NULL OR u.deleted = false)")
    long countNonDeletedByRole(@Param("role") String role);

    @Query("SELECT COUNT(u) FROM User u WHERE u.role = :role AND u.deleted = true")
    long countDeletedByRole(@Param("role") String role);
}
