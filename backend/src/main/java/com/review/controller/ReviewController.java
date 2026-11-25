package com.review.controller;

import com.review.common.LogOperation;
import com.review.common.ParamUtil;
import com.review.common.R;
import com.review.common.RequireRole;
import com.review.common.UserContext;
import com.review.service.ApplicationService;
import com.review.service.ReviewService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 专家评审：我的任务、盲审详情、提交打分、结果汇总。
 */
@RestController
@RequestMapping("/api/review")
public class ReviewController {

    private final ReviewService reviewService;
    private final ApplicationService appService;

    public ReviewController(ReviewService reviewService, ApplicationService appService) {
        this.reviewService = reviewService;
        this.appService = appService;
    }

    @GetMapping("/my-tasks")
    @RequireRole({"expert", "admin"})
    public R<List<Map<String, Object>>> myTasks(@RequestParam(required = false) Integer status) {
        Long expertId = reviewService.expertIdOrNull(UserContext.userId());
        // 管理员没有专家档案时直接返回空列表，避免「我的评审」页报错
        if (expertId == null) {
            return R.ok(new java.util.ArrayList<>());
        }
        return R.ok(reviewService.myTasks(expertId, status));
    }

    @GetMapping("/task/{id}")
    @RequireRole({"expert", "admin"})
    public R<Map<String, Object>> task(@PathVariable Long id) {
        Long expertId = reviewService.expertIdOf(UserContext.userId());
        return R.ok(reviewService.taskDetail(id, expertId));
    }

    @PostMapping("/submit")
    @RequireRole({"expert", "admin"})
    @LogOperation(module = "专家评审", action = "提交盲审评分")
    public R<Map<String, Object>> submit(@RequestBody Map<String, Object> body) {
        Long expertId = reviewService.expertIdOf(UserContext.userId());
        return R.ok(reviewService.submit(body, expertId));
    }

    @GetMapping("/result")
    @RequireRole({"admin", "hr", "expert", "college"})
    public R<Map<String, Object>> result(@RequestParam(required = false) Long noticeId) {
        return R.ok(appService.result(noticeId));
    }

    /** 发起公示：按名额确定通过名单 */
    @PostMapping("/publish")
    @RequireRole({"admin", "hr"})
    @LogOperation(module = "结果公示", action = "发起评审结果公示")
    public R<Map<String, Object>> publish(@RequestBody Map<String, Object> body) {
        Long noticeId = ParamUtil.longVal(body.get("noticeId"));
        if (noticeId == null) {
            throw new com.review.common.BizException(400, "请选择要公示的评审通知");
        }
        return R.ok(reviewService.publish(noticeId));
    }

    @GetMapping("/detail/{applicationId}")
    @RequireRole({"admin", "hr"})
    public R<Map<String, Object>> detail(@PathVariable Long applicationId) {
        return R.ok(reviewService.detail(applicationId));
    }
}
