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
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    public ResponseEntity<List<EventResponse>> listEvents(
            @RequestParam(required = false) EventCategory category,
            @RequestParam(required = false) String neighborhood,
            @RequestParam(required = false) String q
    ) {
        return ResponseEntity.ok(eventService.listPublicEvents(category, neighborhood, q));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EventResponse> getEvent(@PathVariable Long id) {
        return ResponseEntity.ok(eventService.getEventById(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('CREATOR')")
    public ResponseEntity<EventResponse> createEvent(
            Authentication auth,
            @Valid @RequestBody EventRequest request
    ) {
        Long creatorId = (Long) auth.getPrincipal();
        return ResponseEntity.status(HttpStatus.CREATED).body(eventService.createEvent(creatorId, request));
    }

    @GetMapping("/favorites")
    public ResponseEntity<List<EventResponse>> listFavorites(Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        return ResponseEntity.ok(eventService.listFavorites(userId));
    }

    @PostMapping("/{id}/favorite")
    public ResponseEntity<Void> addFavorite(@PathVariable Long id, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        eventService.addFavorite(userId, id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/favorite")
    public ResponseEntity<Void> removeFavorite(@PathVariable Long id, Authentication auth) {
        Long userId = (Long) auth.getPrincipal();
        eventService.removeFavorite(userId, id);
        return ResponseEntity.noContent().build();
    }
}
