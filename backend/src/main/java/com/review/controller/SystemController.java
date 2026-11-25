package com.review.controller;

import com.review.common.LogOperation;
import com.review.common.ParamUtil;
import com.review.common.PageResult;
import com.review.common.ParamUtil;
import com.review.common.R;
import com.review.common.RequireRole;
import com.review.entity.College;
import com.review.service.SystemService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 系统管理：用户、角色、菜单、学院、操作日志。整类仅系统管理员可访问。
 */
@RestController
@RequestMapping("/api/system")
public class SystemController {

    private final SystemService systemService;

    public SystemController(SystemService systemService) {
        this.systemService = systemService;
    }

    @GetMapping("/user/page")
    @RequireRole({"admin"})
    public R<PageResult<Map<String, Object>>> userPage(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String kw,
            @RequestParam(required = false) String roleCode,
            @RequestParam(required = false) Long collegeId) {
        return R.ok(systemService.userPage(page, size, kw, roleCode, collegeId));
    }

    @PostMapping("/user")
    @RequireRole({"admin"})
    @LogOperation(module = "用户管理", action = "新增用户")
    public R<Void> createUser(@RequestBody Map<String, Object> body) {
        systemService.saveUser(body);
        return R.ok();
    }

    @PutMapping("/user/{id}")
    @RequireRole({"admin"})
    @LogOperation(module = "用户管理", action = "修改用户")
    public R<Void> updateUser(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        body.put("id", id);
        systemService.saveUser(body);
        return R.ok();
    }

    @PutMapping("/user/{id}/password")
    @RequireRole({"admin"})
    @LogOperation(module = "用户管理", action = "重置用户密码")
    public R<Void> resetPassword(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        systemService.resetPassword(id, ParamUtil.str(body.get("password")));
        return R.ok();
    }

    @PutMapping("/user/{id}/status")
    @RequireRole({"admin"})
    @LogOperation(module = "用户管理", action = "启用或停用用户")
    public R<Void> toggleUser(@PathVariable Long id) {
        systemService.toggleStatus(id);
        return R.ok();
    }

    @GetMapping("/role/list")
    @RequireRole({"admin"})
    public R<List<Map<String, Object>>> roleList() {
        return R.ok(systemService.roleList());
    }

    @PostMapping("/role")
    @RequireRole({"admin"})
    @LogOperation(module = "角色管理", action = "保存角色")
    public R<Void> saveRole(@RequestBody Map<String, Object> body) {
        systemService.saveRole(body);
        return R.ok();
    }

    @GetMapping("/role/{id}/menus")
    @RequireRole({"admin"})
    public R<List<Long>> roleMenus(@PathVariable Long id) {
        return R.ok(systemService.roleMenuIds(id));
    }

    @PutMapping("/role/{id}/menus")
    @RequireRole({"admin"})
    @LogOperation(module = "角色管理", action = "为角色分配菜单")
    @SuppressWarnings("unchecked")
    public R<Void> assignMenus(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        List<Long> ids = new ArrayList<>();
        Object raw = body.get("menuIds");
        if (raw instanceof List) {
            for (Object o : (List<Object>) raw) {
                Long v = ParamUtil.longVal(o);
                if (v != null) {
                    ids.add(v);
                }
            }
        }
        systemService.assignMenus(id, ids);
        return R.ok();
    }

    @GetMapping("/menu/tree")
    @RequireRole({"admin"})
    public R<List<Map<String, Object>>> menuTree() {
        return R.ok(systemService.menuTree(false));
    }

    /** 分配菜单用：排除「菜单管理」自身（assignable = 0），规范要求不可分配 */
    @GetMapping("/menu/assignable")
    @RequireRole({"admin"})
    public R<List<Map<String, Object>>> assignable() {
        return R.ok(systemService.menuTree(true));
    }

    @GetMapping("/college/list")
    public R<List<College>> collegeList() {
        return R.ok(systemService.collegeList());
    }

    @PostMapping("/college")
    @RequireRole({"admin"})
    @LogOperation(module = "学院管理", action = "保存学院")
    public R<Void> saveCollege(@RequestBody Map<String, Object> body) {
        systemService.saveCollege(body);
        return R.ok();
    }

    @DeleteMapping("/college/{id}")
    @RequireRole({"admin"})
    @LogOperation(module = "学院管理", action = "删除学院")
    public R<Void> deleteCollege(@PathVariable Long id) {
        systemService.deleteCollege(id);
        return R.ok();
    }

    @GetMapping("/log/page")
    @RequireRole({"admin"})
    public R<PageResult<Map<String, Object>>> logPage(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String module) {
        return R.ok(systemService.logPage(page, size, module));
    }
}
