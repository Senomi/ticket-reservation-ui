package com.example.ticketreservation.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventRequest(
    String title,
    String venue,
    String description,
    LocalDateTime eventDate,
    int totalSeats,
    BigDecimal price
) {}
