package edu.lmu.unified.student;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StudentInterestServiceTest {

    private StudentInterestRepository repository;
    private StudentInterestService service;

    private static final String STUDENT_EMAIL =
            "student@lion.lmu.edu";

    @BeforeEach
    void setup() {
        repository = mock(StudentInterestRepository.class);
        service = new StudentInterestService(repository);
    }

    @Test
    void shouldReturnAllAvailableCategories() {
        assertEquals(
                List.of(
                        "Academic",
                        "Career",
                        "Technology",
                        "Entertainment",
                        "Sports",
                        "Social",
                        "Workshop",
                        "Other"
                ),
                service.getAvailableCategories()
        );
    }

    @Test
    void shouldReturnExistingStudentInterests() {
        when(repository.getInterests(STUDENT_EMAIL))
                .thenReturn(List.of("Career", "Technology"));

        assertEquals(
                List.of("Career", "Technology"),
                service.getInterests(STUDENT_EMAIL)
        );

        verify(repository).getInterests(STUDENT_EMAIL);
    }

    @Test
    void shouldReturnEmptyInterestsForNewStudent() {
        when(repository.getInterests(STUDENT_EMAIL))
                .thenReturn(List.of());

        assertTrue(
                service.getInterests(STUDENT_EMAIL).isEmpty()
        );
    }

    @Test
    void shouldUpdateValidInterests() {
        List<String> result = service.updateInterests(
                STUDENT_EMAIL,
                List.of("Technology", "Career")
        );

        assertEquals(
                List.of("Career", "Technology"),
                result
        );

        verify(repository).updateInterests(
                STUDENT_EMAIL,
                List.of("Career", "Technology")
        );
    }

    @Test
    void shouldNormalizeCategoryCapitalization() {
        List<String> result = service.updateInterests(
                STUDENT_EMAIL,
                List.of("technology", "CAREER", "sports")
        );

        assertEquals(
                List.of("Career", "Sports", "Technology"),
                result
        );

        verify(repository).updateInterests(
                STUDENT_EMAIL,
                List.of("Career", "Sports", "Technology")
        );
    }

    @Test
    void shouldTrimCategoryWhitespace() {
        List<String> result = service.updateInterests(
                STUDENT_EMAIL,
                List.of("  Technology  ", " Career ")
        );

        assertEquals(
                List.of("Career", "Technology"),
                result
        );

        verify(repository).updateInterests(
                STUDENT_EMAIL,
                List.of("Career", "Technology")
        );
    }

    @Test
    void shouldRemoveDuplicateCategories() {
        List<String> result = service.updateInterests(
                STUDENT_EMAIL,
                List.of(
                        "Technology",
                        "technology",
                        "Career",
                        "CAREER"
                )
        );

        assertEquals(
                List.of("Career", "Technology"),
                result
        );

        verify(repository).updateInterests(
                STUDENT_EMAIL,
                List.of("Career", "Technology")
        );
    }

    @Test
    void shouldAllowClearingAllInterests() {
        List<String> result = service.updateInterests(
                STUDENT_EMAIL,
                List.of()
        );

        assertTrue(result.isEmpty());

        verify(repository).updateInterests(
                STUDENT_EMAIL,
                List.of()
        );
    }

    @Test
    void shouldRejectInvalidCategory() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateInterests(
                        STUDENT_EMAIL,
                        List.of("InvalidCategory")
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verifyNoInteractions(repository);
    }

    @Test
    void shouldRejectNullInterests() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateInterests(
                        STUDENT_EMAIL,
                        null
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verifyNoInteractions(repository);
    }

    @Test
    void shouldRejectBlankCategory() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateInterests(
                        STUDENT_EMAIL,
                        List.of("   ")
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verifyNoInteractions(repository);
    }

    @Test
    void shouldRejectNullCategory() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateInterests(
                        STUDENT_EMAIL,
                        Arrays.asList("Technology", null)
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verifyNoInteractions(repository);
    }

    @Test
    void shouldRejectEntireUpdateWhenOneCategoryIsInvalid() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateInterests(
                        STUDENT_EMAIL,
                        List.of(
                                "Technology",
                                "InvalidCategory",
                                "Career"
                        )
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verifyNoInteractions(repository);
    }
}