package com.example.ticketreservation.service;

import com.example.ticketreservation.dto.EventRequest;
import com.example.ticketreservation.model.Event;
import com.example.ticketreservation.model.ReservationStatus;
import com.example.ticketreservation.repository.EventRepository;
import com.example.ticketreservation.repository.ReservationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class EventService {

    private final EventRepository eventRepository;
    private final ReservationRepository reservationRepository;

    public EventService(EventRepository eventRepository, ReservationRepository reservationRepository) {
        this.eventRepository = eventRepository;
        this.reservationRepository = reservationRepository;
    }

    public List<Event> listEvents(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return eventRepository.findAll();
        }
        return eventRepository.findByTitleContainingIgnoreCaseOrVenueContainingIgnoreCase(keyword.trim(), keyword.trim());
    }

    public Event createEvent(EventRequest req, String organizerUsername) {
        if (req.totalSeats() < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Total seats must be at least 1");
        }
        Event event = new Event();
        event.setTitle(req.title());
        event.setVenue(req.venue());
        event.setDescription(req.description());
        event.setEventDate(req.eventDate());
        event.setOrganizerUsername(organizerUsername);
        event.setTotalSeats(req.totalSeats());
        event.setAvailableSeats(req.totalSeats());
        event.setPrice(req.price());
        return eventRepository.save(event);
    }

    public Event updateEvent(String id, EventRequest req, Authentication auth) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin && !event.getOrganizerUsername().equals(auth.getName())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only edit your own events");
        }
        int bookedSeats = event.getTotalSeats() - event.getAvailableSeats();
        if (req.totalSeats() > 0 && req.totalSeats() < bookedSeats) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Total seats cannot be less than already booked seats");
        }
        if (req.title() != null && !req.title().isBlank()) event.setTitle(req.title());
        if (req.venue() != null && !req.venue().isBlank()) event.setVenue(req.venue());
        if (req.description() != null) event.setDescription(req.description());
        if (req.eventDate() != null) event.setEventDate(req.eventDate());
        if (req.price() != null) event.setPrice(req.price());
        if (req.totalSeats() > 0) {
            event.setTotalSeats(req.totalSeats());
            event.setAvailableSeats(req.totalSeats() - bookedSeats);
        }
        return eventRepository.save(event);
    }

    public void deleteEvent(String id) {
        if (!eventRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found");
        }
        if (reservationRepository.existsByEventIdAndStatus(id, ReservationStatus.CONFIRMED)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot delete event while confirmed reservations exist");
        }
        eventRepository.deleteById(id);
    }
}
