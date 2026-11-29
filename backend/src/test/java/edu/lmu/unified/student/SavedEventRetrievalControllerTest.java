package edu.lmu.unified.student;

import edu.lmu.unified.auth.AuthorizationService;
import edu.lmu.unified.auth.UserRole;
import edu.lmu.unified.event.Event;
import edu.lmu.unified.event.SavedEventService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SavedEventRetrievalControllerTest {

    private AuthorizationService authorizationService;

    private SavedEventService savedEventService;

    private MockMvc mockMvc;

    private static final String BASE_URL =
            "/api/student/saved-events";

    private static final String TOKEN =
            "Bearer student-test-token";

    private static final String STUDENT_EMAIL =
            "student@lion.lmu.edu";

    private static final String OTHER_STUDENT_EMAIL =
            "another-student@lion.lmu.edu";

    @BeforeEach
    void setUp() {

        authorizationService =
                mock(AuthorizationService.class);

        savedEventService =
                mock(SavedEventService.class);

        SavedEventController controller =
                new SavedEventController(
                        authorizationService,
                        savedEventService
                );

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .build();
    }

    private void mockAuthenticatedStudent() {

        when(authorizationService
                .getAuthenticatedEmail(TOKEN))
                .thenReturn(
                        Optional.of(STUDENT_EMAIL)
                );

        when(authorizationService.hasRole(
                TOKEN,
                UserRole.STUDENT
        )).thenReturn(true);
    }

    private Event createEvent(
            Long id,
            String title
    ) {
        return new Event(
                id,
                title,
                "Test event description",
                "2026-12-15",
                "2:00 PM",
                "University Hall",
                "Technology",
                "LMU Tech Club",
                "APPROVED"
        );
    }

    // SCRUM-29 - Test 1:
    // Retrieve complete saved event details.
    @Test
    void shouldRetrieveCompleteSavedEvents()
            throws Exception {

        mockAuthenticatedStudent();

        Event firstEvent = createEvent(
                1L,
                "Technology Workshop"
        );

        Event secondEvent = createEvent(
                2L,
                "Campus Meetup"
        );

        when(savedEventService.getSavedEvents(
                STUDENT_EMAIL
        )).thenReturn(
                List.of(firstEvent, secondEvent)
        );

        mockMvc.perform(
                get(BASE_URL)
                        .header("Authorization", TOKEN)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(2))
        .andExpect(jsonPath("$[0].id").value(1))
        .andExpect(
                jsonPath("$[0].title")
                        .value("Technology Workshop")
        )
        .andExpect(
                jsonPath("$[0].description")
                        .value("Test event description")
        )
        .andExpect(
                jsonPath("$[0].date")
                        .value("2026-12-15")
        )
        .andExpect(
                jsonPath("$[0].time")
                        .value("2:00 PM")
        )
        .andExpect(
                jsonPath("$[0].location")
                        .value("University Hall")
        )
        .andExpect(
                jsonPath("$[0].category")
                        .value("Technology")
        )
        .andExpect(
                jsonPath("$[0].organizer")
                        .value("LMU Tech Club")
        )
        .andExpect(
                jsonPath("$[0].status")
                        .value("APPROVED")
        )
        .andExpect(jsonPath("$[1].id").value(2))
        .andExpect(
                jsonPath("$[1].title")
                        .value("Campus Meetup")
        );

        verify(savedEventService)
                .getSavedEvents(STUDENT_EMAIL);
    }

    // SCRUM-29 - Test 2:
    // Return an empty saved events list.
    @Test
    void shouldReturnEmptySavedEvents()
            throws Exception {

        mockAuthenticatedStudent();

        when(savedEventService.getSavedEvents(
                STUDENT_EMAIL
        )).thenReturn(List.of());

        mockMvc.perform(
                get(BASE_URL)
                        .header("Authorization", TOKEN)
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$").isArray())
        .andExpect(jsonPath("$.length()").value(0));

        verify(savedEventService)
                .getSavedEvents(STUDENT_EMAIL);
    }

    // SCRUM-29 - Test 3:
    // Reject requests without authentication.
    @Test
    void shouldRejectUnauthenticatedRetrieval()
            throws Exception {

        when(authorizationService
                .getAuthenticatedEmail(null))
                .thenReturn(Optional.empty());

        mockMvc.perform(
                get(BASE_URL)
        )
        .andExpect(status().isUnauthorized())
        .andExpect(
                jsonPath("$.message")
                        .value("Please log in first.")
        );

        verifyNoInteractions(savedEventService);
    }

    // SCRUM-29 - Test 4:
    // Reject invalid or expired authentication tokens.
    @Test
    void shouldRejectInvalidToken()
            throws Exception {

        String invalidToken =
                "Bearer invalid-token";

        when(authorizationService
                .getAuthenticatedEmail(invalidToken))
                .thenReturn(Optional.empty());

        mockMvc.perform(
                get(BASE_URL)
                        .header(
                                "Authorization",
                                invalidToken
                        )
        )
        .andExpect(status().isUnauthorized())
        .andExpect(
                jsonPath("$.message")
                        .value("Please log in first.")
        );

        verifyNoInteractions(savedEventService);
    }

    // SCRUM-29 - Test 5:
    // Reject organizer access.
    @Test
    void shouldRejectOrganizerAccess()
            throws Exception {

        String organizerToken =
                "Bearer organizer-test-token";

        when(authorizationService
                .getAuthenticatedEmail(organizerToken))
                .thenReturn(
                        Optional.of(
                                "organizer@lion.lmu.edu"
                        )
                );

        when(authorizationService.hasRole(
                organizerToken,
                UserRole.STUDENT
        )).thenReturn(false);

        mockMvc.perform(
                get(BASE_URL)
                        .header(
                                "Authorization",
                                organizerToken
                        )
        )
        .andExpect(status().isForbidden())
        .andExpect(
                jsonPath("$.message")
                        .value(
                                "Access denied. Student role required."
                        )
        );

        verifyNoInteractions(savedEventService);
    }

    // SCRUM-29 - Test 6:
    // Reject administrator access.
    @Test
    void shouldRejectAdminAccess()
            throws Exception {

        String adminToken =
                "Bearer admin-test-token";

        when(authorizationService
                .getAuthenticatedEmail(adminToken))
                .thenReturn(
                        Optional.of(
                                "admin@lion.lmu.edu"
                        )
                );

        when(authorizationService.hasRole(
                adminToken,
                UserRole.STUDENT
        )).thenReturn(false);

        mockMvc.perform(
                get(BASE_URL)
                        .header(
                                "Authorization",
                                adminToken
                        )
        )
        .andExpect(status().isForbidden())
        .andExpect(
                jsonPath("$.message")
                        .value(
                                "Access denied. Student role required."
                        )
        );

        verifyNoInteractions(savedEventService);
    }

    // SCRUM-29 - Test 7:
    // Always use the authenticated student's identity.
    @Test
    void shouldPreventCrossAccountRetrieval()
            throws Exception {

        mockAuthenticatedStudent();

        Event studentEvent = createEvent(
                1L,
                "My Saved Event"
        );

        when(savedEventService.getSavedEvents(
                STUDENT_EMAIL
        )).thenReturn(List.of(studentEvent));

        mockMvc.perform(
                get(BASE_URL)
                        .header("Authorization", TOKEN)
                        .param(
                                "studentEmail",
                                OTHER_STUDENT_EMAIL
                        )
        )
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.length()").value(1))
        .andExpect(jsonPath("$[0].id").value(1))
        .andExpect(
                jsonPath("$[0].title")
                        .value("My Saved Event")
        );

        verify(savedEventService)
                .getSavedEvents(STUDENT_EMAIL);

        verify(savedEventService, never())
                .getSavedEvents(OTHER_STUDENT_EMAIL);

        verifyNoMoreInteractions(savedEventService);
    }
}