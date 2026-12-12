package com.jobwarden.web.dto;

import com.jobwarden.prep.dto.StudyResource;

/**
 * A course the AI Assistant suggests for a prep, as the Study tab lists them all together.
 *
 * @param topic the title of the study topic it's for
 */
public record PrepCourse(StudyResource resource, String topic) {
}
