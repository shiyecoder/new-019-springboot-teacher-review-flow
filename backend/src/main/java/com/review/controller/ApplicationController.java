package com.review.controller;

import com.review.common.LogOperation;
import com.review.common.ParamUtil;
import com.review.common.ParamUtil;
import com.review.common.PageResult;
import com.review.common.R;
import com.review.common.RequireRole;
import com.review.common.UserContext;
import com.review.service.ApplicationService;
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
 * 申报管理：列表按角色自动收窄数据范围（教师只看自己、学院只看本院、人事看全院）。
 */
@RestController
@RequestMapping("/api/application")
public class ApplicationController {

    private final ApplicationService appService;

    public ApplicationController(ApplicationService appService) {
        this.appService = appService;
    }

    @GetMapping("/page")
    public R<PageResult<Map<String, Object>>> page(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String kw,
            @RequestParam(required = false) Long collegeId,
            @RequestParam(required = false) Long noticeId,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) Integer collegeStatus,
            @RequestParam(required = false) Integer hrStatus,
            @RequestParam(required = false) Integer finalStatus,
            @RequestParam(required = false) String stage) {
        String role = UserContext.roleCode();
        Long scopedCollege = collegeId;
        Long teacherId = null;
        if ("teacher".equals(role)) {
            teacherId = UserContext.userId();
        } else if ("college".equals(role)) {
            // 学院初审员只能看本学院
            scopedCollege = UserContext.get().getCollegeId();
        }
        return R.ok(appService.page(page, size, kw, scopedCollege, noticeId, teacherId,
                title, collegeStatus, hrStatus, finalStatus, stage));
    }

    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        return R.ok(appService.detail(id));
    }

    @GetMapping("/{id}/progress")
    public R<Map<String, Object>> progress(@PathVariable Long id) {
        return R.ok(appService.progress(id));
    }

    @GetMapping("/{id}/materials")
    public R<List<Map<String, Object>>> materials(@PathVariable Long id) {
        return R.ok(appService.materials(id));
    }

    @GetMapping("/mine")
    public R<Map<String, Object>> mine() {
        return R.ok(appService.mine(UserContext.userId()));
    }

    @PostMapping("/precheck")
    @RequireRole({"teacher", "admin"})
    public R<Map<String, Object>> precheck(@RequestBody Map<String, Object> body) {
        Long teacherId = ParamUtil.longVal(body.get("teacherId"));
        if (teacherId == null) {
            teacherId = UserContext.userId();
        }
        return R.ok(appService.precheck(teacherId, ParamUtil.intVal(body.get("materialCount"))));
    }

    @PostMapping
    @RequireRole({"teacher", "admin"})
    @LogOperation(module = "申报管理", action = "提交职称申报")
    public R<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        body.putIfAbsent("teacherId", UserContext.userId());
        return R.ok(appService.save(body, true));
    }

    @PutMapping("/{id}")
    @RequireRole({"teacher", "admin"})
    @LogOperation(module = "申报管理", action = "修改申报材料")
    public R<Map<String, Object>> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        body.put("id", id);
        return R.ok(appService.save(body, false));
    }

    @DeleteMapping("/{id}")
    @RequireRole({"teacher", "admin"})
    @LogOperation(module = "申报管理", action = "删除申报")
    public R<Void> delete(@PathVariable Long id) {
        appService.deleteApplication(id);
        return R.ok();
    }

    @PostMapping("/material")
    @RequireRole({"teacher", "admin"})
    @LogOperation(module = "申报管理", action = "新增材料条目")
    public R<Long> addMaterial(@RequestBody Map<String, Object> body) {
        return R.ok(appService.addMaterial(body));
    }

    @DeleteMapping("/material/{id}")
    @RequireRole({"teacher", "admin"})
    @LogOperation(module = "申报管理", action = "删除材料条目")
    public R<Void> deleteMaterial(@PathVariable Long id) {
        appService.deleteMaterial(id);
        return R.ok();
    }
}
