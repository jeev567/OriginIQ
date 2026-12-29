package com.originiq.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.originiq.config.OriginIqProperties;
import com.originiq.exception.ApiException;
import com.originiq.model.dto.request.TrackingBatch;
import jakarta.validation.Validator;
import java.io.IOException;
import java.io.InputStream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class TrackingPayloadReader {
    private final ObjectMapper mapper;
    private final Validator validator;
    private final OriginIqProperties properties;

    public TrackingPayloadReader(ObjectMapper mapper, Validator validator, OriginIqProperties properties) {
        this.mapper = mapper;
        this.validator = validator;
        this.properties = properties;
    }

    public TrackingBatch read(InputStream input) {
        int max = properties.tracking().maxBytes();
        try {
            byte[] buffer = input.readNBytes(max + 1);
            if (buffer.length > max) {
                throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "PAYLOAD_TOO_LARGE", "Tracking batch exceeds size limit.");
            }
            var batch = mapper.readValue(buffer, TrackingBatch.class);
            if (batch == null || !validator.validate(batch).isEmpty()) {
                throw ApiException.badRequest("Malformed tracking batch.");
            }
            return batch;
        } catch (IOException ex) {
            throw ApiException.badRequest("Malformed tracking batch.");
        }
    }
}
