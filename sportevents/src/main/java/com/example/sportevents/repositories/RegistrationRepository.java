package com.example.sportevents.repositories;

import com.example.sportevents.models.Registration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    //найти активную запись пользователя на мероприятие
    @Query("SELECT r FROM Registration r WHERE r.user.id = :userId AND r.event.id = :eventId AND r.status = 'ACTIVE'")
    Optional<Registration> findByUserIdAndEventId(@Param("userId") Long userId, @Param("eventId") Long eventId);

    //все активные записи пользователя
    @Query("SELECT r FROM Registration r WHERE r.user.id = :userId AND r.status = 'ACTIVE'")
    List<Registration> findByUserId(@Param("userId") Long userId);

    //количество записей на мероприятие
    @Query("SELECT COUNT(r) FROM Registration r WHERE r.event.id = :eventId AND r.status = 'ACTIVE'")
    Long countByEventId(@Param("eventId") Long eventId);

    //просмотр участников
    @Query("SELECT r FROM Registration r WHERE r.event.id = :eventId AND r.status = 'ACTIVE'")
    List<Registration> findByEventId(@Param("eventId") Long eventId);

    @Query("SELECT r FROM Registration r WHERE r.user.id = :userId")
    List<Registration> findAllByUserId(@Param("userId") Long userId);

    //удалить все записи на мероприятие
    @Modifying
    @Transactional
    @Query("DELETE FROM Registration r WHERE r.event.id = :eventId")
    void deleteByEventId(@Param("eventId") Long eventId);
}