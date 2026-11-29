package edu.lmu.unified.event;

import edu.lmu.unified.student.StudentInterestService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class EventRecommendationService {

    private final EventController eventController;
    private final StudentInterestService interestService;
    private final Clock clock;

    private static final ZoneId CAMPUS_ZONE =
            ZoneId.of("America/Los_Angeles");

    private static final DateTimeFormatter EVENT_TIME_FORMAT =
            DateTimeFormatter.ofPattern(
                    "h:mm a",
                    Locale.US
            );

    @Autowired
    public EventRecommendationService(
            EventController eventController,
            StudentInterestService interestService
    ) {
        this(
                eventController,
                interestService,
                Clock.system(CAMPUS_ZONE)
        );
    }

    // Constructor supporting deterministic automated tests.
    public EventRecommendationService(
            EventController eventController,
            StudentInterestService interestService,
            Clock clock
    ) {
        this.eventController = eventController;
        this.interestService = interestService;
        this.clock = clock.withZone(CAMPUS_ZONE);
    }

    // SCRUM-30 - Retrieve personalized event recommendations.
    public List<Event> getRecommendedEvents(
            String studentEmail
    ) {
        List<String> interests =
                interestService.getInterests(studentEmail);

        if (interests.isEmpty()) {
            return List.of();
        }

        LocalDateTime now = LocalDateTime.now(clock);

        return eventController.getAllEvents()
                .stream()
                .filter(this::isPublicEvent)
                .filter(event ->
                        matchesInterests(event, interests)
                )
                .map(event ->
                        parseEventDateTime(event)
                                .map(dateTime ->
                                        new ScheduledEvent(
                                                event,
                                                dateTime
                                        )
                                )
                )
                .flatMap(Optional::stream)
                .filter(scheduledEvent ->
                        !scheduledEvent.dateTime().isBefore(now)
                )
                .sorted(
                        Comparator.comparing(
                                ScheduledEvent::dateTime
                        ).thenComparing(
                                scheduledEvent ->
                                        scheduledEvent.event().id()
                        )
                )
                .map(ScheduledEvent::event)
                .toList();
    }

    // Only active and approved public events are eligible.
    private boolean isPublicEvent(Event event) {
        return "ACTIVE".equals(event.status())
                || "APPROVED".equals(event.status());
    }

    // Match event categories against student interests.
    private boolean matchesInterests(
            Event event,
            List<String> interests
    ) {
        if (event.category() == null) {
            return false;
        }

        return interests.stream()
                .anyMatch(interest ->
                        interest.equalsIgnoreCase(
                                event.category().trim()
                        )
                );
    }

    // Parse event date and time safely.
    private Optional<LocalDateTime> parseEventDateTime(
            Event event
    ) {
        if (event.date() == null || event.time() == null) {
            return Optional.empty();
        }

        try {
            LocalDate date = LocalDate.parse(
                    event.date().trim()
            );

            String timeValue = event.time()
                    .trim()
                    .toUpperCase(Locale.US);

            LocalTime time;

            try {
                time = LocalTime.parse(
                        timeValue,
                        EVENT_TIME_FORMAT
                );
            } catch (DateTimeParseException exception) {
                time = LocalTime.parse(timeValue);
            }

            return Optional.of(
                    LocalDateTime.of(date, time)
            );

        } catch (DateTimeParseException exception) {
            return Optional.empty();
        }
    }

    // Internal representation for chronological sorting.
    private record ScheduledEvent(
            Event event,
            LocalDateTime dateTime
    ) {}
}