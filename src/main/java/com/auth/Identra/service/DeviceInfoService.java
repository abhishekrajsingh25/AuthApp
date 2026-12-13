package com.auth.Identra.service;

import com.auth.Identra.dto.DeviceInfo;
import jakarta.servlet.http.HttpServletRequest;

public interface DeviceInfoService {

    DeviceInfo extractDeviceInfo(HttpServletRequest request);
}
