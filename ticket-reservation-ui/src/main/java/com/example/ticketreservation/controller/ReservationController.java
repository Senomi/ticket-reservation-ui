package com.example.ticketreservation.controller;

import com.example.ticketreservation.dto.ReservationRequest;
import com.example.ticketreservation.dto.ReservationUpdateRequest;
import com.example.ticketreservation.model.Reservation;
import com.example.ticketreservation.service.ReservationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {
    private final ReservationService reservationService;
    public ReservationController(ReservationService reservationService) { this.reservationService = reservationService; }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    public Reservation create(@RequestBody ReservationRequest req, Authentication auth) {
        return reservationService.createReservation(req, auth.getName());
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('CUSTOMER')")
    public List<Reservation> my(Authentication auth) {
        return reservationService.getMyReservations(auth.getName());
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','ORGANIZER')")
    public List<Reservation> allForStaff(Authentication auth) {
        return reservationService.getReservationsForStaff(auth);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public Reservation update(@PathVariable String id, @RequestBody ReservationUpdateRequest req, Authentication auth) {
        return reservationService.updateSeats(id, req, auth);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public void cancel(@PathVariable String id, Authentication auth) {
        reservationService.cancelReservation(id, auth);
    }
}
