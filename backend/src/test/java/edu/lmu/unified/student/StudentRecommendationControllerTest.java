package edu.lmu.unified.student;

import edu.lmu.unified.auth.AuthorizationService;
import edu.lmu.unified.auth.UserRole;
import edu.lmu.unified.event.Event;
import edu.lmu.unified.event.EventRecommendationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class StudentRecommendationControllerTest {

    private MockMvc mockMvc;

    private AuthorizationService authorizationService;
    private StudentInterestService interestService;
    private EventRecommendationService recommendationService;

    private static final String STUDENT_EMAIL =
            "student@lion.lmu.edu";

    private static final String TOKEN =
            "Bearer student-token";

    private static final String ORGANIZER_TOKEN =
            "Bearer organizer-token";

    private static final String ADMIN_TOKEN =
            "Bearer admin-token";

    @BeforeEach
    void setup() {
        authorizationService =
                mock(AuthorizationService.class);

        interestService =
                mock(StudentInterestService.class);

        recommendationService =
                mock(EventRecommendationService.class);

        StudentRecommendationController controller =
                new StudentRecommendationController(
                        authorizationService,
                        interestService,
                        recommendationService
                );

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .build();
    }

    private void authenticateStudent() {
        when(authorizationService.getAuthenticatedEmail(TOKEN))
                .thenReturn(Optional.of(STUDENT_EMAIL));

        when(authorizationService.hasRole(
                TOKEN, UserRole.STUDENT
        )).thenReturn(true);
    }

    @Test
    void shouldReturnAvailableCategories() throws Exception {
        authenticateStudent();

        when(interestService.getAvailableCategories())
                .thenReturn(List.of(
                        "Academic",
                        "Career",
                        "Technology",
                        "Entertainment",
                        "Sports",
                        "Social",
                        "Workshop",
                        "Other"
                ));

        mockMvc.perform(
                get("/api/student/interests/categories")
                        .header("Authorization", TOKEN)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8))
                .andExpect(jsonPath("$[0]").value("Academic"))
                .andExpect(jsonPath("$[2]").value("Technology"));
    }

    @Test
    void shouldReturnStudentInterests() throws Exception {
        authenticateStudent();

        when(interestService.getInterests(STUDENT_EMAIL))
                .thenReturn(List.of("Career", "Technology"));

        mockMvc.perform(
                get("/api/student/interests")
                        .header("Authorization", TOKEN)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0]").value("Career"))
                .andExpect(jsonPath("$[1]").value("Technology"));

        verify(interestService).getInterests(STUDENT_EMAIL);
    }

    @Test
    void shouldReturnEmptyInterests() throws Exception {
        authenticateStudent();

        when(interestService.getInterests(STUDENT_EMAIL))
                .thenReturn(List.of());

        mockMvc.perform(
                get("/api/student/interests")
                        .header("Authorization", TOKEN)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void shouldUpdateStudentInterests() throws Exception {
        authenticateStudent();

        when(interestService.updateInterests(
                STUDENT_EMAIL,
                List.of("Technology", "Career")
        )).thenReturn(List.of("Career", "Technology"));

        mockMvc.perform(
                put("/api/student/interests")
                        .header("Authorization", TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "interests": [
                                        "Technology",
                                        "Career"
                                    ]
                                }
                                """)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0]").value("Career"))
                .andExpect(jsonPath("$[1]").value("Technology"));

        verify(interestService).updateInterests(
                STUDENT_EMAIL,
                List.of("Technology", "Career")
        );
    }

    @Test
    void shouldClearStudentInterests() throws Exception {
        authenticateStudent();

        when(interestService.updateInterests(
                STUDENT_EMAIL,
                List.of()
        )).thenReturn(List.of());

        mockMvc.perform(
                put("/api/student/interests")
                        .header("Authorization", TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "interests": []
                                }
                                """)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(interestService).updateInterests(
                STUDENT_EMAIL,
                List.of()
        );
    }

    @Test
    void shouldReturnRecommendedEvents() throws Exception {
        authenticateStudent();

        Event event = new Event(
                1L,
                "Technology Workshop",
                "Learn new technologies",
                "2026-12-05",
                "2:00 PM",
                "University Hall",
                "Technology",
                "Test Organizer",
                "APPROVED"
        );

        when(recommendationService.getRecommendedEvents(
                STUDENT_EMAIL
        )).thenReturn(List.of(event));

        mockMvc.perform(
                get("/api/student/recommended-events")
                        .header("Authorization", TOKEN)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].title")
                        .value("Technology Workshop"))
                .andExpect(jsonPath("$[0].category")
                        .value("Technology"))
                .andExpect(jsonPath("$[0].date")
                        .value("2026-12-05"))
                .andExpect(jsonPath("$[0].time")
                        .value("2:00 PM"))
                .andExpect(jsonPath("$[0].location")
                        .value("University Hall"))
                .andExpect(jsonPath("$[0].status")
                        .value("APPROVED"));

        verify(recommendationService)
                .getRecommendedEvents(STUDENT_EMAIL);
    }

    @Test
    void shouldReturnEmptyRecommendations() throws Exception {
        authenticateStudent();

        when(recommendationService.getRecommendedEvents(
                STUDENT_EMAIL
        )).thenReturn(List.of());

        mockMvc.perform(
                get("/api/student/recommended-events")
                        .header("Authorization", TOKEN)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void shouldRejectInvalidInterestCategory() throws Exception {
        authenticateStudent();

        when(interestService.updateInterests(
                STUDENT_EMAIL,
                List.of("InvalidCategory")
        )).thenThrow(new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid interest category: InvalidCategory"
        ));

        mockMvc.perform(
                put("/api/student/interests")
                        .header("Authorization", TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "interests": ["InvalidCategory"]
                                }
                                """)
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value(
                                "Invalid interest category: InvalidCategory"
                        ));
    }

    @Test
    void shouldRejectMissingRequestBody() throws Exception {
        authenticateStudent();

        mockMvc.perform(
                put("/api/student/interests")
                        .header("Authorization", TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Interests must be provided."));

        verifyNoInteractions(interestService);
    }

    @Test
    void shouldRejectNullInterests() throws Exception {
        authenticateStudent();

        when(interestService.updateInterests(
                STUDENT_EMAIL,
                null
        )).thenThrow(new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Interests must be provided."
        ));

        mockMvc.perform(
                put("/api/student/interests")
                        .header("Authorization", TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "interests": null
                                }
                                """)
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Interests must be provided."));
    }

    @Test
    void shouldRejectUnauthenticatedCategoryRequest()
            throws Exception {

        when(authorizationService.getAuthenticatedEmail(null))
                .thenReturn(Optional.empty());

        mockMvc.perform(
                get("/api/student/interests/categories")
        )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(interestService);
    }

    @Test
    void shouldRejectUnauthenticatedInterestRequest()
            throws Exception {

        when(authorizationService.getAuthenticatedEmail(null))
                .thenReturn(Optional.empty());

        mockMvc.perform(
                get("/api/student/interests")
        )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(interestService);
    }

    @Test
    void shouldRejectUnauthenticatedInterestUpdate()
            throws Exception {

        when(authorizationService.getAuthenticatedEmail(null))
                .thenReturn(Optional.empty());

        mockMvc.perform(
                put("/api/student/interests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "interests": ["Technology"]
                                }
                                """)
        )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(interestService);
    }

    @Test
    void shouldRejectUnauthenticatedRecommendationRequest()
            throws Exception {

        when(authorizationService.getAuthenticatedEmail(null))
                .thenReturn(Optional.empty());

        mockMvc.perform(
                get("/api/student/recommended-events")
        )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(recommendationService);
    }

    @Test
    void shouldRejectInvalidToken() throws Exception {
        String invalidToken = "Bearer invalid-token";

        when(authorizationService.getAuthenticatedEmail(
                invalidToken
        )).thenReturn(Optional.empty());

        mockMvc.perform(
                get("/api/student/recommended-events")
                        .header("Authorization", invalidToken)
        )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(recommendationService);
    }

    @Test
    void shouldRejectOrganizerAccess() throws Exception {
        when(authorizationService.getAuthenticatedEmail(
                ORGANIZER_TOKEN
        )).thenReturn(Optional.of(
                "organizer@lion.lmu.edu"
        ));

        when(authorizationService.hasRole(
                ORGANIZER_TOKEN,
                UserRole.STUDENT
        )).thenReturn(false);

        mockMvc.perform(
                get("/api/student/interests/categories")
                        .header("Authorization", ORGANIZER_TOKEN)
        ).andExpect(status().isForbidden());

        mockMvc.perform(
                get("/api/student/interests")
                        .header("Authorization", ORGANIZER_TOKEN)
        ).andExpect(status().isForbidden());

        mockMvc.perform(
                put("/api/student/interests")
                        .header("Authorization", ORGANIZER_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "interests": ["Technology"]
                                }
                                """)
        ).andExpect(status().isForbidden());

        mockMvc.perform(
                get("/api/student/recommended-events")
                        .header("Authorization", ORGANIZER_TOKEN)
        ).andExpect(status().isForbidden());

        verifyNoInteractions(
                interestService,
                recommendationService
        );
    }

    @Test
    void shouldRejectAdminAccess() throws Exception {
        when(authorizationService.getAuthenticatedEmail(
                ADMIN_TOKEN
        )).thenReturn(Optional.of(
                "admin@lion.lmu.edu"
        ));

        when(authorizationService.hasRole(
                ADMIN_TOKEN,
                UserRole.STUDENT
        )).thenReturn(false);

        mockMvc.perform(
                get("/api/student/interests/categories")
                        .header("Authorization", ADMIN_TOKEN)
        ).andExpect(status().isForbidden());

        mockMvc.perform(
                get("/api/student/interests")
                        .header("Authorization", ADMIN_TOKEN)
        ).andExpect(status().isForbidden());

        mockMvc.perform(
                put("/api/student/interests")
                        .header("Authorization", ADMIN_TOKEN)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "interests": ["Sports"]
                                }
                                """)
        ).andExpect(status().isForbidden());

        mockMvc.perform(
                get("/api/student/recommended-events")
                        .header("Authorization", ADMIN_TOKEN)
        ).andExpect(status().isForbidden());

        verifyNoInteractions(
                interestService,
                recommendationService
        );
    }

    @Test
    void shouldIgnoreAnotherStudentEmailInInterestRequest()
            throws Exception {

        authenticateStudent();

        when(interestService.getInterests(STUDENT_EMAIL))
                .thenReturn(List.of("Technology"));

        mockMvc.perform(
                get("/api/student/interests")
                        .header("Authorization", TOKEN)
                        .param(
                                "studentEmail",
                                "another@lion.lmu.edu"
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]")
                        .value("Technology"));

        verify(interestService)
                .getInterests(STUDENT_EMAIL);

        verify(interestService, never())
                .getInterests("another@lion.lmu.edu");
    }

    @Test
    void shouldIgnoreAnotherStudentEmailInRecommendationRequest()
            throws Exception {

        authenticateStudent();

        when(recommendationService.getRecommendedEvents(
                STUDENT_EMAIL
        )).thenReturn(List.of());

        mockMvc.perform(
                get("/api/student/recommended-events")
                        .header("Authorization", TOKEN)
                        .param(
                                "studentEmail",
                                "another@lion.lmu.edu"
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(recommendationService)
                .getRecommendedEvents(STUDENT_EMAIL);

        verify(recommendationService, never())
                .getRecommendedEvents("another@lion.lmu.edu");
    }

    @Test
    void shouldIgnoreAnotherStudentEmailInUpdateRequest()
            throws Exception {

        authenticateStudent();

        when(interestService.updateInterests(
                STUDENT_EMAIL,
                List.of("Sports")
        )).thenReturn(List.of("Sports"));

        mockMvc.perform(
                put("/api/student/interests")
                        .header("Authorization", TOKEN)
                        .param(
                                "studentEmail",
                                "another@lion.lmu.edu"
                        )
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "interests": ["Sports"]
                                }
                                """)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("Sports"));

        verify(interestService).updateInterests(
                STUDENT_EMAIL,
                List.of("Sports")
        );

        verify(interestService, never()).updateInterests(
                "another@lion.lmu.edu",
                List.of("Sports")
        );
    }
}