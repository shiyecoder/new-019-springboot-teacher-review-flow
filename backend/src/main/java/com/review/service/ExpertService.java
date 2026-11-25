package com.review.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.review.common.BizException;
import com.review.common.PageResult;
import com.review.common.ParamUtil;
import com.review.entity.Application;
import com.review.entity.Expert;
import com.review.entity.ReviewNotice;
import com.review.entity.ReviewTask;
import com.review.entity.SysUser;
import com.review.mapper.ApplicationMapper;
import com.review.mapper.ExpertMapper;
import com.review.mapper.ReviewNoticeMapper;
import com.review.mapper.ReviewTaskMapper;
import com.review.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 专家库与抽取。
 *
 * 公平性规则（需求文档 3.4-2）：专家不得评审本单位申报人，抽取时自动排除；
 * 同时排除已停用专家。候选池按已承担任务数升序排列，让工作量自然摊平。
 */
@Service
public class ExpertService {


    private final ExpertMapper expertMapper;
    private final ReviewTaskMapper taskMapper;
    private final SysUserMapper userMapper;
    private final ApplicationMapper appMapper;

    public ExpertService(ExpertMapper expertMapper, ReviewTaskMapper taskMapper,
                         SysUserMapper userMapper, ApplicationMapper appMapper) {
        this.expertMapper = expertMapper;
        this.taskMapper = taskMapper;
        this.userMapper = userMapper;
        this.appMapper = appMapper;
    }

    public PageResult<Map<String, Object>> page(int page, int size, String fields, Integer available) {
        LambdaQueryWrapper<Expert> q = Wrappers.<Expert>lambdaQuery();
        if (fields != null && !fields.isEmpty()) {
            q.like(Expert::getFields, fields);
        }
        if (available != null) {
            q.eq(Expert::getAvailable, available);
        }
        q.orderByAsc(Expert::getId);
        Page<Expert> p = expertMapper.selectPage(new Page<>(page, Math.min(size, 100)), q);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Expert e : p.getRecords()) {
            rows.add(toMap(e));
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    private Map<String, Object> toMap(Expert e) {
        SysUser u = userMapper.selectById(e.getUserId());
        Map<String, Object> m = new HashMap<>();
        m.put("id", e.getId());
        m.put("userId", e.getUserId());
        m.put("expertName", u == null ? "—" : u.getRealName());
        m.put("avatar", u == null ? null : u.getAvatar());
        m.put("collegeId", e.getCollegeId());
        m.put("fields", e.getFields());
        m.put("title", e.getTitle());
        m.put("available", e.getAvailable());
        m.put("loadCount", e.getLoadCount());
        Long done = taskMapper.selectCount(Wrappers.<ReviewTask>lambdaQuery()
                .eq(ReviewTask::getExpertId, e.getId()).eq(ReviewTask::getStatus, 1));
        m.put("doneCount", done == null ? 0 : done);
        return m;
    }

    public void save(Map<String, Object> body) {
        Long id = ParamUtil.longVal(body.get("id"));
        Expert e = id == null ? new Expert() : expertMapper.selectById(id);
        if (e == null) {
            throw new BizException(404, "专家不存在");
        }
        e.setUserId(ParamUtil.longVal(body.get("userId")));
        e.setCollegeId(ParamUtil.longVal(body.get("collegeId")));
        e.setFields(ParamUtil.str(body.get("fields")));
        e.setTitle(ParamUtil.str(body.get("title")));
        e.setAvailable(ParamUtil.intVal(body.get("available")) == null ? 1 : ParamUtil.intVal(body.get("available")));
        if (id == null) {
            e.setLoadCount(0);
            e.setCreateTime(LocalDateTime.now());
            expertMapper.insert(e);
        } else {
            expertMapper.updateById(e);
        }
    }

    public void toggleAvailable(Long id) {
        Expert e = expertMapper.selectById(id);
        if (e == null) {
            throw new BizException(404, "专家不存在");
        }
        e.setAvailable(e.getAvailable() != null && e.getAvailable() == 1 ? 0 : 1);
        expertMapper.updateById(e);
    }

    /**
     * 随机抽取：抽 3-5 人，自动回避同单位。
     * 已经抽过该申报的专家不再重复抽取。
     */
    @Transactional
    public List<Map<String, Object>> draw(Long applicationId, int count) {
        Application app = appMapper.selectById(applicationId);
        if (app == null) {
            throw new BizException(404, "申报记录不存在");
        }
        if (app.getHrStatus() == null || app.getHrStatus() != 1) {
            throw new BizException(400, "该申报未通过人事复审，不能进入专家评审");
        }
        int want = Math.max(3, Math.min(5, count <= 0 ? 3 : count));

        List<ReviewTask> exists = taskMapper.selectList(Wrappers.<ReviewTask>lambdaQuery()
                .eq(ReviewTask::getApplicationId, applicationId));
        if (!exists.isEmpty()) {
            throw new BizException(400, "该申报已抽取过 " + exists.size() + " 位专家，如需重抽请先作废");
        }

        List<Expert> pool = expertMapper.selectList(Wrappers.<Expert>lambdaQuery()
                .eq(Expert::getAvailable, 1));
        List<Expert> candidates = new ArrayList<>();
        for (Expert e : pool) {
            if (e.getCollegeId() != null && e.getCollegeId().equals(app.getCollegeId())) {
                continue; // 回避本单位
            }
            candidates.add(e);
        }
        if (candidates.size() < want) {
            throw new BizException(400, "可用专家不足（需 " + want + " 人，实际 " + candidates.size()
                    + " 人），请先补充专家库或停用同单位回避");
        }
        // 先打散保证随机性，再按已承担任务数升序排（稳定排序，同负载内部仍是随机顺序）
        Collections.shuffle(candidates);
        candidates.sort(Comparator.comparingInt(e -> e.getLoadCount() == null ? 0 : e.getLoadCount()));
        List<Map<String, Object>> picked = new ArrayList<>();
        for (int i = 0; i < want; i++) {
            Expert e = candidates.get(i);
            ReviewTask t = new ReviewTask();
            t.setApplicationId(applicationId);
            t.setExpertId(e.getId());
            t.setStatus(0);
            t.setSeq(i + 1);
            t.setCreateTime(LocalDateTime.now());
            taskMapper.insert(t);
            e.setLoadCount((e.getLoadCount() == null ? 0 : e.getLoadCount()) + 1);
            expertMapper.updateById(e);
            Map<String, Object> m = toMap(e);
            m.put("taskId", t.getId());
            m.put("seq", t.getSeq());
            picked.add(m);
        }
        return picked;
    }

    /** 查看某申报已抽的专家（人事处） */
    public List<Map<String, Object>> tasksOf(Long applicationId) {
        List<ReviewTask> list = taskMapper.selectList(Wrappers.<ReviewTask>lambdaQuery()
                .eq(ReviewTask::getApplicationId, applicationId).orderByAsc(ReviewTask::getSeq));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (ReviewTask t : list) {
            Expert e = expertMapper.selectById(t.getExpertId());
            Map<String, Object> m = e == null ? new HashMap<>() : toMap(e);
            m.put("taskId", t.getId());
            m.put("status", t.getStatus());
            m.put("score", t.getScore());
            m.put("seq", t.getSeq());
            m.put("comment", t.getComment());
            m.put("submitTime", t.getSubmitTime());
            rows.add(m);
        }
        return rows;
    }

    /** 作废该申报的抽取结果，允许重抽 */
    @Transactional
    public void revoke(Long applicationId) {
        List<ReviewTask> list = taskMapper.selectList(Wrappers.<ReviewTask>lambdaQuery()
                .eq(ReviewTask::getApplicationId, applicationId));
        for (ReviewTask t : list) {
            Expert e = expertMapper.selectById(t.getExpertId());
            if (e != null && e.getLoadCount() != null && e.getLoadCount() > 0) {
                e.setLoadCount(e.getLoadCount() - 1);
                expertMapper.updateById(e);
            }
            taskMapper.deleteById(t.getId());
        }
    }
}
