package com.jobwarden.prep.dto;

import org.jspecify.annotations.Nullable;

/**
 * A prep's details, as the profile changes them.
 */
public record PrepChange(String title, @Nullable String topic) {
}
