package com.originiq.model.entity;

import java.util.UUID;

public record Account(UUID id, String email, String passwordHash) {}
