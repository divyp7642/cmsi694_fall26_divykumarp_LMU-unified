package edu.lmu.unified.student;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class StudentInterestService {

    private final StudentInterestRepository interestRepository;

    private static final List<String> AVAILABLE_CATEGORIES = List.of(
            "Academic",
            "Career",
            "Technology",
            "Entertainment",
            "Sports",
            "Social",
            "Workshop",
            "Other"
    );

    public StudentInterestService(
            StudentInterestRepository interestRepository
    ) {
        this.interestRepository = interestRepository;
    }

    // SCRUM-30 - Retrieve available interest categories.
    public List<String> getAvailableCategories() {
        return AVAILABLE_CATEGORIES;
    }

    // SCRUM-30 - Retrieve a student's selected interests.
    public List<String> getInterests(String studentEmail) {
        return interestRepository.getInterests(studentEmail);
    }

    // SCRUM-30 - Validate and update student interests.
    public List<String> updateInterests(
            String studentEmail,
            List<String> interests
    ) {
        if (interests == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Interests must be provided."
            );
        }

        List<String> validatedInterests = interests.stream()
                .map(this::validateCategory)
                .distinct()
                .sorted()
                .toList();

        interestRepository.updateInterests(
                studentEmail,
                validatedInterests
        );

        return validatedInterests;
    }

    // SCRUM-30 - Validate and normalize a selected category.
    private String validateCategory(String category) {

        if (category == null || category.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Interest category cannot be empty."
            );
        }

        return AVAILABLE_CATEGORIES.stream()
                .filter(availableCategory ->
                        availableCategory.equalsIgnoreCase(
                                category.trim()
                        )
                )
                .findFirst()
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "Invalid interest category: " + category
                        )
                );
    }
}