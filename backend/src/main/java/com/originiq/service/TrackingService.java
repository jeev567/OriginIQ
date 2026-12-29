package com.originiq.service;

import com.originiq.model.dto.request.TrackingBatch;
import com.originiq.model.dto.response.TrackingResponse;

public interface TrackingService {
    TrackingResponse ingest(TrackingBatch batch, String origin);
    int deleteExpiredSessions();
}
