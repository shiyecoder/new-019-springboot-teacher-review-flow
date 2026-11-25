package com.review.controller;

import com.review.common.LogOperation;
import com.review.common.ParamUtil;
import com.review.common.ParamUtil;
import com.review.common.R;
import com.review.common.RequireRole;
import com.review.service.AuditService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 审核流转：学院初审 / 人事复审（含批量通过）。
 */
@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @PutMapping("/college/{id}")
    @RequireRole({"college", "admin"})
    @LogOperation(module = "审核流转", action = "学院初审")
    public R<Void> collegeAudit(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        boolean pass = Boolean.TRUE.equals(body.get("pass"))
                || "1".equals(String.valueOf(body.get("pass")))
                || "true".equals(String.valueOf(body.get("pass")));
        auditService.collegeAudit(id, pass, ParamUtil.str(body.get("opinion")));
        return R.ok();
    }

    @PutMapping("/hr/{id}")
    @RequireRole({"hr", "admin"})
    @LogOperation(module = "审核流转", action = "人事复审")
    public R<Void> hrAudit(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        boolean pass = Boolean.TRUE.equals(body.get("pass"))
                || "1".equals(String.valueOf(body.get("pass")))
                || "true".equals(String.valueOf(body.get("pass")));
        auditService.hrAudit(id, pass, ParamUtil.str(body.get("opinion")));
        return R.ok();
    }

    @PutMapping("/hr/batch")
    @RequireRole({"hr", "admin"})
    @LogOperation(module = "审核流转", action = "人事批量复审")
    @SuppressWarnings("unchecked")
    public R<Map<String, Object>> hrBatch(@RequestBody Map<String, Object> body) {
        List<Long> ids = new ArrayList<>();
        Object raw = body.get("ids");
        if (raw instanceof List) {
            for (Object o : (List<Object>) raw) {
                Long v = ParamUtil.longVal(o);
                if (v != null) {
                    ids.add(v);
                }
            }
        }
        if (ids.isEmpty()) {
            Map<String, Object> empty = new HashMap<>();
            empty.put("ok", 0);
            empty.put("skip", 0);
            return R.ok(empty);
        }
        boolean pass = !"false".equals(String.valueOf(body.get("pass")));
        return R.ok(auditService.hrBatch(ids, pass, ParamUtil.str(body.get("opinion"))));
    }
}
