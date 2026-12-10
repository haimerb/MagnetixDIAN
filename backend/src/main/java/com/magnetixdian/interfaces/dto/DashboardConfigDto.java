package com.magnetixdian.interfaces.dto;

import java.util.List;

public record DashboardConfigDto(
        List<String> widgetsActivos,
        List<AnalyticsWidgetDto> widgetsDisponibles
) {}