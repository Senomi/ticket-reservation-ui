package com.example.ticketreservation.dto;

import com.example.ticketreservation.model.Role;

public record RegisterRequest(String username, String fullName, String password, Role role) {}
