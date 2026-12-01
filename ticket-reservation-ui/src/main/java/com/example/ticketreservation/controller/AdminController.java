package com.example.ticketreservation.controller;

import com.example.ticketreservation.dto.UserUpdateRequest;
import com.example.ticketreservation.model.Event;
import com.example.ticketreservation.model.Reservation;
import com.example.ticketreservation.model.ReservationStatus;
import com.example.ticketreservation.repository.EventRepository;
import com.example.ticketreservation.repository.ReservationRepository;
import com.example.ticketreservation.repository.UserRepository;
import com.example.ticketreservation.service.AuthService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final AuthService authService;
    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final ReservationRepository reservationRepository;

    public AdminController(
            AuthService authService,
            UserRepository userRepository,
            EventRepository eventRepository,
            ReservationRepository reservationRepository) {
        this.authService = authService;
        this.userRepository = userRepository;
        this.eventRepository = eventRepository;
        this.reservationRepository = reservationRepository;
    }

    @GetMapping("/users")
    public List<Map<String, Object>> users() {
        return authService.getAllUsers();
    }

    @PutMapping("/users/{id}")
    public Map<String, Object> updateUser(@PathVariable String id, @RequestBody UserUpdateRequest req) {
        return authService.updateUser(id, req);
    }

    @DeleteMapping("/users/{id}")
    public void deleteUser(@PathVariable String id, Authentication auth) {
        authService.deleteUser(id, auth.getName());
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        List<Event> events = eventRepository.findAll();
        List<Reservation> confirmed = reservationRepository.findAll().stream()
                .filter(r -> r.getStatus() == ReservationStatus.CONFIRMED)
                .toList();
        int ticketsSold = confirmed.stream().mapToInt(Reservation::getSeats).sum();
        BigDecimal revenue = confirmed.stream()
                .map(r -> r.getTotalAmount() != null ? r.getTotalAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return Map.of(
                "usersCount", userRepository.count(),
                "eventsCount", events.size(),
                "ticketsSold", ticketsSold,
                "revenue", revenue
        );
    }
}
