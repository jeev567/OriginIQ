package com.originiq.service;

import com.originiq.model.dto.request.RegisterRequest;
import java.util.UUID;

public interface AccountService {
    UUID register(RegisterRequest request);
    UUID accountId(String authenticatedEmail);
}
