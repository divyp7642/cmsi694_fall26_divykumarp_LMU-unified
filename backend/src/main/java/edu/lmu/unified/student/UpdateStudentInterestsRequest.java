package edu.lmu.unified.student;

import java.util.List;

public record UpdateStudentInterestsRequest(
        List<String> interests
) {}