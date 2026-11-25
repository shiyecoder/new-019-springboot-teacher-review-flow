package com.review.controller;

import com.review.common.R;
import com.review.common.RequireRole;
import com.review.service.StatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 统计看板：首页 7 个图表的数据源。
 */
@RestController
@RequestMapping("/api/stats")
@RequireRole({"admin", "hr", "college"})
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/overview")
    public R<Map<String, Object>> overview() {
        return R.ok(statsService.overview());
    }

    @GetMapping("/college")
    public R<List<Map<String, Object>>> college() {
        return R.ok(statsService.collegeStat());
    }
}
