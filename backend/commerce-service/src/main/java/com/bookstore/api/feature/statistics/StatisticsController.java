package com.bookstore.api.feature.statistics;

import com.bookstore.api.common.ApiResponse;
import com.bookstore.api.feature.statistics.StatisticsDtos.StatisticsReport;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/statistics")
public class StatisticsController {

    private final StatisticsService service;

    public StatisticsController(StatisticsService service) {
        this.service = service;
    }

    /** from/to dạng yyyy-MM-dd (bao gồm cả hai ngày); mặc định 30 ngày gần nhất. */
    @GetMapping
    public ApiResponse<StatisticsReport> report(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ApiResponse.ok(service.report(from, to));
    }
}
