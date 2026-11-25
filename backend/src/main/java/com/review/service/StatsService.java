package com.review.service;

import com.review.mapper.ApplicationMapper;
import com.review.mapper.StatsMapper;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 统计看板：首页 7 个图表 + 学院维度统计。
 */
@Service
public class StatsService {

    private final StatsMapper statsMapper;
    private final ApplicationMapper appMapper;

    public StatsService(StatsMapper statsMapper, ApplicationMapper appMapper) {
        this.statsMapper = statsMapper;
        this.appMapper = appMapper;
    }

    public Map<String, Object> overview() {
        Map<String, Object> data = new HashMap<>(statsMapper.selectOverview());
        data.put("titleStat", statsMapper.selectTitleStat());
        data.put("scoreStat", statsMapper.selectScoreStat());
        data.put("stageStat", statsMapper.selectStageStat());
        data.put("collegeStat", statsMapper.selectCollegeStat());
        data.put("expertStat", statsMapper.selectExpertStat());
        data.put("monthStat", appMapper.selectMonthStat());
        return data;
    }

    /** 学院维度：初审通过率、退回数 */
    public List<Map<String, Object>> collegeStat() {
        return statsMapper.selectCollegeStat();
    }
}
