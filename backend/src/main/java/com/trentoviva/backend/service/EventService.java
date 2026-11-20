package com.trentoviva.backend.service;

import com.trentoviva.backend.dto.EventDtos.EventRequest;
import com.trentoviva.backend.dto.EventDtos.EventResponse;
import com.trentoviva.backend.exception.ApiException;
import com.trentoviva.backend.model.*;
import com.trentoviva.backend.repository.BookingRepository;
import com.trentoviva.backend.repository.EventRepository;
import com.trentoviva.backend.repository.SpaceRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class EventService {

    private final EventRepository eventRepository;
    private final BookingRepository bookingRepository;
    private final SpaceRepository spaceRepository;

    public EventService(
            EventRepository eventRepository,
            BookingRepository bookingRepository,
            SpaceRepository spaceRepository
    ) {
        this.eventRepository = eventRepository;
        this.bookingRepository = bookingRepository;
        this.spaceRepository = spaceRepository;
    }

    @Transactional
    public EventResponse createEvent(Long creatorId, EventRequest req) {
        Booking booking = bookingRepository.findById(req.bookingId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Booking not found"));

        if (!booking.getCreatorId().equals(creatorId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only the booking creator can publish an event");
        }

        if (booking.getStatus() != BookingStatus.PAID && booking.getStatus() != BookingStatus.COMPLETED) {
            throw new ApiException(HttpStatus.CONFLICT, "BOOKING_NOT_PAID", "Booking must be PAID before publishing an event");
        }

        Event event = new Event();
        event.setBookingId(booking.getId());
        event.setCreatorId(creatorId);
        event.setSpaceId(booking.getSpaceId());
        event.setTitle(req.title().trim());
        event.setDescription(req.description().trim());
        event.setCategory(req.category());
        event.setOpeningHours(req.openingHours().trim());
        event.setCoverImageUrl(req.coverImageUrl());
        event.setActive(true);

        try {
            Event saved = eventRepository.save(event);
            return toResponse(saved);
        } catch (DataIntegrityViolationException e) {
            throw new ApiException(HttpStatus.CONFLICT, "EVENT_ALREADY_EXISTS", "An event is already published for this booking");
        }
    }

    @Transactional
    public EventResponse updateEvent(Long eventId, Long creatorId, EventRequest req) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Event not found"));

        if (!event.getCreatorId().equals(creatorId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Only the event creator can update this event");
        }

        event.setTitle(req.title().trim());
        event.setDescription(req.description().trim());
        event.setCategory(req.category());
        event.setOpeningHours(req.openingHours().trim());
        if (req.coverImageUrl() != null) {
            event.setCoverImageUrl(req.coverImageUrl());
        }

        eventRepository.update(event);
        return toResponse(event);
    }

    public List<EventResponse> listPublicEvents(String date, EventCategory category) {
        return eventRepository.findActiveEvents(date, category)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public EventResponse getEventById(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Event not found"));
        return toResponse(event);
    }

    public List<EventResponse> getRecommendedEvents(Long userId) {
        List<Event> activeEvents = eventRepository.findActiveEvents(null, null);
        Map<EventCategory, Integer> catWeights = eventRepository.findFavoriteCategoryWeights(userId);
        Set<String> favNeighborhoods = eventRepository.findFavoriteNeighborhoods(userId);
        Set<Long> alreadyFavorited = eventRepository.findFavoriteEventIds(userId);

        if (catWeights.isEmpty() && favNeighborhoods.isEmpty()) {
            return activeEvents.stream().limit(10).map(this::toResponse).toList();
        }

        return activeEvents.stream()
                .sorted((a, b) -> Integer.compare(
                        scoreEvent(b, catWeights, favNeighborhoods, alreadyFavorited),
                        scoreEvent(a, catWeights, favNeighborhoods, alreadyFavorited)
                ))
                .limit(10)
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public void addFavorite(Long userId, Long eventId) {
        eventRepository.findById(eventId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Event not found"));
        eventRepository.addFavorite(userId, eventId);
    }

    @Transactional
    public void removeFavorite(Long userId, Long eventId) {
        eventRepository.removeFavorite(userId, eventId);
    }

    private int scoreEvent(
            Event e,
            Map<EventCategory, Integer> catWeights,
            Set<String> favNeighborhoods,
            Set<Long> alreadyFavorited
    ) {
        int score = catWeights.getOrDefault(e.getCategory(), 0) * 10;
        Space space = spaceRepository.findById(e.getSpaceId()).orElse(null);
        if (space != null && space.getNeighborhood() != null) {
            if (favNeighborhoods.contains(space.getNeighborhood().trim().toLowerCase())) {
                score += 5;
            }
        }
        if (!alreadyFavorited.contains(e.getId())) {
            score += 3;
        }
        return score;
    }

    private EventResponse toResponse(Event e) {
        Space space = spaceRepository.findById(e.getSpaceId()).orElse(null);
        Booking booking = bookingRepository.findById(e.getBookingId()).orElse(null);

        return new EventResponse(
                e.getId(),
                e.getBookingId(),
                e.getSpaceId(),
                e.getTitle(),
                e.getDescription(),
                e.getCategory(),
                e.getOpeningHours(),
                e.getCoverImageUrl(),
                space != null ? space.getAddress() : "",
                space != null ? space.getLatitude() : 0.0,
                space != null ? space.getLongitude() : 0.0,
                booking != null ? booking.getStartDate() : null,
                booking != null ? booking.getEndDate() : null,
                e.isActive()
        );
    }
}
