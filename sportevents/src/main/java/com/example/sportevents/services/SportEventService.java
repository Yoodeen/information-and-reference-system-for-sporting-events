package com.example.sportevents.services;

import com.example.sportevents.models.SportEvent;
import com.example.sportevents.repositories.RegistrationRepository;
import com.example.sportevents.repositories.SportEventRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.stream.Collectors;
import java.time.LocalDate;

@Service
@Transactional
public class SportEventService {

    @Autowired
    private SportEventRepository repo;

    @Autowired
    private RegistrationRepository registrationRepository;

    public List<SportEvent> getAllEvents() {
        return repo.findAll();
    }

    public List<SportEvent> searchEvents(String keyword) {
        List<SportEvent> allEvents = repo.findAll();

        if (keyword == null || keyword.trim().isEmpty()) {
            return allEvents;
        }

        String lowerKeyword = keyword.toLowerCase();
        return allEvents.stream()
                .filter(e -> e.getTitle().toLowerCase().contains(lowerKeyword) ||
                        e.getSportType().toLowerCase().contains(lowerKeyword) ||
                        e.getLocation().toLowerCase().contains(lowerKeyword))
                .collect(Collectors.toList());
    }

    public void saveEvent(SportEvent event) {
        if (event.getTitle() == null || event.getTitle().trim().isEmpty()) {
            throw new RuntimeException("Название обязательно");
        }
        if (event.getSportType() == null || event.getSportType().trim().isEmpty()) {
            throw new RuntimeException("Вид спорта обязателен");
        }
        if (event.getEventDate() == null) {
            throw new RuntimeException("Дата обязательна");
        }
        if (event.getEventDate().isBefore(LocalDate.now())) {
            throw new RuntimeException("Нельзя создать мероприятие в прошлом");
        }
        if (event.getLocation() == null || event.getLocation().trim().isEmpty()) {
            throw new RuntimeException("Место проведения обязательно");
        }
        if (event.getMaxParticipants() == null || event.getMaxParticipants() <= 0) {
            event.setMaxParticipants(10);
        }

        if (event.getCurrentParticipants() == null) {
            event.setCurrentParticipants(0);
        }
        if (event.getCurrentParticipants() > event.getMaxParticipants()) {
            throw new RuntimeException("Текущее количество участников (" + event.getCurrentParticipants() +
                    ") превышает максимальное (" + event.getMaxParticipants() + ")");
        }
        repo.save(event);
    }

    public SportEvent getEventById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Мероприятие не найдено"));
    }

    public String deleteEvent(Long id) {
        SportEvent event = getEventById(id);

        Long activeRegistrations = registrationRepository.countByEventId(id);

        String message;
        if (activeRegistrations > 0) {
            registrationRepository.deleteByEventId(id);
            repo.delete(event);
            message = "Мероприятие удалено. Отменено " + activeRegistrations + " записей пользователей.";
        } else {
            repo.delete(event);
            message = "Мероприятие удалено.";
        }

        return message;
    }

    public long getTotalEvents() {
        return repo.count();
    }

    public double getAverageParticipants() {
        List<SportEvent> events = repo.findAll();
        if (events.isEmpty()) return 0.0;

        double total = 0;
        for (SportEvent event : events) {
            total += event.getCurrentParticipants();
        }
        return Math.round((total / events.size()) * 100.0) / 100.0;
    }

    public List<String> getSportTypes() {
        return repo.findAll().stream()
                .map(SportEvent::getSportType)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }
}