package com.omar.healthmonitor.dto;

import jakarta.validation.constraints.NotBlank;
import org.hibernate.validator.constraints.URL;

public record AddServiceRequest(
    @NotBlank String name,
    @NotBlank @URL String url,
    String description
) {}
