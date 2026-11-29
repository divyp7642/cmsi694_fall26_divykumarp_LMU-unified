package edu.lmu.unified.event;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SavedEventRetrievalTest {

    private SavedEventRepository repository;

    private EventController eventController;

    private SavedEventService service;

    private static final String STUDENT_EMAIL =
            "student@lion.lmu.edu";

    private static final String SECOND_STUDENT_EMAIL =
            "anotherstudent@lion.lmu.edu";

    @BeforeEach
    void setUp() {

        repository = mock(SavedEventRepository.class);

        eventController = mock(EventController.class);

        service = new SavedEventService(
                repository,
                eventController
        );
    }

    private Event createEvent(
            Long id,
            String title,
            String date,
            String status
    ) {
        return new Event(
                id,
                title,
                "Test event description",
                date,
                "2:00 PM",
                "University Hall",
                "Technology",
                "LMU Tech Club",
                status
        );
    }

    // SCRUM-29 - Test 1:
    // Retrieve complete saved event details.
    @Test
    void shouldRetrieveCompleteSavedEventDetails() {

        Event firstEvent = createEvent(
                1L,
                "Career Fair",
                "2026-12-15",
                "ACTIVE"
        );

        Event secondEvent = createEvent(
                5L,
                "Technology Workshop",
                "2026-12-16",
                "APPROVED"
        );

        when(repository.getSavedEventIds(STUDENT_EMAIL))
                .thenReturn(List.of(1L, 5L));

        when(eventController.getAllEvents())
                .thenReturn(List.of(
                        firstEvent,
                        secondEvent
                ));

        List<Event> result =
                service.getSavedEvents(STUDENT_EMAIL);

        assertEquals(2, result.size());

        assertEquals(
                List.of(firstEvent, secondEvent),
                result
        );

        assertEquals("Career Fair", result.get(0).title());

        assertEquals("2026-12-15", result.get(0).date());

        assertEquals("2:00 PM", result.get(0).time());

        assertEquals(
                "University Hall",
                result.get(0).location()
        );

        assertEquals(
                "Technology",
                result.get(0).category()
        );

        verify(repository)
                .getSavedEventIds(STUDENT_EMAIL);
    }

    // SCRUM-29 - Test 2:
    // Return an empty list when no events are saved.
    @Test
    void shouldReturnEmptyListWhenNoEventsAreSaved() {

        when(repository.getSavedEventIds(STUDENT_EMAIL))
                .thenReturn(List.of());

        List<Event> result =
                service.getSavedEvents(STUDENT_EMAIL);

        assertNotNull(result);

        assertTrue(result.isEmpty());

        verify(repository)
                .getSavedEventIds(STUDENT_EMAIL);

        verifyNoInteractions(eventController);
    }

    // SCRUM-29 - Test 3:
    // Exclude events that the student has not saved.
    @Test
    void shouldExcludeUnsavedEvents() {

        Event savedEvent = createEvent(
                1L,
                "Saved Event",
                "2026-12-15",
                "ACTIVE"
        );

        Event unsavedEvent = createEvent(
                2L,
                "Unsaved Event",
                "2026-12-16",
                "APPROVED"
        );

        when(repository.getSavedEventIds(STUDENT_EMAIL))
                .thenReturn(List.of(1L));

        when(eventController.getAllEvents())
                .thenReturn(List.of(
                        savedEvent,
                        unsavedEvent
                ));

        List<Event> result =
                service.getSavedEvents(STUDENT_EMAIL);

        assertEquals(1, result.size());

        assertEquals(savedEvent, result.get(0));

        assertFalse(
                result.stream()
                        .anyMatch(event ->
                                event.id().equals(2L)
                        )
        );
    }

    // SCRUM-29 - Test 4:
    // Exclude saved events that are no longer public.
    @Test
    void shouldExcludeUnavailableSavedEvents() {

        Event availableEvent = createEvent(
                1L,
                "Available Event",
                "2026-12-15",
                "ACTIVE"
        );

        when(repository.getSavedEventIds(STUDENT_EMAIL))
                .thenReturn(List.of(1L, 999L));

        when(eventController.getAllEvents())
                .thenReturn(List.of(availableEvent));

        List<Event> result =
                service.getSavedEvents(STUDENT_EMAIL);

        assertEquals(1, result.size());

        assertEquals(availableEvent, result.get(0));

        assertFalse(
                result.stream()
                        .anyMatch(event ->
                                event.id().equals(999L)
                        )
        );
    }

    // SCRUM-29 - Test 5:
    // Retain past saved events that remain public.
    @Test
    void shouldRetainPastSavedEvents() {

        String pastDate =
                LocalDate.now()
                        .minusDays(10)
                        .toString();

        Event pastEvent = createEvent(
                1L,
                "Past Campus Event",
                pastDate,
                "ACTIVE"
        );

        when(repository.getSavedEventIds(STUDENT_EMAIL))
                .thenReturn(List.of(1L));

        when(eventController.getAllEvents())
                .thenReturn(List.of(pastEvent));

        List<Event> result =
                service.getSavedEvents(STUDENT_EMAIL);

        assertEquals(1, result.size());

        assertEquals(pastEvent, result.get(0));

        assertTrue(
                LocalDate.parse(result.get(0).date())
                        .isBefore(LocalDate.now())
        );
    }

    // SCRUM-29 - Test 6:
    // Retrieve only the requested student's saved events.
    @Test
    void shouldIsolateSavedEventsBetweenStudents() {

        Event firstEvent = createEvent(
                1L,
                "First Student Event",
                "2026-12-15",
                "ACTIVE"
        );

        Event secondEvent = createEvent(
                2L,
                "Second Student Event",
                "2026-12-16",
                "APPROVED"
        );

        when(repository.getSavedEventIds(STUDENT_EMAIL))
                .thenReturn(List.of(1L));

        when(repository.getSavedEventIds(SECOND_STUDENT_EMAIL))
                .thenReturn(List.of(2L));

        when(eventController.getAllEvents())
                .thenReturn(List.of(
                        firstEvent,
                        secondEvent
                ));

        List<Event> firstStudentEvents =
                service.getSavedEvents(STUDENT_EMAIL);

        List<Event> secondStudentEvents =
                service.getSavedEvents(SECOND_STUDENT_EMAIL);

        assertEquals(
                List.of(firstEvent),
                firstStudentEvents
        );

        assertEquals(
                List.of(secondEvent),
                secondStudentEvents
        );

        assertFalse(
                firstStudentEvents.contains(secondEvent)
        );

        assertFalse(
                secondStudentEvents.contains(firstEvent)
        );

        verify(repository)
                .getSavedEventIds(STUDENT_EMAIL);

        verify(repository)
                .getSavedEventIds(SECOND_STUDENT_EMAIL);
    }
}