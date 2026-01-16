package com.example.sportevents.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth

                        .requestMatchers(
                                "/", "/index", "/about",
                                "/login", "/register",
                                "/css/**", "/js/**", "/images/**"
                        ).permitAll()


                        .requestMatchers("/admin/**").hasRole("ADMIN")

                        .requestMatchers("/events/new", "/events/save", "/events/edit/**").hasRole("ADMIN")

                        .requestMatchers("/events/delete/**").hasRole("ADMIN")

                        .requestMatchers("/stats").hasRole("ADMIN")

                        .requestMatchers("/my-registrations").hasRole("USER")

                        .requestMatchers("/events/register/**", "/events/cancel/**").hasRole("USER")

                        .requestMatchers("/admin/events/**/participants").hasRole("ADMIN")

                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")  // Добавил эту строку
                        .defaultSuccessUrl("/", true)
                        .failureUrl("/login?error=true")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutRequestMatcher(new AntPathRequestMatcher("/logout"))  // Явно указываем URL
                        .logoutSuccessUrl("/login?logout=true")
                        .invalidateHttpSession(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll()
                )
                .exceptionHandling(handling -> handling
                        .accessDeniedPage("/access-denied")
                );

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}