package com.trentoviva.backend.controller;

import com.trentoviva.backend.dto.EventDtos.EventRequest;
import com.trentoviva.backend.dto.EventDtos.EventResponse;
import com.trentoviva.backend.model.EventCategory;
import com.trentoviva.backend.service.EventService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping("/events")
    public ResponseEntity<List<EventResponse>> listEvents(
            @RequestParam(required = false) String date,
            @RequestParam(required = false) EventCategory category
    ) {
        return ResponseEntity.ok(eventService.listPublicEvents(date, category));
    }

    @GetMapping("/events/recommended")
    public ResponseEntity<List<EventResponse>> recommendedEvents(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(eventService.getRecommendedEvents(userId));
    }

    @GetMapping("/events/{id}")
    public ResponseEntity<EventResponse> getEvent(@PathVariable Long id) {
        return ResponseEntity.ok(eventService.getEventById(id));
    }

    @PostMapping("/events")
    @PreAuthorize("hasRole('CREATOR')")
    public ResponseEntity<EventResponse> createEvent(
            Authentication auth,
            @Valid @RequestBody EventRequest request
    ) {
        Long creatorId = (Long) auth.getPrincipal();
        return ResponseEntity.status(HttpStatus.CREATED).body(eventService.createEvent(creatorId, request));
    }

    @PutMapping("/events/{id}")
    @PreAuthorize("hasRole('CREATOR')")
    public ResponseEntity<EventResponse> updateEvent(
            @PathVariable Long id,
            Authentication auth,
            @Valid @RequestBody EventRequest request
    ) {
        Long creatorId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(eventService.updateEvent(id, creatorId, request));
    }

    @PostMapping("/users/me/favorites/{eventId}")
    public ResponseEntity<Void> addFavorite(@PathVariable Long eventId, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        eventService.addFavorite(userId, eventId);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @DeleteMapping("/users/me/favorites/{eventId}")
    public ResponseEntity<Void> removeFavorite(@PathVariable Long eventId, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        eventService.removeFavorite(userId, eventId);
        return ResponseEntity.noContent().build();
    }
}
