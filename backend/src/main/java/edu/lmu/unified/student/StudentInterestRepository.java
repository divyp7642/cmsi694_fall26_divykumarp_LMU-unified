package edu.lmu.unified.student;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

@Repository
public class StudentInterestRepository {

    private final StringRedisTemplate redisTemplate;

    public StudentInterestRepository(
            StringRedisTemplate redisTemplate
    ) {
        this.redisTemplate = redisTemplate;
    }

    private String getStudentKey(String studentEmail) {
        return "lmu:students:"
                + studentEmail.trim().toLowerCase(Locale.ROOT)
                + ":interests";
    }

    // SCRUM-30 - Retrieve selected student interests.
    public List<String> getInterests(String studentEmail) {

        String interests = redisTemplate.opsForValue()
                .get(getStudentKey(studentEmail));

        if (interests == null || interests.isBlank()) {
            return List.of();
        }

        return Arrays.stream(interests.split(","))
                .map(String::trim)
                .filter(interest -> !interest.isBlank())
                .distinct()
                .sorted()
                .toList();
    }

    // SCRUM-30 - Replace existing student interests.
    public void updateInterests(
            String studentEmail,
            List<String> interests
    ) {
        List<String> normalizedInterests = interests.stream()
                .map(String::trim)
                .filter(interest -> !interest.isBlank())
                .distinct()
                .sorted()
                .toList();

        if (normalizedInterests.isEmpty()) {
            clearInterests(studentEmail);
            return;
        }

        redisTemplate.opsForValue().set(
                getStudentKey(studentEmail),
                String.join(",", normalizedInterests)
        );
    }

    // SCRUM-30 - Clear all selected student interests.
    public void clearInterests(String studentEmail) {
        redisTemplate.delete(getStudentKey(studentEmail));
    }
}