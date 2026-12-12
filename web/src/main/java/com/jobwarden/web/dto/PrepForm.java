package com.jobwarden.web.dto;

import com.jobwarden.prep.dto.PrepChange;
import org.jspecify.annotations.Nullable;

/**
 * A prep's details, as its page's form sends them.
 */
public record PrepForm(@Nullable String title, @Nullable String topic) {

	public PrepChange toChange() {
		return new PrepChange((this.title == null) ? "" : this.title, this.topic);
	}

}
