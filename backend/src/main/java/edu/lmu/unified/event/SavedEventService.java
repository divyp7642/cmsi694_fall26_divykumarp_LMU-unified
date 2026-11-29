package edu.lmu.unified.event;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class SavedEventService {

    private final SavedEventRepository repository;
    private final EventController eventController;

    public SavedEventService(
            SavedEventRepository repository,
            EventController eventController
    ) {
        this.repository = repository;
        this.eventController = eventController;
    }

    // SCRUM-28 - Save a publicly available event.
    public boolean saveEvent(
            Long eventId,
            String studentEmail
    ) {
        validatePublicEvent(eventId);

        return repository.saveEvent(
                eventId,
                studentEmail
        );
    }

    // SCRUM-28 - Remove an event from saved events.
    public boolean removeSavedEvent(
            Long eventId,
            String studentEmail
    ) {
        return repository.removeSavedEvent(
                eventId,
                studentEmail
        );
    }

    // SCRUM-28 - Check whether an event is saved.
    public boolean isEventSaved(
            Long eventId,
            String studentEmail
    ) {
        return repository.isEventSaved(
                eventId,
                studentEmail
        );
    }

    // SCRUM-28 - Retrieve saved event IDs.
    public List<Long> getSavedEventIds(
            String studentEmail
    ) {
        return repository.getSavedEventIds(
                studentEmail
        );
    }

    // SCRUM-29 - Retrieve full details of a student's saved events.
    public List<Event> getSavedEvents(
            String studentEmail
    ) {
        Set<Long> savedEventIds = new HashSet<>(
                repository.getSavedEventIds(studentEmail)
        );

        if (savedEventIds.isEmpty()) {
            return List.of();
        }

        return eventController.getAllEvents()
                .stream()
                .filter(event ->
                        savedEventIds.contains(event.id())
                )
                .toList();
    }

    // Validate that an event exists and is publicly available.
    private void validatePublicEvent(Long eventId) {
        boolean exists = eventController.getAllEvents()
                .stream()
                .anyMatch(event ->
                        event.id().equals(eventId)
                );

        if (!exists) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Event is unavailable or does not exist."
            );
        }
    }
}