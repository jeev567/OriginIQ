package com.originiq.model.entity;

import java.time.Instant;
import java.util.UUID;

public record Website(UUID id, UUID accountId, String origin, Instant createdAt) {}
