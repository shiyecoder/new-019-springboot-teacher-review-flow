package com.review.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.review.common.BizException;
import com.review.common.PageResult;
import com.review.entity.Application;
import com.review.entity.ReviewNotice;
import com.review.entity.SysNotice;
import com.review.mapper.ApplicationMapper;
import com.review.mapper.ReviewNoticeMapper;
import com.review.mapper.SysNoticeMapper;
import com.review.common.ParamUtil;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 评审通知与站内公告。
 * 评审通知是业务入口（一批评审一个通知），公告是面向全体的消息。
 */
@Service
public class NoticeService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ReviewNoticeMapper noticeMapper;
    private final SysNoticeMapper sysNoticeMapper;
    private final ApplicationMapper applicationMapper;

    public NoticeService(ReviewNoticeMapper noticeMapper, SysNoticeMapper sysNoticeMapper,
                         ApplicationMapper applicationMapper) {
        this.noticeMapper = noticeMapper;
        this.sysNoticeMapper = sysNoticeMapper;
        this.applicationMapper = applicationMapper;
    }

    public PageResult<Map<String, Object>> reviewPage(int page, int size, String level, Integer status, String kw) {
        LambdaQueryWrapper<ReviewNotice> q = Wrappers.<ReviewNotice>lambdaQuery();
        if (level != null && !level.isEmpty()) {
            q.eq(ReviewNotice::getLevel, level);
        }
        if (status != null) {
            q.eq(ReviewNotice::getStatus, status);
        }
        if (kw != null && !kw.isEmpty()) {
            q.like(ReviewNotice::getTitle, kw);
        }
        q.orderByDesc(ReviewNotice::getId);
        Page<ReviewNotice> p = noticeMapper.selectPage(new Page<>(page, Math.min(size, 100)), q);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (ReviewNotice r : p.getRecords()) {
            rows.add(toMap(r));
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    private Map<String, Object> toMap(ReviewNotice r) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", r.getId());
        m.put("noticeNo", r.getNoticeNo());
        m.put("title", r.getTitle());
        m.put("level", r.getLevel());
        m.put("quota", r.getQuota());
        m.put("startDate", r.getStartDate() == null ? null : r.getStartDate().toString());
        m.put("endDate", r.getEndDate() == null ? null : r.getEndDate().toString());
        m.put("conditions", r.getConditions());
        m.put("cover", r.getCover());
        m.put("status", r.getStatus());
        m.put("createTime", r.getCreateTime() == null ? null : r.getCreateTime().format(FMT));
        // 名额使用率：该通知下的申报数
        Long used = applicationMapper.selectCount(Wrappers.<Application>lambdaQuery()
                .eq(Application::getNoticeId, r.getId()));
        m.put("applied", used == null ? 0 : used);
        return m;
    }

    public List<Map<String, Object>> reviewList() {
        List<ReviewNotice> list = noticeMapper.selectList(Wrappers.<ReviewNotice>lambdaQuery()
                .orderByDesc(ReviewNotice::getId));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (ReviewNotice r : list) {
            rows.add(toMap(r));
        }
        return rows;
    }

    public ReviewNotice detail(Long id) {
        ReviewNotice r = noticeMapper.selectById(id);
        if (r == null) {
            throw new BizException(404, "评审通知不存在");
        }
        return r;
    }

    public void saveReview(Map<String, Object> body) {
        Long id = ParamUtil.longVal(body.get("id"));
        ReviewNotice r = id == null ? new ReviewNotice() : noticeMapper.selectById(id);
        if (r == null) {
            throw new BizException(404, "评审通知不存在");
        }
        r.setTitle(ParamUtil.str(body.get("title")));
        r.setLevel(ParamUtil.str(body.get("level")));
        r.setQuota(ParamUtil.intVal(body.get("quota")));
        r.setStartDate(ParamUtil.date(body.get("startDate")));
        r.setEndDate(ParamUtil.date(body.get("endDate")));
        r.setConditions(ParamUtil.str(body.get("conditions")));
        r.setCover(ParamUtil.str(body.get("cover")));
        r.setStatus(ParamUtil.intVal(body.get("status")) == null ? 0 : ParamUtil.intVal(body.get("status")));
        if (id == null) {
            String maxNo = "ZC-" + LocalDate.now().getYear() + "-";
            Long cnt = noticeMapper.selectCount(Wrappers.<ReviewNotice>lambdaQuery());
            r.setNoticeNo(maxNo + String.format("%03d", (cnt == null ? 0 : cnt) + 1));
            r.setCreateTime(LocalDateTime.now());
            r.setUpdateTime(LocalDateTime.now());
            noticeMapper.insert(r);
        } else {
            r.setUpdateTime(LocalDateTime.now());
            noticeMapper.updateById(r);
        }
    }

    public void updateReviewStatus(Long id, Integer status) {
        ReviewNotice r = detail(id);
        r.setStatus(status);
        r.setUpdateTime(LocalDateTime.now());
        noticeMapper.updateById(r);
    }

    public void deleteReview(Long id) {
        Long used = applicationMapper.selectCount(Wrappers.<Application>lambdaQuery()
                .eq(Application::getNoticeId, id));
        if (used != null && used > 0) {
            throw new BizException(400, "该通知下已有 " + used + " 份申报，不能删除，请改为结束评审");
        }
        noticeMapper.deleteById(id);
    }

    // ---------------- 站内公告
    public PageResult<Map<String, Object>> noticePage(int page, int size, Integer publishStatus) {
        LambdaQueryWrapper<SysNotice> q = Wrappers.<SysNotice>lambdaQuery();
        if (publishStatus != null) {
            q.eq(SysNotice::getPublishStatus, publishStatus);
        }
        q.orderByDesc(SysNotice::getId);
        Page<SysNotice> p = sysNoticeMapper.selectPage(new Page<>(page, Math.min(size, 100)), q);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysNotice n : p.getRecords()) {
            rows.add(sysMap(n));
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    public List<Map<String, Object>> noticeList() {
        List<SysNotice> list = sysNoticeMapper.selectList(Wrappers.<SysNotice>lambdaQuery()
                .eq(SysNotice::getPublishStatus, 1).orderByDesc(SysNotice::getPublishAt));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysNotice n : list) {
            rows.add(sysMap(n));
        }
        return rows;
    }

    private Map<String, Object> sysMap(SysNotice n) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", n.getId());
        m.put("title", n.getTitle());
        m.put("content", n.getContent());
        m.put("cover", n.getCover());
        m.put("targetRole", n.getTargetRole());
        m.put("publishStatus", n.getPublishStatus());
        m.put("publishAt", n.getPublishAt() == null ? null : n.getPublishAt().format(FMT));
        m.put("createTime", n.getCreateTime() == null ? null : n.getCreateTime().format(FMT));
        return m;
    }

    public void saveSysNotice(Map<String, Object> body) {
        Long id = ParamUtil.longVal(body.get("id"));
        SysNotice n = id == null ? new SysNotice() : sysNoticeMapper.selectById(id);
        if (n == null) {
            throw new BizException(404, "公告不存在");
        }
        n.setTitle(ParamUtil.str(body.get("title")));
        n.setContent(ParamUtil.str(body.get("content")));
        n.setCover(ParamUtil.str(body.get("cover")));
        n.setTargetRole(ParamUtil.str(body.get("targetRole")));
        Integer st = ParamUtil.intVal(body.get("publishStatus"));
        n.setPublishStatus(st == null ? 0 : st);
        if (st != null && st == 1) {
            n.setPublishAt(LocalDateTime.now());
        }
        if (id == null) {
            n.setCreateTime(LocalDateTime.now());
            sysNoticeMapper.insert(n);
        } else {
            sysNoticeMapper.updateById(n);
        }
    }

    public void updateSysStatus(Long id, Integer status) {
        SysNotice n = sysNoticeMapper.selectById(id);
        if (n == null) {
            throw new BizException(404, "公告不存在");
        }
        n.setPublishStatus(status);
        if (status != null && status == 1) {
            n.setPublishAt(LocalDateTime.now());
        }
        sysNoticeMapper.updateById(n);
    }

    public void deleteSysNotice(Long id) {
        sysNoticeMapper.deleteById(id);
    }
}
