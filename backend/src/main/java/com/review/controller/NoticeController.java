package com.review.controller;

import com.review.common.LogOperation;
import com.review.common.ParamUtil;
import com.review.common.ParamUtil;
import com.review.common.PageResult;
import com.review.common.R;
import com.review.common.RequireRole;
import com.review.entity.ReviewNotice;
import com.review.service.NoticeService;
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
 * 评审通知 + 站内公告。
 * 通知的新增/修改只允许人事处与系统管理员操作；查询对所有登录角色开放。
 */
@RestController
@RequestMapping("/api")
public class NoticeController {

    private final NoticeService noticeService;

    public NoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    @GetMapping("/review-notice/page")
    public R<PageResult<Map<String, Object>>> reviewPage(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String level,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String kw) {
        return R.ok(noticeService.reviewPage(page, size, level, status, kw));
    }

    @GetMapping("/review-notice/list")
    public R<List<Map<String, Object>>> reviewList() {
        return R.ok(noticeService.reviewList());
    }

    @GetMapping("/review-notice/{id}")
    public R<ReviewNotice> reviewDetail(@PathVariable Long id) {
        return R.ok(noticeService.detail(id));
    }

    @PostMapping("/review-notice")
    @RequireRole({"admin", "hr"})
    @LogOperation(module = "评审通知", action = "新增评审通知")
    public R<Map<String, Object>> createReview(@RequestBody Map<String, Object> body) {
        noticeService.saveReview(body);
        return R.ok();
    }

    @PutMapping("/review-notice/{id}")
    @RequireRole({"admin", "hr"})
    @LogOperation(module = "评审通知", action = "修改评审通知")
    public R<Void> updateReview(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        body.put("id", id);
        noticeService.saveReview(body);
        return R.ok();
    }

    @PutMapping("/review-notice/{id}/status")
    @RequireRole({"admin", "hr"})
    @LogOperation(module = "评审通知", action = "变更评审状态")
    public R<Void> updateReviewStatus(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        noticeService.updateReviewStatus(id, ParamUtil.intVal(body.get("status")));
        return R.ok();
    }

    @DeleteMapping("/review-notice/{id}")
    @RequireRole({"admin", "hr"})
    @LogOperation(module = "评审通知", action = "删除评审通知")
    public R<Void> deleteReview(@PathVariable Long id) {
        noticeService.deleteReview(id);
        return R.ok();
    }

    // ---------------- 站内公告
    @GetMapping("/notice/page")
    public R<PageResult<Map<String, Object>>> noticePage(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Integer publishStatus) {
        return R.ok(noticeService.noticePage(page, size, publishStatus));
    }

    @GetMapping("/notice/list")
    public R<List<Map<String, Object>>> noticeList() {
        return R.ok(noticeService.noticeList());
    }

    @PostMapping("/notice")
    @RequireRole({"admin", "hr"})
    @LogOperation(module = "公告管理", action = "发布公告")
    public R<Void> createNotice(@RequestBody Map<String, Object> body) {
        noticeService.saveSysNotice(body);
        return R.ok();
    }

    @PutMapping("/notice/{id}")
    @RequireRole({"admin", "hr"})
    @LogOperation(module = "公告管理", action = "修改公告")
    public R<Void> updateNotice(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        body.put("id", id);
        noticeService.saveSysNotice(body);
        return R.ok();
    }

    @PutMapping("/notice/{id}/status")
    @RequireRole({"admin", "hr"})
    @LogOperation(module = "公告管理", action = "变更公告状态")
    public R<Void> updateNoticeStatus(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        noticeService.updateSysStatus(id, ParamUtil.intVal(body.get("status")));
        return R.ok();
    }

    @DeleteMapping("/notice/{id}")
    @RequireRole({"admin", "hr"})
    @LogOperation(module = "公告管理", action = "删除公告")
    public R<Void> deleteNotice(@PathVariable Long id) {
        noticeService.deleteSysNotice(id);
        return R.ok();
    }
}
