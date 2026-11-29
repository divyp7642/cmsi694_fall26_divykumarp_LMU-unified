package edu.lmu.unified.student;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StudentInterestRepositoryIntegrationTest {

    private static LettuceConnectionFactory connectionFactory;
    private static StringRedisTemplate redisTemplate;

    private StudentInterestRepository repository;

    private static final String STUDENT_ONE =
            "interest-test-one@lion.lmu.edu";

    private static final String STUDENT_TWO =
            "interest-test-two@lion.lmu.edu";

    @BeforeAll
    static void setupRedis() {
        RedisStandaloneConfiguration configuration =
                new RedisStandaloneConfiguration("127.0.0.1", 6380);

        configuration.setDatabase(15);

        connectionFactory =
                new LettuceConnectionFactory(configuration);

        connectionFactory.afterPropertiesSet();

        redisTemplate =
                new StringRedisTemplate(connectionFactory);

        redisTemplate.afterPropertiesSet();
    }

    @BeforeEach
    void setup() {
        repository = new StudentInterestRepository(redisTemplate);
        cleanup();
    }

    @AfterEach
    void cleanup() {
        repository.clearInterests(STUDENT_ONE);
        repository.clearInterests(STUDENT_TWO);
    }

    @AfterAll
    static void shutdownRedisConnection() {
        if (connectionFactory != null) {
            connectionFactory.destroy();
        }
    }

    @Test
    void shouldReturnEmptyInterestsForNewStudent() {
        assertTrue(repository.getInterests(STUDENT_ONE).isEmpty());
    }

    @Test
    void shouldSaveAndRetrieveInterests() {
        repository.updateInterests(
                STUDENT_ONE,
                List.of("Technology", "Career")
        );

        assertEquals(
                List.of("Career", "Technology"),
                repository.getInterests(STUDENT_ONE)
        );
    }

    @Test
    void shouldReplaceExistingInterests() {
        repository.updateInterests(
                STUDENT_ONE,
                List.of("Technology", "Career")
        );

        repository.updateInterests(
                STUDENT_ONE,
                List.of("Sports")
        );

        assertEquals(
                List.of("Sports"),
                repository.getInterests(STUDENT_ONE)
        );
    }

    @Test
    void shouldClearInterests() {
        repository.updateInterests(
                STUDENT_ONE,
                List.of("Technology")
        );

        repository.clearInterests(STUDENT_ONE);

        assertTrue(repository.getInterests(STUDENT_ONE).isEmpty());
    }

    @Test
    void shouldClearInterestsWhenUpdatingWithEmptyList() {
        repository.updateInterests(
                STUDENT_ONE,
                List.of("Career")
        );

        repository.updateInterests(STUDENT_ONE, List.of());

        assertTrue(repository.getInterests(STUDENT_ONE).isEmpty());
    }

    @Test
    void shouldRemoveDuplicateInterests() {
        repository.updateInterests(
                STUDENT_ONE,
                List.of("Technology", "Career", "Technology")
        );

        assertEquals(
                List.of("Career", "Technology"),
                repository.getInterests(STUDENT_ONE)
        );
    }

    @Test
    void shouldNormalizeStudentEmail() {
        repository.updateInterests(
                "  INTEREST-TEST-ONE@LION.LMU.EDU  ",
                List.of("Sports")
        );

        assertEquals(
                List.of("Sports"),
                repository.getInterests(STUDENT_ONE)
        );
    }

    @Test
    void shouldKeepStudentInterestsIsolated() {
        repository.updateInterests(
                STUDENT_ONE,
                List.of("Technology")
        );

        repository.updateInterests(
                STUDENT_TWO,
                List.of("Sports")
        );

        assertEquals(
                List.of("Technology"),
                repository.getInterests(STUDENT_ONE)
        );

        assertEquals(
                List.of("Sports"),
                repository.getInterests(STUDENT_TWO)
        );
    }

    @Test
    void shouldNotAffectOtherStudentWhenClearingInterests() {
        repository.updateInterests(
                STUDENT_ONE,
                List.of("Career")
        );

        repository.updateInterests(
                STUDENT_TWO,
                List.of("Sports")
        );

        repository.clearInterests(STUDENT_ONE);

        assertTrue(repository.getInterests(STUDENT_ONE).isEmpty());

        assertEquals(
                List.of("Sports"),
                repository.getInterests(STUDENT_TWO)
        );
    }

    @Test
    void shouldPersistInterestsAcrossRepositoryInstances() {
        repository.updateInterests(
                STUDENT_ONE,
                List.of("Academic", "Technology")
        );

        StudentInterestRepository newRepository =
                new StudentInterestRepository(redisTemplate);

        assertEquals(
                List.of("Academic", "Technology"),
                newRepository.getInterests(STUDENT_ONE)
        );
    }
}