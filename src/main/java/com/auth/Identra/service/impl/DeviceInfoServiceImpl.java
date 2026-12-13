package com.auth.Identra.service.impl;

import com.auth.Identra.dto.DeviceInfo;
import com.auth.Identra.service.DeviceInfoService;
import jakarta.servlet.http.HttpServletRequest;
import nl.basjes.parse.useragent.UserAgent;
import nl.basjes.parse.useragent.UserAgentAnalyzer;
import org.springframework.stereotype.Service;

@Service
public class DeviceInfoServiceImpl implements DeviceInfoService {

    private final UserAgentAnalyzer analyzer =
            UserAgentAnalyzer.newBuilder()
                    .hideMatcherLoadStats()
                    .withCache(1000)
                    .build();

    public DeviceInfo extractDeviceInfo(HttpServletRequest request) {

        String ipAddress = request.getRemoteAddr();
        String userAgent = request.getHeader("User-Agent");

        UserAgent parsed = analyzer.parse(
                userAgent != null ? userAgent : ""
        );

        return DeviceInfo.builder()
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .deviceType(parsed.getValue("DeviceClass"))
                .deviceName(parsed.getValue("DeviceName"))
                .browser(parsed.getValue("AgentName"))
                .operatingSystem(
                        parsed.getValue("OperatingSystemName")
                )
                .build();
    }
}
