package com.example.sportevents.config;

import com.example.sportevents.models.User;
import com.example.sportevents.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        //создание гл. администратора
        if (userRepository.findByUsername("admin").isEmpty()) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setPassword(passwordEncoder.encode("admin"));
            admin.setFullName("Главный Администратор");
            admin.setEmail("admin@example.com");
            admin.setRole("ADMIN");
            admin.setEnabled(true);
            admin.setStudentGroup(null);
            userRepository.save(admin);
        }

        //тестовые юзеры
        String[][] testUsers = {
                {"ivan", "Иван Иванов", "ivan@example.com"},
                {"maria", "Мария Петрова", "maria@example.com"},
                {"alex", "Алексей Сидоров", "alex@example.com"},
                {"user", "Юзер Тестовый", "alex@example.com"}
        };

        for (String[] userData : testUsers) {
            String username = userData[0];
            if (userRepository.findByUsername(username).isEmpty()) {
                User user = new User();
                user.setUsername(username);
                user.setPassword(passwordEncoder.encode("123"));
                user.setFullName(userData[1]);
                user.setEmail(userData[2]);
                user.setRole("USER");
                user.setEnabled(true);
                user.setStudentGroup("ДПИ23-1");
                userRepository.save(user);
            }
        }
    }
}