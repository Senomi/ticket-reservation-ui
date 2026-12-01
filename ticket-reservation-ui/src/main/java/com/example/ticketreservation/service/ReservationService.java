package com.example.ticketreservation.service;

import com.example.ticketreservation.dto.ReservationRequest;
import com.example.ticketreservation.dto.ReservationUpdateRequest;
import com.example.ticketreservation.model.Event;
import com.example.ticketreservation.model.Reservation;
import com.example.ticketreservation.model.ReservationStatus;
import com.example.ticketreservation.repository.EventRepository;
import com.example.ticketreservation.repository.ReservationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Service
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final EventRepository eventRepository;

    public ReservationService(ReservationRepository reservationRepository, EventRepository eventRepository) {
        this.reservationRepository = reservationRepository;
        this.eventRepository = eventRepository;
    }

    public Reservation createReservation(ReservationRequest req, String username) {
        if (req.seats() < 1 || req.seats() > 10) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seats per booking must be between 1 and 10");
        }
        Event event = eventRepository.findById(req.eventId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        if (event.getAvailableSeats() < req.seats()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Not enough seats available (" + event.getAvailableSeats() + " left)");
        }

        event.setAvailableSeats(event.getAvailableSeats() - req.seats());
        eventRepository.save(event);

        Reservation res = new Reservation();
        res.setEventId(event.getId());
        res.setEventTitle(event.getTitle());
        res.setUsername(username);
        res.setSeats(req.seats());
        res.setTotalAmount(event.getPrice().multiply(BigDecimal.valueOf(req.seats())));
        res.setStatus(ReservationStatus.CONFIRMED);
        res.setCreatedAt(Instant.now());
        return reservationRepository.save(res);
    }

    public List<Reservation> getMyReservations(String username) {
        return reservationRepository.findByUsername(username);
    }

    public List<Reservation> getReservationsForStaff(Authentication auth) {
        boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return reservationRepository.findAll();
        }
        List<String> ownEventIds = eventRepository.findAll().stream()
                .filter(e -> auth.getName().equals(e.getOrganizerUsername()))
                .map(Event::getId)
                .toList();
        return reservationRepository.findByEventIdIn(ownEventIds);
    }

    public Reservation updateSeats(String id, ReservationUpdateRequest req, Authentication auth) {
        if (req.seats() < 1 || req.seats() > 10) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Seats per booking must be between 1 and 10");
        }
        Reservation res = reservationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found"));
        boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin && !res.getUsername().equals(auth.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only update your own reservation");
        }
        if (res.getStatus() == ReservationStatus.CANCELLED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot update a cancelled reservation");
        }

        Event event = eventRepository.findById(res.getEventId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));

        int delta = req.seats() - res.getSeats();
        if (delta > 0 && event.getAvailableSeats() < delta) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Not enough seats available to increase booking (" + event.getAvailableSeats() + " left)");
        }

        event.setAvailableSeats(event.getAvailableSeats() - delta);
        eventRepository.save(event);

        res.setSeats(req.seats());
        res.setTotalAmount(event.getPrice().multiply(BigDecimal.valueOf(req.seats())));
        return reservationRepository.save(res);
    }

    public void cancelReservation(String id, Authentication auth) {
        Reservation res = reservationRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reservation not found"));
        boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin && !res.getUsername().equals(auth.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only cancel your own reservation");
        }
        if (res.getStatus() != ReservationStatus.CANCELLED) {
            eventRepository.findById(res.getEventId()).ifPresent(event -> {
                event.setAvailableSeats(event.getAvailableSeats() + res.getSeats());
                eventRepository.save(event);
            });
            res.setStatus(ReservationStatus.CANCELLED);
            reservationRepository.save(res);
        }
    }
}
