package edu.lmu.unified.event;

import edu.lmu.unified.student.StudentInterestService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EventRecommendationServiceTest {

    private EventController eventController;
    private StudentInterestService interestService;
    private EventRecommendationService recommendationService;

    private static final String STUDENT_ONE =
            "student-one@lion.lmu.edu";

    private static final String STUDENT_TWO =
            "student-two@lion.lmu.edu";

    @BeforeEach
    void setup() {
        eventController = mock(EventController.class);
        interestService = mock(StudentInterestService.class);

        Clock fixedClock = Clock.fixed(
                Instant.parse("2026-11-29T18:00:00Z"),
                ZoneOffset.UTC
        );

        recommendationService = new EventRecommendationService(
                eventController,
                interestService,
                fixedClock
        );
    }

    private Event createEvent(
            Long id,
            String category,
            String date,
            String time,
            String status
    ) {
        return new Event(
                id,
                "Test Event " + id,
                "Test event description",
                date,
                time,
                "University Hall",
                category,
                "Test Organizer",
                status
        );
    }

    @Test
    void shouldReturnEmptyRecommendationsWhenNoInterests() {
        when(interestService.getInterests(STUDENT_ONE))
                .thenReturn(List.of());

        assertTrue(
                recommendationService
                        .getRecommendedEvents(STUDENT_ONE)
                        .isEmpty()
        );

        verifyNoInteractions(eventController);
    }

    @Test
    void shouldRecommendEventsMatchingStudentInterests() {
        Event technologyEvent = createEvent(
                1L, "Technology", "2026-12-05",
                "2:00 PM", "APPROVED"
        );

        Event sportsEvent = createEvent(
                2L, "Sports", "2026-12-06",
                "3:00 PM", "APPROVED"
        );

        when(interestService.getInterests(STUDENT_ONE))
                .thenReturn(List.of("Technology"));

        when(eventController.getAllEvents())
                .thenReturn(List.of(technologyEvent, sportsEvent));

        assertEquals(
                List.of(technologyEvent),
                recommendationService.getRecommendedEvents(STUDENT_ONE)
        );
    }

    @Test
    void shouldMatchMultipleInterestCategories() {
        Event technologyEvent = createEvent(
                1L, "Technology", "2026-12-05",
                "2:00 PM", "APPROVED"
        );

        Event careerEvent = createEvent(
                2L, "Career", "2026-12-06",
                "3:00 PM", "APPROVED"
        );

        Event sportsEvent = createEvent(
                3L, "Sports", "2026-12-07",
                "4:00 PM", "APPROVED"
        );

        when(interestService.getInterests(STUDENT_ONE))
                .thenReturn(List.of("Technology", "Career"));

        when(eventController.getAllEvents())
                .thenReturn(List.of(
                        technologyEvent,
                        careerEvent,
                        sportsEvent
                ));

        assertEquals(
                List.of(technologyEvent, careerEvent),
                recommendationService.getRecommendedEvents(STUDENT_ONE)
        );
    }

    @Test
    void shouldExcludePastEvents() {
        Event pastEvent = createEvent(
                1L, "Technology", "2026-11-28",
                "2:00 PM", "APPROVED"
        );

        Event futureEvent = createEvent(
                2L, "Technology", "2026-12-05",
                "2:00 PM", "APPROVED"
        );

        when(interestService.getInterests(STUDENT_ONE))
                .thenReturn(List.of("Technology"));

        when(eventController.getAllEvents())
                .thenReturn(List.of(pastEvent, futureEvent));

        assertEquals(
                List.of(futureEvent),
                recommendationService.getRecommendedEvents(STUDENT_ONE)
        );
    }

    @Test
    void shouldExcludeEventsAlreadyStartedToday() {
        Event earlierEvent = createEvent(
                1L, "Technology", "2026-11-29",
                "9:00 AM", "APPROVED"
        );

        Event laterEvent = createEvent(
                2L, "Technology", "2026-11-29",
                "11:00 AM", "APPROVED"
        );

        when(interestService.getInterests(STUDENT_ONE))
                .thenReturn(List.of("Technology"));

        when(eventController.getAllEvents())
                .thenReturn(List.of(earlierEvent, laterEvent));

        assertEquals(
                List.of(laterEvent),
                recommendationService.getRecommendedEvents(STUDENT_ONE)
        );
    }

    @Test
    void shouldExcludeNonPublicEvents() {
        Event approvedEvent = createEvent(
                1L, "Technology", "2026-12-05",
                "2:00 PM", "APPROVED"
        );

        Event pendingEvent = createEvent(
                2L, "Technology", "2026-12-05",
                "2:00 PM", "PENDING"
        );

        Event rejectedEvent = createEvent(
                3L, "Technology", "2026-12-05",
                "2:00 PM", "REJECTED"
        );

        Event unavailableEvent = createEvent(
                4L, "Technology", "2026-12-05",
                "2:00 PM", "UNAVAILABLE"
        );

        Event cancelledEvent = createEvent(
                5L, "Technology", "2026-12-05",
                "2:00 PM", "CANCELLED"
        );

        when(interestService.getInterests(STUDENT_ONE))
                .thenReturn(List.of("Technology"));

        when(eventController.getAllEvents())
                .thenReturn(List.of(
                        approvedEvent,
                        pendingEvent,
                        rejectedEvent,
                        unavailableEvent,
                        cancelledEvent
                ));

        assertEquals(
                List.of(approvedEvent),
                recommendationService.getRecommendedEvents(STUDENT_ONE)
        );
    }

    @Test
    void shouldIncludeActivePublicEvents() {
        Event activeEvent = createEvent(
                1L, "Technology", "2026-12-05",
                "2:00 PM", "ACTIVE"
        );

        when(interestService.getInterests(STUDENT_ONE))
                .thenReturn(List.of("Technology"));

        when(eventController.getAllEvents())
                .thenReturn(List.of(activeEvent));

        assertEquals(
                List.of(activeEvent),
                recommendationService.getRecommendedEvents(STUDENT_ONE)
        );
    }

    @Test
    void shouldReturnEmptyWhenNoEventsMatchInterests() {
        Event sportsEvent = createEvent(
                1L, "Sports", "2026-12-05",
                "2:00 PM", "APPROVED"
        );

        when(interestService.getInterests(STUDENT_ONE))
                .thenReturn(List.of("Technology"));

        when(eventController.getAllEvents())
                .thenReturn(List.of(sportsEvent));

        assertTrue(
                recommendationService
                        .getRecommendedEvents(STUDENT_ONE)
                        .isEmpty()
        );
    }

    @Test
    void shouldSortRecommendationsChronologically() {
        Event laterDate = createEvent(
                1L, "Technology", "2026-12-06",
                "9:00 AM", "APPROVED"
        );

        Event laterTime = createEvent(
                2L, "Technology", "2026-12-05",
                "3:00 PM", "APPROVED"
        );

        Event earliestEvent = createEvent(
                3L, "Technology", "2026-12-05",
                "9:00 AM", "APPROVED"
        );

        when(interestService.getInterests(STUDENT_ONE))
                .thenReturn(List.of("Technology"));

        when(eventController.getAllEvents())
                .thenReturn(List.of(
                        laterDate,
                        laterTime,
                        earliestEvent
                ));

        assertEquals(
                List.of(earliestEvent, laterTime, laterDate),
                recommendationService.getRecommendedEvents(STUDENT_ONE)
        );
    }

    @Test
    void shouldSortSameDateAndTimeByEventId() {
        Event firstEvent = createEvent(
                1L, "Technology", "2026-12-05",
                "2:00 PM", "APPROVED"
        );

        Event secondEvent = createEvent(
                2L, "Technology", "2026-12-05",
                "2:00 PM", "APPROVED"
        );

        when(interestService.getInterests(STUDENT_ONE))
                .thenReturn(List.of("Technology"));

        when(eventController.getAllEvents())
                .thenReturn(List.of(secondEvent, firstEvent));

        assertEquals(
                List.of(firstEvent, secondEvent),
                recommendationService.getRecommendedEvents(STUDENT_ONE)
        );
    }

    @Test
    void shouldMatchCategoriesIgnoringCaseAndWhitespace() {
        Event technologyEvent = createEvent(
                1L, " technology ", "2026-12-05",
                "2:00 PM", "APPROVED"
        );

        when(interestService.getInterests(STUDENT_ONE))
                .thenReturn(List.of("Technology"));

        when(eventController.getAllEvents())
                .thenReturn(List.of(technologyEvent));

        assertEquals(
                List.of(technologyEvent),
                recommendationService.getRecommendedEvents(STUDENT_ONE)
        );
    }

    @Test
    void shouldExcludeEventsWithInvalidDatesOrTimes() {
        Event invalidDate = createEvent(
                1L, "Technology", "invalid-date",
                "2:00 PM", "APPROVED"
        );

        Event invalidTime = createEvent(
                2L, "Technology", "2026-12-05",
                "invalid-time", "APPROVED"
        );

        Event missingDate = createEvent(
                3L, "Technology", null,
                "2:00 PM", "APPROVED"
        );

        Event missingTime = createEvent(
                4L, "Technology", "2026-12-05",
                null, "APPROVED"
        );

        Event validEvent = createEvent(
                5L, "Technology", "2026-12-05",
                "2:00 PM", "APPROVED"
        );

        when(interestService.getInterests(STUDENT_ONE))
                .thenReturn(List.of("Technology"));

        when(eventController.getAllEvents())
                .thenReturn(List.of(
                        invalidDate,
                        invalidTime,
                        missingDate,
                        missingTime,
                        validEvent
                ));

        assertEquals(
                List.of(validEvent),
                recommendationService.getRecommendedEvents(STUDENT_ONE)
        );
    }

    @Test
    void shouldSupportTwentyFourHourTimeFormat() {
        Event event = createEvent(
                1L, "Technology", "2026-12-05",
                "14:30", "APPROVED"
        );

        when(interestService.getInterests(STUDENT_ONE))
                .thenReturn(List.of("Technology"));

        when(eventController.getAllEvents())
                .thenReturn(List.of(event));

        assertEquals(
                List.of(event),
                recommendationService.getRecommendedEvents(STUDENT_ONE)
        );
    }

    @Test
    void shouldProvideStudentSpecificRecommendations() {
        Event technologyEvent = createEvent(
                1L, "Technology", "2026-12-05",
                "2:00 PM", "APPROVED"
        );

        Event sportsEvent = createEvent(
                2L, "Sports", "2026-12-06",
                "3:00 PM", "APPROVED"
        );

        when(interestService.getInterests(STUDENT_ONE))
                .thenReturn(List.of("Technology"));

        when(interestService.getInterests(STUDENT_TWO))
                .thenReturn(List.of("Sports"));

        when(eventController.getAllEvents())
                .thenReturn(List.of(technologyEvent, sportsEvent));

        assertEquals(
                List.of(technologyEvent),
                recommendationService.getRecommendedEvents(STUDENT_ONE)
        );

        assertEquals(
                List.of(sportsEvent),
                recommendationService.getRecommendedEvents(STUDENT_TWO)
        );
    }

    @Test
    void shouldUpdateRecommendationsWhenInterestsChange() {
        Event technologyEvent = createEvent(
                1L, "Technology", "2026-12-05",
                "2:00 PM", "APPROVED"
        );

        Event sportsEvent = createEvent(
                2L, "Sports", "2026-12-06",
                "3:00 PM", "APPROVED"
        );

        when(interestService.getInterests(STUDENT_ONE))
                .thenReturn(
                        List.of("Technology"),
                        List.of("Sports")
                );

        when(eventController.getAllEvents())
                .thenReturn(List.of(technologyEvent, sportsEvent));

        assertEquals(
                List.of(technologyEvent),
                recommendationService.getRecommendedEvents(STUDENT_ONE)
        );

        assertEquals(
                List.of(sportsEvent),
                recommendationService.getRecommendedEvents(STUDENT_ONE)
        );
    }

    @Test
    void shouldExcludeEventsWithMissingCategory() {
        Event event = createEvent(
                1L, null, "2026-12-05",
                "2:00 PM", "APPROVED"
        );

        when(interestService.getInterests(STUDENT_ONE))
                .thenReturn(List.of("Technology"));

        when(eventController.getAllEvents())
                .thenReturn(List.of(event));

        assertTrue(
                recommendationService
                        .getRecommendedEvents(STUDENT_ONE)
                        .isEmpty()
        );
    }
}