package com.auth.Identra.dto;

import lombok.Builder;

@Builder
public record DeviceInfo(
        String ipAddress,
        String userAgent,
        String deviceType,
        String deviceName,
        String browser,
        String operatingSystem
) {}
