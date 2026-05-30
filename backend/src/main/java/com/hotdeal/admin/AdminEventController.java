package com.hotdeal.admin;

import com.hotdeal.event.EventDtos.EventLogResponse;
import com.hotdeal.event.EventLogService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/events")
public class AdminEventController {
    private final EventLogService eventLogService;

    public AdminEventController(EventLogService eventLogService) {
        this.eventLogService = eventLogService;
    }

    @GetMapping
    public List<EventLogResponse> events() {
        return eventLogService.recentLogs();
    }
}
