package com.example.sportevents.services;

import com.example.sportevents.models.User;
import com.example.sportevents.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private RegistrationService registrationService;

    // регистрация нового пользователя
    public User registerUser(String username, String password, String fullName, String email, String studentGroup) {
        //проверка существует ли пользователь
        if (userRepository.existsByUsername(username)) {
            throw new RuntimeException("Пользователь с таким логином уже существует");
        }
        // проверка данных
        if (username == null || username.trim().isEmpty()) {
            throw new RuntimeException("Логин не может быть пустым");
        }
        if (password == null || password.length() < 3) {
            throw new RuntimeException("Пароль должен содержать минимум 3 символа");
        }
        // создание пользователя
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setFullName(fullName);
        user.setEmail(email);
        user.setRole("USER");
        user.setEnabled(true);
        user.setStudentGroup(studentGroup);
        return userRepository.save(user);
    }

    // сохранение пользователя
    public User saveUser(User user) {
        return userRepository.save(user);
    }

    // поиск  по имени
    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    // получение пользователя по ID
    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Пользователь не найден"));
    }

    // получение всех пользователей
    public List<User> getAllUsers() {
        List<User> allUsers = userRepository.findAll();
        List<User> filteredUsers = new ArrayList<>();
        for (User user : allUsers) {
            if (!user.getId().equals(1L)) { // Исключаем главного админа
                filteredUsers.add(user);
            }
        }
        return filteredUsers;
    }

    // изменить роль пользователя
    public void changeUserRole(Long userId, String newRole) {
        User user = getUserById(userId);
        String oldRole = user.getRole();

        if (!"ADMIN".equals(newRole) && !"USER".equals(newRole)) {
            throw new RuntimeException("Недопустимая роль: " + newRole);
        }

        // если меняем с USER на ADMIN отменяем все записи
        if ("USER".equals(oldRole) && "ADMIN".equals(newRole)) {
            registrationService.cancelAllUserRegistrations(userId);
        }

        user.setRole(newRole);
        userRepository.save(user);
    }

    // блокировка и разблокировка пользовтеля
    public void toggleUserStatus(Long userId) {
        User user = getUserById(userId);
        boolean wasEnabled = user.getEnabled();

        user.setEnabled(!user.getEnabled());
        userRepository.save(user);
        if (wasEnabled && !user.getEnabled()) {
            registrationService.cancelAllUserRegistrations(userId);
        }
    }

    // удалить пользователя
    public void deleteUser(Long userId) {
        userRepository.deleteById(userId);
    }

    // общее количество пользователей
    public long getTotalUsers() {
        return userRepository.countAllUsers();
    }

    public long getTotalActiveUsers() {
        return userRepository.countActiveUsers(); // Только активные USER
    }

    public boolean isActiveUser(Long userId) {
        return userRepository.isActiveUser(userId);
    }

    public User createUserWithRole(String username, String password, String fullName, String email, String role) {
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setFullName(fullName);
        user.setEmail(email);
        user.setRole(role);
        user.setEnabled(true);
        return userRepository.save(user);
    }
}