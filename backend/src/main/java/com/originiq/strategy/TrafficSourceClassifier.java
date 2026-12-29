package com.originiq.strategy;

import com.originiq.model.dto.request.TrackingBatch.Acquisition;

public interface TrafficSourceClassifier {
    Source classify(Acquisition acquisition, String websiteOrigin);

    record Source(String source, String medium, String campaign, String referrer) {}
}
