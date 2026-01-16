package com.example.sportevents.services;

import com.example.sportevents.models.Registration;
import com.example.sportevents.models.SportEvent;
import com.example.sportevents.models.User;
import com.example.sportevents.repositories.RegistrationRepository;
import com.example.sportevents.repositories.SportEventRepository;
import com.example.sportevents.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;

@Service
@Transactional
public class RegistrationService {

    @Autowired
    private RegistrationRepository registrationRepository;

    @Autowired
    private SportEventRepository sportEventRepository;

    @Autowired
    private UserRepository userRepository;

    //записаться на мероприятие
    public Registration registerForEvent(Long userId, Long eventId) {
        //проверка не записан ли уже
        if (isUserRegistered(userId, eventId)) {
            throw new RuntimeException("Вы уже записаны на это мероприятие");
        }
        // поиск мероприятия
        SportEvent event = sportEventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Мероприятие не найдено"));
        // не прошло ли мероприятие
        LocalDateTime eventDateTime = LocalDateTime.of(event.getEventDate(),
                event.getEventTime() != null ? event.getEventTime() : LocalTime.MAX);
        if (eventDateTime.isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Нельзя записаться на прошедшее мероприятие");
        }
        // проверка на свободные места
        if (event.getCurrentParticipants() >= event.getMaxParticipants()) {
            throw new RuntimeException("Нет свободных мест");
        }
        // поиск пользователя
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
        // создание записи
        Registration registration = new Registration();
        registration.setUser(user);
        registration.setEvent(event);
        registrationRepository.save(registration);

        event.setCurrentParticipants(event.getCurrentParticipants() + 1);
        sportEventRepository.save(event);
        return registration;
    }

    //отменить все записи пользователя
    public void cancelAllUserRegistrations(Long userId) {
        // все активные записи пользователя
        List<Registration> activeRegistrations = registrationRepository.findByUserId(userId);

        for (Registration registration : activeRegistrations) {
            // статус на отмененный
            registration.setStatus("CANCELLED");
            registrationRepository.save(registration);

            // уменьш счетчик участников в мероприятии
            SportEvent event = registration.getEvent();
            if (event.getCurrentParticipants() > 0) {
                event.setCurrentParticipants(event.getCurrentParticipants() - 1);
                sportEventRepository.save(event);
            }
        }
    }

    // отмена записи
    public void cancelRegistration(Long userId, Long eventId) {

        Registration registration = registrationRepository
                .findByUserIdAndEventId(userId, eventId)
                .orElseThrow(() -> new RuntimeException("Активная запись не найдена"));

        registration.setStatus("CANCELLED");
        registrationRepository.save(registration);
        // уменьш счетчик участников
        SportEvent event = sportEventRepository.findById(eventId)
                .orElseThrow(() -> new RuntimeException("Мероприятие не найдено"));
        if (event.getCurrentParticipants() > 0) {
            event.setCurrentParticipants(event.getCurrentParticipants() - 1);
            sportEventRepository.save(event);
        }
    }

    // проверка записан ли пользователь
    public boolean isUserRegistered(Long userId, Long eventId) {
        return registrationRepository.findByUserIdAndEventId(userId, eventId).isPresent();
    }

    public List<Registration> getUserRegistrations(Long userId) {
        return registrationRepository.findByUserId(userId);
    }

    public long countActiveUsers() {
        List<Registration> allRegistrations = registrationRepository.findAll();
        Set<Long> uniqueUserIds = new HashSet<>();
        for (Registration reg : allRegistrations) {
            if ("ACTIVE".equals(reg.getStatus())) {
                User user = reg.getUser();
                if ("USER".equals(user.getRole()) && Boolean.TRUE.equals(user.getEnabled())) {
                    uniqueUserIds.add(user.getId());
                }
            }
        }
        return uniqueUserIds.size();
    }

    // кличество записей по видам спорта
    public Map<String, Long> countRegistrationsBySportType() {
        List<Registration> allRegistrations = registrationRepository.findAll();
        Map<String, Long> counts = new HashMap<>();
        for (Registration reg : allRegistrations) {
            if ("ACTIVE".equals(reg.getStatus())) {
                User user = reg.getUser();
                if ("USER".equals(user.getRole()) && Boolean.TRUE.equals(user.getEnabled())) {
                    String sportType = reg.getEvent().getSportType();
                    counts.put(sportType, counts.getOrDefault(sportType, 0L) + 1);
                }
            }
        }
        return counts;
    }

    // общее количество активных записей
    public long countActiveRegistrations() {
        List<Registration> allRegistrations = registrationRepository.findAll();
        long count = 0;
        for (Registration reg : allRegistrations) {
            if ("ACTIVE".equals(reg.getStatus())) {
                User user = reg.getUser();
                if ("USER".equals(user.getRole()) && Boolean.TRUE.equals(user.getEnabled())) {
                    count++;
                }
            }
        }
        return count;
    }

    public List<Registration> getEventRegistrations(Long eventId) {
        return registrationRepository.findByEventId(eventId);
    }
}