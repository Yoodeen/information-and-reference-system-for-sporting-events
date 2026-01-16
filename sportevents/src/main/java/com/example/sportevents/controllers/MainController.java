package com.example.sportevents.controllers;

import com.example.sportevents.models.*;
import com.example.sportevents.services.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@Controller
public class MainController {

    @Autowired
    private SportEventService eventService;

    @Autowired
    private UserService userService;

    @Autowired
    private RegistrationService registrationService;

    @GetMapping({"/", "/index"})
    public String homePage(Model model,
                           @RequestParam(required = false) String keyword,
                           @RequestParam(required = false) String sortBy,
                           @RequestParam(required = false) String direction,
                           @RequestParam(required = false) String sportTypeFilter,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        if (username.equals("anonymousUser")) {
            model.addAttribute("isGuest", true);
            return "index";
        }

        User currentUser = userService.findByUsername(username).orElse(null);
        if (currentUser == null) {
            model.addAttribute("isGuest", true);
            return "index";
        }

        model.addAttribute("isGuest", false);
        List<SportEvent> events = eventService.getAllEvents();

        if (keyword != null && !keyword.trim().isEmpty()) {
            events = eventService.searchEvents(keyword);
        }

        if (sportTypeFilter != null && !sportTypeFilter.equals("all")) {
            List<SportEvent> filteredEvents = new ArrayList<>();
            for (SportEvent e : events) {
                if (e.getSportType().equals(sportTypeFilter)) {
                    filteredEvents.add(e);
                }
            }
            events = filteredEvents;
        }

        if (startDate != null && endDate != null) {
            List<SportEvent> filteredEvents = new ArrayList<>();
            for (SportEvent e : events) {
                if (!e.getEventDate().isBefore(startDate) && !e.getEventDate().isAfter(endDate)) {
                    filteredEvents.add(e);
                }
            }
            events = filteredEvents;
        } else if (startDate != null) {
            List<SportEvent> filteredEvents = new ArrayList<>();
            for (SportEvent e : events) {
                if (!e.getEventDate().isBefore(startDate)) {
                    filteredEvents.add(e);
                }
            }
            events = filteredEvents;
        } else if (endDate != null) {
            List<SportEvent> filteredEvents = new ArrayList<>();
            for (SportEvent e : events) {
                if (!e.getEventDate().isAfter(endDate)) {
                    filteredEvents.add(e);
                }
            }
            events = filteredEvents;
        }

        if (sortBy != null) {
            if ("date".equals(sortBy)) {
                if ("desc".equals(direction)) {
                    events.sort((e1, e2) -> e2.getEventDate().compareTo(e1.getEventDate()));
                } else {
                    events.sort((e1, e2) -> e1.getEventDate().compareTo(e2.getEventDate()));
                }
            } else if ("sportType".equals(sortBy)) {
                if ("desc".equals(direction)) {
                    events.sort((e1, e2) -> e2.getSportType().compareTo(e1.getSportType()));
                } else {
                    events.sort((e1, e2) -> e1.getSportType().compareTo(e2.getSportType()));
                }
            } else if ("participants".equals(sortBy)) {
                if ("desc".equals(direction)) {
                    events.sort((e1, e2) -> e2.getCurrentParticipants().compareTo(e1.getCurrentParticipants()));
                } else {
                    events.sort((e1, e2) -> e1.getCurrentParticipants().compareTo(e2.getCurrentParticipants()));
                }
            }
        }

        List<String> sportTypes = new ArrayList<>();
        Set<String> uniqueTypes = new HashSet<>();
        for (SportEvent e : eventService.getAllEvents()) {
            uniqueTypes.add(e.getSportType());
        }
        sportTypes.addAll(uniqueTypes);
        Collections.sort(sportTypes);

        Map<Long, Boolean> registrationMap = new HashMap<>();
        if ("USER".equals(currentUser.getRole())) {
            for (SportEvent event : events) {
                boolean isRegistered = registrationService.isUserRegistered(currentUser.getId(), event.getId());
                registrationMap.put(event.getId(), isRegistered);
            }
        }

        model.addAttribute("events", events);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("registrationMap", registrationMap);
        model.addAttribute("sportTypes", sportTypes);
        model.addAttribute("selectedSportType", sportTypeFilter);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        return "index";
    }

    @GetMapping("/register")
    public String showRegisterForm() {
        return "register";
    }

    @PostMapping("/register")
    public String registerUser(@RequestParam String username,
                               @RequestParam String password,
                               @RequestParam String confirmPassword,
                               @RequestParam(required = false) String fullName,
                               @RequestParam(required = false) String email,
                               @RequestParam(required = false) String studentGroup,
                               RedirectAttributes redirectAttributes) {
        try {
            if (!password.equals(confirmPassword)) {
                throw new RuntimeException("Пароли не совпадают");
            }
            userService.registerUser(username, password, fullName, email, studentGroup);
            redirectAttributes.addFlashAttribute("success", "Регистрация успешна! Теперь войдите в систему.");
            return "redirect:/login";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ошибка: " + e.getMessage());
            return "redirect:/register";
        }
    }

    @GetMapping("/events/new")
    public String newEventForm(Model model) {
        SportEvent event = new SportEvent();
        event.setEventDate(LocalDate.now());
        model.addAttribute("event", event);
        model.addAttribute("isEdit", false);
        return "event_form";
    }

    @PostMapping("/events/save")
    public String saveEvent(@ModelAttribute SportEvent event,
                            RedirectAttributes redirectAttributes) {
        try {
            //если редактирование существующего мероприятия
            if (event.getId() != null) {
                SportEvent existing = eventService.getEventById(event.getId());
                //cохр текущих участников из существующего события
                event.setCurrentParticipants(existing.getCurrentParticipants());

                //сохр максимальное количество участников если оно не передано
                if (event.getMaxParticipants() == null || event.getMaxParticipants() <= 0) {
                    event.setMaxParticipants(existing.getMaxParticipants());
                }
            } else {

                if (event.getCurrentParticipants() == null) {
                    event.setCurrentParticipants(0);
                }
                if (event.getMaxParticipants() == null || event.getMaxParticipants() <= 0) {
                    event.setMaxParticipants(10);
                }
            }
            eventService.saveEvent(event);
            redirectAttributes.addFlashAttribute("success", "Мероприятие сохранено!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ошибка: " + e.getMessage());
        }
        return "redirect:/";
    }

    @GetMapping("/events/edit/{id}")
    public String editEventForm(@PathVariable Long id, Model model) {
        try {
            SportEvent event = eventService.getEventById(id);
            model.addAttribute("event", event);
            model.addAttribute("isEdit", true);
            return "event_form";
        } catch (Exception e) {
            return "redirect:/";
        }
    }

    @GetMapping("/events/delete/{id}")
    public String deleteEvent(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            String result = eventService.deleteEvent(id);
            redirectAttributes.addFlashAttribute("success", result);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ошибка удаления: " + e.getMessage());
        }
        return "redirect:/";
    }

    @GetMapping("/events/register/{id}")
    public String registerForEvent(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String username = auth.getName();
            User user = userService.findByUsername(username)
                    .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

            if (!"USER".equals(user.getRole())) {
                throw new RuntimeException("Только пользователи могут записываться на мероприятия");
            }
            registrationService.registerForEvent(user.getId(), id);
            redirectAttributes.addFlashAttribute("success", "Вы записались на мероприятие!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/";
    }

    @GetMapping("/events/cancel/{id}")
    public String cancelRegistration(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String username = auth.getName();
            User user = userService.findByUsername(username)
                    .orElseThrow(() -> new RuntimeException("Пользователь не найден"));

            if (!"USER".equals(user.getRole())) {
                throw new RuntimeException("Только пользователи могут отменять записи");
            }
            registrationService.cancelRegistration(user.getId(), id);
            redirectAttributes.addFlashAttribute("success", "Запись отменена");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/";
    }

    @GetMapping("/stats")
    public String statsPage(Model model) {
        model.addAttribute("totalEvents", eventService.getTotalEvents());
        long totalUsers = userService.getTotalUsers();
        long totalActiveUsers = userService.getTotalActiveUsers();
        model.addAttribute("totalUsers", totalUsers);

        List<SportEvent> allEvents = eventService.getAllEvents();
        if (allEvents.isEmpty()) {
            model.addAttribute("averageParticipants", 0.0);
        } else {
            int total = 0;
            for (SportEvent e : allEvents) {
                total += e.getCurrentParticipants() != null ? e.getCurrentParticipants() : 0;
            }
            double average = (double) total / allEvents.size();
            model.addAttribute("averageParticipants", Math.round(average * 100.0) / 100.0);
        }

        long activeUsersCount = registrationService.countActiveUsers(); //юзеры с активными записями

        //процент активных пользователей с записями от общего числа активных
        double activeUsersPercentage = totalActiveUsers > 0 ?
                (double) activeUsersCount / totalActiveUsers * 100 : 0;

        activeUsersPercentage = Math.round(activeUsersPercentage * 100.0) / 100.0;
        double inactiveUsersPercentage = totalActiveUsers > 0 ?
                (double) (totalActiveUsers - activeUsersCount) / totalActiveUsers * 100 : 0;
        inactiveUsersPercentage = Math.round(inactiveUsersPercentage * 100.0) / 100.0;

        model.addAttribute("activeUsersCount", activeUsersCount);
        model.addAttribute("activeUsersPercentage", activeUsersPercentage);
        model.addAttribute("inactiveUsersPercentage", inactiveUsersPercentage);

        Map<String, Long> registrationsBySportType = registrationService.countRegistrationsBySportType();
        long totalRegistrations = registrationService.countActiveRegistrations();

        Map<String, Double> percentagesBySportType = new HashMap<>();
        Map<String, Double> fillPercentagesBySportType = new HashMap<>();

        if (totalRegistrations > 0) {
            for (Map.Entry<String, Long> entry : registrationsBySportType.entrySet()) {
                double percentage = (entry.getValue() * 100.0) / totalRegistrations;
                percentagesBySportType.put(entry.getKey(), Math.round(percentage * 100.0) / 100.0);
            }
        }

        for (SportEvent event : allEvents) {
            String sportType = event.getSportType();
            int current = event.getCurrentParticipants() != null ? event.getCurrentParticipants() : 0;
            int max = event.getMaxParticipants() != null ? event.getMaxParticipants() : 1;
            if (max > 0) {
                double fillPercentage = (current * 100.0) / max;
                fillPercentagesBySportType.merge(sportType, fillPercentage, (oldValue, newValue) ->
                        (oldValue + newValue) / 2);
            }
        }

        model.addAttribute("registrationsBySportType", registrationsBySportType);
        model.addAttribute("percentagesBySportType", percentagesBySportType);
        model.addAttribute("fillPercentagesBySportType", fillPercentagesBySportType);
        model.addAttribute("totalRegistrations", totalRegistrations);
        model.addAttribute("totalActiveUsers", totalActiveUsers);

        return "stats";
    }

    @GetMapping("/admin/users")
    public String manageUsers(Model model, RedirectAttributes redirectAttributes) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        User currentUser = userService.findByUsername(username).orElse(null);
        if (currentUser == null || currentUser.getId() != 1) {
            redirectAttributes.addFlashAttribute("error", "Доступно только главному администратору");
            return "redirect:/";
        }
        List<User> users = userService.getAllUsers();
        model.addAttribute("users", users);
        model.addAttribute("isMainAdmin", true);
        return "user_management";
    }

    @PostMapping("/admin/users/change-role")
    public String changeRole(@RequestParam Long userId,
                             @RequestParam String newRole,
                             RedirectAttributes redirectAttributes) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String username = auth.getName();
            User currentUser = userService.findByUsername(username).orElse(null);
            if (currentUser == null || currentUser.getId() != 1) {
                throw new RuntimeException("Доступно только главному администратору");
            }
            if (userId == 1) {
                throw new RuntimeException("Нельзя изменить роль главного администратора");
            }
            userService.changeUserRole(userId, newRole);
            redirectAttributes.addFlashAttribute("success", "Роль пользователя изменена");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ошибка: " + e.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/admin/users/toggle-status")
    public String toggleStatus(@RequestParam Long userId,
                               RedirectAttributes redirectAttributes) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String username = auth.getName();
            User currentUser = userService.findByUsername(username).orElse(null);
            if (currentUser == null || currentUser.getId() != 1) {
                throw new RuntimeException("Доступно только главному администратору");
            }
            if (userId == 1) {
                throw new RuntimeException("Нельзя заблокировать главного администратора");
            }
            userService.toggleUserStatus(userId);
            redirectAttributes.addFlashAttribute("success", "Статус пользователя изменен");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ошибка: " + e.getMessage());
        }
        return "redirect:/admin/users";
    }

    @PostMapping("/admin/users/delete")
    public String deleteUser(@RequestParam Long userId,
                             RedirectAttributes redirectAttributes) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            String username = auth.getName();
            User currentUser = userService.findByUsername(username).orElse(null);
            if (currentUser == null || currentUser.getId() != 1) {
                throw new RuntimeException("Доступно только главному администратору");
            }
            if (userId == 1) {
                throw new RuntimeException("Нельзя удалить главного администратора");
            }
            userService.deleteUser(userId);
            redirectAttributes.addFlashAttribute("success", "Пользователь удален");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ошибка: " + e.getMessage());
        }
        return "redirect:/admin/users";
    }

    @GetMapping("/about")
    public String aboutPage() {
        return "about";
    }

    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false) String error,
                            @RequestParam(required = false) String logout,
                            Model model) {
        if (error != null) {
            model.addAttribute("error", "Неверный логин или пароль");
        }
        if (logout != null) {
            model.addAttribute("message", "Вы успешно вышли из системы");
        }
        return "login";
    }

    @GetMapping("/my-registrations")
    public String myRegistrations(Model model, RedirectAttributes redirectAttributes) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        User user = userService.findByUsername(username).orElse(null);
        if (user == null || !"USER".equals(user.getRole())) {
            redirectAttributes.addFlashAttribute("error", "Доступно только пользователям");
            return "redirect:/";
        }
        List<Registration> registrations = registrationService.getUserRegistrations(user.getId());
        model.addAttribute("registrations", registrations);
        return "my_registrations";
    }

    @GetMapping("/admin/events/{eventId}/participants")
    public String eventParticipants(@PathVariable Long eventId, Model model, RedirectAttributes redirectAttributes) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        User currentUser = userService.findByUsername(username).orElse(null);

        //проверка прав доступа
        if (currentUser == null || !"ADMIN".equals(currentUser.getRole())) {
            redirectAttributes.addFlashAttribute("error", "Доступно только администраторам");
            return "redirect:/";
        }

        try {
            SportEvent event = eventService.getEventById(eventId);
            List<Registration> registrations = registrationService.getEventRegistrations(eventId);

            model.addAttribute("event", event);
            model.addAttribute("registrations", registrations);
            return "event_participants";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("error", "Ошибка: " + e.getMessage());
            return "redirect:/";
        }
    }
}