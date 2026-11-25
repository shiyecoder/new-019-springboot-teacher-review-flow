package com.review.controller;

import com.review.common.LogOperation;
import com.review.common.ParamUtil;
import com.review.common.ParamUtil;
import com.review.common.PageResult;
import com.review.common.R;
import com.review.common.RequireRole;
import com.review.service.ExpertService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 专家库维护与随机抽取。
 */
@RestController
@RequestMapping("/api/expert")
public class ExpertController {

    private final ExpertService expertService;

    public ExpertController(ExpertService expertService) {
        this.expertService = expertService;
    }

    @GetMapping("/page")
    @RequireRole({"admin", "hr"})
    public R<PageResult<Map<String, Object>>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String fields,
            @RequestParam(required = false) Integer available) {
        return R.ok(expertService.page(page, size, fields, available));
    }

    @PostMapping
    @RequireRole({"admin", "hr"})
    @LogOperation(module = "专家库", action = "新增评审专家")
    public R<Void> create(@RequestBody Map<String, Object> body) {
        expertService.save(body);
        return R.ok();
    }

    @PutMapping("/{id}")
    @RequireRole({"admin", "hr"})
    @LogOperation(module = "专家库", action = "修改评审专家")
    public R<Void> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        body.put("id", id);
        expertService.save(body);
        return R.ok();
    }

    @PutMapping("/{id}/available")
    @RequireRole({"admin", "hr"})
    @LogOperation(module = "专家库", action = "切换专家可抽状态")
    public R<Void> toggle(@PathVariable Long id) {
        expertService.toggleAvailable(id);
        return R.ok();
    }

    @PostMapping("/draw")
    @RequireRole({"admin", "hr"})
    @LogOperation(module = "专家抽取", action = "随机抽取评审专家")
    public R<List<Map<String, Object>>> draw(@RequestBody Map<String, Object> body) {
        Long applicationId = ParamUtil.longVal(body.get("applicationId"));
        Integer count = ParamUtil.intVal(body.get("count"));
        return R.ok(expertService.draw(applicationId, count == null ? 3 : count));
    }

    @GetMapping("/tasks/{applicationId}")
    @RequireRole({"admin", "hr"})
    public R<List<Map<String, Object>>> tasks(@PathVariable Long applicationId) {
        return R.ok(expertService.tasksOf(applicationId));
    }

    @DeleteMapping("/tasks/{applicationId}")
    @RequireRole({"admin", "hr"})
    @LogOperation(module = "专家抽取", action = "作废抽取结果")
    public R<Void> revoke(@PathVariable Long applicationId) {
        expertService.revoke(applicationId);
        return R.ok();
    }
}
