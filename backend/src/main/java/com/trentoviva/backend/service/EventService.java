package com.trentoviva.backend.service;

import com.trentoviva.backend.dto.EventDtos.EventRequest;
import com.trentoviva.backend.dto.EventDtos.EventResponse;
import com.trentoviva.backend.exception.ApiException;
import com.trentoviva.backend.model.*;
import com.trentoviva.backend.repository.BookingRepository;
import com.trentoviva.backend.repository.EventRepository;
import com.trentoviva.backend.repository.SpaceRepository;
import com.trentoviva.backend.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EventService {

    private final EventRepository eventRepository;
    private final BookingRepository bookingRepository;
    private final SpaceRepository spaceRepository;
    private final UserRepository userRepository;

    public EventService(
            EventRepository eventRepository,
            BookingRepository bookingRepository,
            SpaceRepository spaceRepository,
            UserRepository userRepository
    ) {
        this.eventRepository = eventRepository;
        this.bookingRepository = bookingRepository;
        this.spaceRepository = spaceRepository;
        this.userRepository = userRepository;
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

    public List<EventResponse> listPublicEvents(EventCategory category, String neighborhood, String queryText) {
        return eventRepository.findActiveEvents(category, neighborhood, queryText)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public EventResponse getEventById(Long eventId) {
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Event not found"));
        return toResponse(event);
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

    public List<EventResponse> listFavorites(Long userId) {
        return eventRepository.findFavoritesByUserId(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private EventResponse toResponse(Event e) {
        User creator = userRepository.findById(e.getCreatorId()).orElse(null);
        Space space = spaceRepository.findById(e.getSpaceId()).orElse(null);
        Booking booking = bookingRepository.findById(e.getBookingId()).orElse(null);

        return new EventResponse(
                e.getId(),
                e.getBookingId(),
                e.getCreatorId(),
                creator != null ? creator.getFullName() : "Creator",
                e.getSpaceId(),
                space != null ? space.getTitle() : "Spazio TrentoViva",
                space != null ? space.getAddress() : "",
                space != null ? space.getNeighborhood() : "",
                booking != null ? booking.getStartDate() : null,
                booking != null ? booking.getEndDate() : null,
                e.getTitle(),
                e.getDescription(),
                e.getCategory(),
                e.getOpeningHours(),
                e.getCoverImageUrl(),
                e.isActive()
        );
    }
}
