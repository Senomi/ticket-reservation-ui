package com.example.ticketreservation.config;

import com.example.ticketreservation.model.Event;
import com.example.ticketreservation.model.Role;
import com.example.ticketreservation.model.User;
import com.example.ticketreservation.repository.EventRepository;
import com.example.ticketreservation.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedData(UserRepository users, EventRepository events, PasswordEncoder encoder) {
        return args -> {
            if (!users.existsByUsername("admin")) {
                User admin = new User();
                admin.setUsername("admin");
                admin.setFullName("System Administrator");
                admin.setPasswordHash(encoder.encode("admin123"));
                admin.setRole(Role.ADMIN);
                users.save(admin);
            }
            if (!users.existsByUsername("organizer")) {
                User org = new User();
                org.setUsername("organizer");
                org.setFullName("Event Organizer");
                org.setPasswordHash(encoder.encode("org123"));
                org.setRole(Role.ORGANIZER);
                users.save(org);
            }
            if (events.count() == 0) {
                Event e1 = new Event();
                e1.setTitle("Colombo Rock Night");
                e1.setVenue("Sugathadasa Stadium");
                e1.setDescription("Live rock concert");
                e1.setEventDate(LocalDateTime.of(2026, 12, 19, 8, 38));
                e1.setOrganizerUsername("organizer");
                e1.setTotalSeats(100);
                e1.setAvailableSeats(99);
                e1.setPrice(new BigDecimal("2500.00"));
                events.save(e1);

                Event e2 = new Event();
                e2.setTitle("Kelaniya Tech Summit");
                e2.setVenue("University of Kelaniya Auditorium");
                e2.setDescription("One-day technology conference");
                e2.setEventDate(LocalDateTime.of(2027, 1, 3, 8, 38));
                e2.setOrganizerUsername("organizer");
                e2.setTotalSeats(50);
                e2.setAvailableSeats(50);
                e2.setPrice(new BigDecimal("1500.00"));
                events.save(e2);
            }
        };
    }
}
