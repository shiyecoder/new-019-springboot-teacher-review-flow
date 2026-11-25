package com.review.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.review.common.BizException;
import com.review.common.ParamUtil;
import com.review.entity.Application;
import com.review.entity.Expert;
import com.review.entity.ReviewNotice;
import com.review.entity.ReviewTask;
import com.review.mapper.ApplicationMapper;
import com.review.mapper.ExpertMapper;
import com.review.mapper.ReviewNoticeMapper;
import com.review.mapper.ReviewTaskMapper;
import com.review.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 专家打分与分数汇总。
 *
 * 汇总规则（需求文档 3.4-4）：去掉一个最高分和一个最低分后取平均；
 * 评审任务全部提交后写回申报表 total_score，并重排该批次的 rank_no。
 */
@Service
public class ReviewService {

    private final ReviewTaskMapper taskMapper;
    private final ApplicationMapper appMapper;
    private final ExpertMapper expertMapper;
    private final SysUserMapper userMapper;
    private final ReviewNoticeMapper noticeMapper;

    public ReviewService(ReviewTaskMapper taskMapper, ApplicationMapper appMapper,
                         ExpertMapper expertMapper, SysUserMapper userMapper,
                         ReviewNoticeMapper noticeMapper) {
        this.taskMapper = taskMapper;
        this.appMapper = appMapper;
        this.expertMapper = expertMapper;
        this.userMapper = userMapper;
        this.noticeMapper = noticeMapper;
    }

    public Long expertIdOf(Long userId) {
        Long id = expertIdOrNull(userId);
        if (id == null) {
            throw new BizException(403, "当前账号不是评审专家");
        }
        return id;
    }

    /** 管理员账号可能没有专家档案，此时「我的评审」应为空列表而不是报错 */
    public Long expertIdOrNull(Long userId) {
        Expert e = expertMapper.selectOne(Wrappers.<Expert>lambdaQuery()
                .eq(Expert::getUserId, userId).last("limit 1"));
        return e == null ? null : e.getId();
    }

    public List<Map<String, Object>> myTasks(Long expertId, Integer status) {
        return appMapper.selectMyTasks(expertId, status);
    }

    /** 盲审任务详情：只返回材料与申报职称，不含姓名与单位 */
    public Map<String, Object> taskDetail(Long taskId, Long expertId) {
        ReviewTask t = taskMapper.selectById(taskId);
        if (t == null) {
            throw new BizException(404, "评审任务不存在");
        }
        if (expertId != null && !expertId.equals(t.getExpertId())) {
            throw new BizException(403, "只能查看分配给自己的评审任务");
        }
        Application app = appMapper.selectById(t.getApplicationId());
        if (app == null) {
            throw new BizException(404, "申报记录不存在");
        }
        Map<String, Object> data = new HashMap<>();
        data.put("taskId", t.getId());
        data.put("status", t.getStatus());
        data.put("score", t.getScore());
        data.put("comment", t.getComment());
        data.put("dimensionScores", t.getDimensionScores());
        data.put("appNo", app.getAppNo());
        data.put("title", app.getTitle());
        data.put("materials", app.getMaterials());
        data.put("items", appMapper.selectBlindMaterials(taskId));
        return data;
    }

    @Transactional
    public Map<String, Object> submit(Map<String, Object> body, Long expertId) {
        Long taskId = ParamUtil.longVal(body.get("taskId"));
        ReviewTask t = taskMapper.selectById(taskId);
        if (t == null) {
            throw new BizException(404, "评审任务不存在");
        }
        if (expertId != null && !expertId.equals(t.getExpertId())) {
            throw new BizException(403, "只能提交自己的评审任务");
        }
        if (t.getStatus() != null && t.getStatus() == 1) {
            throw new BizException(400, "该任务已提交，评分不可修改");
        }
        BigDecimal score = ParamUtil.decimal(body.get("score"));
        if (score == null) {
            throw new BizException(400, "请填写总分");
        }
        if (score.doubleValue() < 0 || score.doubleValue() > 100) {
            throw new BizException(400, "总分需在 0-100 之间");
        }
        String comment = ParamUtil.str(body.get("comment"));
        if (comment == null || comment.trim().length() < 10) {
            throw new BizException(400, "评审意见不少于 10 个字");
        }
        t.setScore(score.setScale(2, RoundingMode.HALF_UP));
        t.setDimensionScores(ParamUtil.str(body.get("dimensionScores")));
        t.setComment(comment);
        t.setStatus(1);
        t.setSubmitTime(LocalDateTime.now());
        taskMapper.updateById(t);

        summarize(t.getApplicationId());

        Map<String, Object> data = new HashMap<>();
        data.put("taskId", taskId);
        data.put("score", t.getScore());
        return data;
    }

    /** 汇总某个申报的所有已提交分数，写回申报表 */
    @Transactional
    public void summarize(Long applicationId) {
        List<ReviewTask> all = taskMapper.selectList(Wrappers.<ReviewTask>lambdaQuery()
                .eq(ReviewTask::getApplicationId, applicationId));
        List<BigDecimal> scores = new ArrayList<>();
        boolean pending = false;
        for (ReviewTask t : all) {
            if (t.getStatus() != null && t.getStatus() == 1 && t.getScore() != null) {
                scores.add(t.getScore());
            } else {
                pending = true;
            }
        }
        Application app = appMapper.selectById(applicationId);
        if (app == null || scores.isEmpty()) {
            return;
        }
        BigDecimal total;
        if (scores.size() >= 3) {
            // 去掉一个最高分与一个最低分
            scores.sort(Comparator.naturalOrder());
            List<BigDecimal> cut = scores.subList(1, scores.size() - 1);
            BigDecimal sum = BigDecimal.ZERO;
            for (BigDecimal s : cut) {
                sum = sum.add(s);
            }
            total = sum.divide(new BigDecimal(cut.size()), 2, RoundingMode.HALF_UP);
        } else {
            BigDecimal sum = BigDecimal.ZERO;
            for (BigDecimal s : scores) {
                sum = sum.add(s);
            }
            total = sum.divide(new BigDecimal(scores.size()), 2, RoundingMode.HALF_UP);
        }
        app.setTotalScore(total);
        // 全部提交后仍保持「评审中」，等公示时由人事处按名额确定通过名单
        app.setUpdateTime(LocalDateTime.now());
        appMapper.updateById(app);
        refreshRank(app.getNoticeId());
    }

    /** 按评审通知重排名次（只排完成了全部评审任务的申报） */
    public void refreshRank(Long noticeId) {
        if (noticeId == null) {
            return;
        }
        List<Application> list = appMapper.selectList(Wrappers.<Application>lambdaQuery()
                .eq(Application::getNoticeId, noticeId)
                .isNotNull(Application::getTotalScore)
                .orderByDesc(Application::getTotalScore));
        int rank = 0;
        for (Application a : list) {
            rank++;
            if (a.getRankNo() == null || a.getRankNo() != rank) {
                a.setRankNo(rank);
                appMapper.updateById(a);
            }
        }
    }

    /**
     * 发起公示：按最终得分排名，取通知名额内的申报置为「通过」，其余置为「未通过」。
     * 对应需求文档流程第 6 步「汇总分数排名，公示无异议后发文」。
     */
    @Transactional
    public Map<String, Object> publish(Long noticeId) {
        ReviewNotice notice = noticeMapper.selectById(noticeId);
        if (notice == null) {
            throw new BizException(404, "评审通知不存在");
        }
        List<Application> list = appMapper.selectList(Wrappers.<Application>lambdaQuery()
                .eq(Application::getNoticeId, noticeId)
                .eq(Application::getHrStatus, 1)
                .isNotNull(Application::getTotalScore)
                .orderByDesc(Application::getTotalScore));
        int quota = notice.getQuota() == null ? 0 : notice.getQuota();
        int pass = 0;
        int rank = 0;
        for (Application a : list) {
            rank++;
            a.setRankNo(rank);
            a.setFinalStatus(rank <= quota ? 1 : 2);
            if (rank <= quota) {
                pass++;
            }
            appMapper.updateById(a);
        }
        notice.setStatus(3);
        notice.setUpdateTime(LocalDateTime.now());
        noticeMapper.updateById(notice);

        Map<String, Object> data = new HashMap<>();
        data.put("total", list.size());
        data.put("passed", pass);
        data.put("quota", quota);
        return data;
    }

    /** 人事处查看某申报的评分明细（含专家姓名，仅人事处可见） */
    public Map<String, Object> detail(Long applicationId) {
        Map<String, Object> app = appMapper.selectDetail(applicationId);
        if (app == null) {
            throw new BizException(404, "申报记录不存在");
        }
        List<Map<String, Object>> tasks = new ArrayList<>();
        for (ReviewTask t : taskMapper.selectList(Wrappers.<ReviewTask>lambdaQuery()
                .eq(ReviewTask::getApplicationId, applicationId).orderByAsc(ReviewTask::getSeq))) {
            Expert e = expertMapper.selectById(t.getExpertId());
            Map<String, Object> m = new HashMap<>();
            m.put("taskId", t.getId());
            String name = e == null ? "—" : (userMapper.selectById(e.getUserId()) == null
                    ? "—" : userMapper.selectById(e.getUserId()).getRealName());
            m.put("expertName", name);
            m.put("fields", e == null ? "" : e.getFields());
            m.put("score", t.getScore());
            m.put("status", t.getStatus());
            m.put("comment", t.getComment());
            m.put("submitTime", t.getSubmitTime());
            tasks.add(m);
        }
        Map<String, Object> data = new HashMap<>();
        data.put("application", app);
        data.put("tasks", tasks);
        return data;
    }
}
