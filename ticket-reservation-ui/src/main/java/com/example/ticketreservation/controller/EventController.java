package com.example.ticketreservation.controller;

import com.example.ticketreservation.dto.EventRequest;
import com.example.ticketreservation.model.Event;
import com.example.ticketreservation.service.EventService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {
    private final EventService eventService;
    public EventController(EventService eventService) { this.eventService = eventService; }

    @GetMapping
    public List<Event> list(@RequestParam(required = false) String keyword) {
        return eventService.listEvents(keyword);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','ORGANIZER')")
    public Event create(@RequestBody EventRequest req, Authentication auth) {
        return eventService.createEvent(req, auth.getName());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','ORGANIZER')")
    public Event update(@PathVariable String id, @RequestBody EventRequest req, Authentication auth) {
        return eventService.updateEvent(id, req, auth);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable String id) {
        eventService.deleteEvent(id);
    }
}
