package com.review.service;

import com.review.common.BizException;
import com.review.common.UserContext;
import com.review.entity.Application;
import com.review.mapper.ApplicationMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 两级审核：学院初审 → 人事复审。
 * 状态流转严格按需求文档：学院通过后人事才能审；退回后回到申报人补正。
 */
@Service
public class AuditService {

    private final ApplicationMapper appMapper;

    public AuditService(ApplicationMapper appMapper) {
        this.appMapper = appMapper;
    }

    @Transactional
    public void collegeAudit(Long id, boolean pass, String opinion) {
        Application app = appMapper.selectById(id);
        if (app == null) {
            throw new BizException(404, "申报记录不存在");
        }
        if (app.getCollegeStatus() != null && app.getCollegeStatus() != 0) {
            throw new BizException(400, "该申报已完成学院初审，不能重复审核");
        }
        if (pass && opinion != null && opinion.isEmpty()) {
            // 通过时不强制意见；退回时必须写清问题（逐项标注）
        }
        if (!pass && (opinion == null || opinion.trim().length() < 5)) {
            throw new BizException(400, "退回时必须填写补正说明（至少 5 个字）");
        }
        app.setCollegeStatus(pass ? 1 : 2);
        app.setCollegeOpinion(opinion);
        app.setCollegeAuditorId(UserContext.userId());
        app.setCollegeTime(LocalDateTime.now());
        if (!pass) {
            app.setHrStatus(0);
        }
        app.setUpdateTime(LocalDateTime.now());
        appMapper.updateById(app);
    }

    @Transactional
    public void hrAudit(Long id, boolean pass, String opinion) {
        Application app = appMapper.selectById(id);
        if (app == null) {
            throw new BizException(404, "申报记录不存在");
        }
        if (app.getCollegeStatus() == null || app.getCollegeStatus() != 1) {
            throw new BizException(400, "学院初审未通过，人事处不能复审");
        }
        if (app.getHrStatus() != null && app.getHrStatus() != 0) {
            throw new BizException(400, "该申报已完成人事复审");
        }
        if (!pass && (opinion == null || opinion.trim().length() < 5)) {
            throw new BizException(400, "退回时必须填写原因（至少 5 个字）");
        }
        app.setHrStatus(pass ? 1 : 2);
        app.setHrOpinion(opinion);
        app.setHrAuditorId(UserContext.userId());
        app.setHrTime(LocalDateTime.now());
        app.setUpdateTime(LocalDateTime.now());
        appMapper.updateById(app);
    }

    /** 批量通过：只处理处于待复审状态的记录，返回成功条数 */
    @Transactional
    public Map<String, Object> hrBatch(List<Long> ids, boolean pass, String opinion) {
        int ok = 0;
        int skip = 0;
        for (Long id : ids) {
            Application app = appMapper.selectById(id);
            if (app == null || app.getCollegeStatus() == null || app.getCollegeStatus() != 1
                    || (app.getHrStatus() != null && app.getHrStatus() != 0)) {
                skip++;
                continue;
            }
            app.setHrStatus(pass ? 1 : 2);
            app.setHrOpinion(opinion);
            app.setHrAuditorId(UserContext.userId());
            app.setHrTime(LocalDateTime.now());
            app.setUpdateTime(LocalDateTime.now());
            appMapper.updateById(app);
            ok++;
        }
        Map<String, Object> data = new HashMap<>();
        data.put("ok", ok);
        data.put("skip", skip);
        return data;
    }
}
