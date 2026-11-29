package edu.lmu.unified.student;

import edu.lmu.unified.auth.AuthorizationService;
import edu.lmu.unified.auth.UserRole;
import edu.lmu.unified.event.EventRecommendationService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/student")
@CrossOrigin(origins = "http://localhost:5173")
public class StudentRecommendationController {

    private final AuthorizationService authorizationService;
    private final StudentInterestService interestService;
    private final EventRecommendationService recommendationService;

    public StudentRecommendationController(
            AuthorizationService authorizationService,
            StudentInterestService interestService,
            EventRecommendationService recommendationService
    ) {
        this.authorizationService = authorizationService;
        this.interestService = interestService;
        this.recommendationService = recommendationService;
    }

    // SCRUM-30 - Retrieve available interest categories.
    @GetMapping("/interests/categories")
    public ResponseEntity<?> getAvailableCategories(
            @RequestHeader(
                    value = "Authorization",
                    required = false
            ) String authorization
    ) {
        try {
            requireStudent(authorization);

            return ResponseEntity.ok(
                    interestService.getAvailableCategories()
            );

        } catch (ResponseStatusException exception) {
            return errorResponse(exception);
        }
    }

    // SCRUM-30 - Retrieve selected student interests.
    @GetMapping("/interests")
    public ResponseEntity<?> getInterests(
            @RequestHeader(
                    value = "Authorization",
                    required = false
            ) String authorization
    ) {
        try {
            String email = requireStudent(authorization);

            return ResponseEntity.ok(
                    interestService.getInterests(email)
            );

        } catch (ResponseStatusException exception) {
            return errorResponse(exception);
        }
    }

    // SCRUM-30 - Update selected student interests.
    @PutMapping("/interests")
    public ResponseEntity<?> updateInterests(
            @RequestHeader(
                    value = "Authorization",
                    required = false
            ) String authorization,

            @RequestBody(required = false)
            UpdateStudentInterestsRequest request
    ) {
        try {
            String email = requireStudent(authorization);

            if (request == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Interests must be provided."
                );
            }

            return ResponseEntity.ok(
                    interestService.updateInterests(
                            email,
                            request.interests()
                    )
            );

        } catch (ResponseStatusException exception) {
            return errorResponse(exception);
        }
    }

    // SCRUM-30 - Retrieve personalized event recommendations.
    @GetMapping("/recommended-events")
    public ResponseEntity<?> getRecommendedEvents(
            @RequestHeader(
                    value = "Authorization",
                    required = false
            ) String authorization
    ) {
        try {
            String email = requireStudent(authorization);

            return ResponseEntity.ok(
                    recommendationService.getRecommendedEvents(
                            email
                    )
            );

        } catch (ResponseStatusException exception) {
            return errorResponse(exception);
        }
    }

    // Authenticate the current user and enforce student access.
    private String requireStudent(String authorization) {

        Optional<String> email =
                authorizationService.getAuthenticatedEmail(
                        authorization
                );

        if (email.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Please log in first."
            );
        }

        if (!authorizationService.hasRole(
                authorization,
                UserRole.STUDENT
        )) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Access denied. Student role required."
            );
        }

        return email.get();
    }

    // Return consistent API error messages.
    private ResponseEntity<?> errorResponse(
            ResponseStatusException exception
    ) {
        return ResponseEntity
                .status(exception.getStatusCode())
                .body(Map.of(
                        "message",
                        exception.getReason() == null
                                ? "Request failed."
                                : exception.getReason()
                ));
    }
}