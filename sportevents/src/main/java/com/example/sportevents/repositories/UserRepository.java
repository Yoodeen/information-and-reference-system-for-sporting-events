package com.example.sportevents.repositories;

import com.example.sportevents.models.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);

    //подсчет всех активных пользователей с ролью USER
    @Query("SELECT COUNT(u) FROM User u WHERE u.role = 'USER' AND u.enabled = true")
    Long countActiveUsers();

    //подсчет всех пользователей с ролью USER включая заблокированных
    @Query("SELECT COUNT(u) FROM User u WHERE u.role = 'USER'")
    Long countAllUsers();

    //проверить, является ли пользователь активным
    @Query("SELECT CASE WHEN COUNT(u) > 0 THEN true ELSE false END FROM User u WHERE u.id = :userId AND u.role = 'USER' AND u.enabled = true")
    boolean isActiveUser(@Param("userId") Long userId);
}