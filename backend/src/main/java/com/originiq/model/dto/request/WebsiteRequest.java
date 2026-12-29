package com.originiq.model.dto.request;

import jakarta.validation.constraints.*;

public record WebsiteRequest(@NotBlank @Size(max = 512) String origin) {}
