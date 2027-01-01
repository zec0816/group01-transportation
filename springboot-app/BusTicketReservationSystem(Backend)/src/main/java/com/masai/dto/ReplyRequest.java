package com.masai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Module 5 - an operator's reply to a review. */
public record ReplyRequest(
		@NotBlank(message = "A reply is required") @Size(max = 1000, message = "A reply can have at most 1000 characters") String reply) {
}
