package com.review.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.review.common.BizException;
import com.review.common.PageResult;
import com.review.common.UserContext;
import com.review.entity.College;
import com.review.entity.SysDict;
import com.review.entity.SysMenu;
import com.review.entity.SysOperationLog;
import com.review.entity.SysRole;
import com.review.entity.SysRoleMenu;
import com.review.entity.SysUser;
import com.review.mapper.CollegeMapper;
import com.review.mapper.SysDictMapper;
import com.review.mapper.SysMenuMapper;
import com.review.mapper.SysOperationLogMapper;
import com.review.mapper.SysRoleMapper;
import com.review.mapper.SysRoleMenuMapper;
import com.review.mapper.SysUserMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 系统管理：用户、角色、菜单、学院、字典、操作日志。
 */
@Service
public class SystemService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final CollegeMapper collegeMapper;
    private final SysDictMapper dictMapper;
    private final SysOperationLogMapper logMapper;
    private final Lookup lookup;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public SystemService(SysUserMapper userMapper, SysRoleMapper roleMapper, SysMenuMapper menuMapper,
                         SysRoleMenuMapper roleMenuMapper, CollegeMapper collegeMapper,
                         SysDictMapper dictMapper, SysOperationLogMapper logMapper, Lookup lookup) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.menuMapper = menuMapper;
        this.roleMenuMapper = roleMenuMapper;
        this.collegeMapper = collegeMapper;
        this.dictMapper = dictMapper;
        this.logMapper = logMapper;
        this.lookup = lookup;
    }

    // ---------------- 用户
    public PageResult<Map<String, Object>> userPage(int page, int size, String kw, String roleCode, Long collegeId) {
        LambdaQueryWrapper<SysUser> q = Wrappers.<SysUser>lambdaQuery();
        if (kw != null && !kw.isEmpty()) {
            q.and(w -> w.like(SysUser::getRealName, kw).or().like(SysUser::getUsername, kw)
                    .or().like(SysUser::getPhone, kw));
        }
        if (roleCode != null && !roleCode.isEmpty()) {
            q.eq(SysUser::getRoleCode, roleCode);
        }
        if (collegeId != null) {
            q.eq(SysUser::getCollegeId, collegeId);
        }
        q.orderByDesc(SysUser::getId);
        Page<SysUser> p = userMapper.selectPage(new Page<>(page, Math.min(size, 100)), q);
        Map<Long, String> colleges = lookup.collegeNames();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysUser u : p.getRecords()) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", u.getId());
            m.put("username", u.getUsername());
            m.put("realName", u.getRealName());
            m.put("phone", u.getPhone());
            m.put("avatar", u.getAvatar());
            m.put("roleCode", u.getRoleCode());
            m.put("roleName", roleName(u.getRoleCode()));
            m.put("collegeId", u.getCollegeId());
            m.put("collegeName", colleges.getOrDefault(u.getCollegeId(), "—"));
            m.put("titleLevel", u.getTitleLevel());
            m.put("status", u.getStatus());
            m.put("lastLoginAt", u.getLastLoginAt());
            m.put("createTime", u.getCreateTime());
            rows.add(m);
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }

    private String roleName(String code) {
        SysRole r = roleMapper.selectOne(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getCode, code).last("limit 1"));
        return r == null ? code : r.getName();
    }

    @Transactional
    public void saveUser(Map<String, Object> body) {
        Long id = body.get("id") == null ? null : Long.valueOf(String.valueOf(body.get("id")));
        SysUser u = id == null ? new SysUser() : userMapper.selectById(id);
        if (u == null) {
            throw new BizException(404, "用户不存在");
        }
        u.setUsername(String.valueOf(body.get("username")));
        u.setRealName(String.valueOf(body.get("realName")));
        u.setPhone(body.get("phone") == null ? null : String.valueOf(body.get("phone")));
        u.setRoleCode(String.valueOf(body.get("roleCode")));
        u.setCollegeId(body.get("collegeId") == null ? null : Long.valueOf(String.valueOf(body.get("collegeId"))));
        u.setTitleLevel(body.get("titleLevel") == null ? null : String.valueOf(body.get("titleLevel")));
        if (body.get("avatar") != null) {
            u.setAvatar(String.valueOf(body.get("avatar")));
        }
        if (id == null) {
            String pwd = body.get("password") == null ? "123456" : String.valueOf(body.get("password"));
            u.setPassword(encoder.encode(pwd));
            u.setStatus(1);
            u.setWorkYears(8);
            u.setTeachingHours(320);
            userMapper.insert(u);
        } else {
            userMapper.updateById(u);
        }
    }

    public void resetPassword(Long id, String password) {
        SysUser u = userMapper.selectById(id);
        if (u == null) {
            throw new BizException(404, "用户不存在");
        }
        u.setPassword(encoder.encode(password == null || password.isEmpty() ? "123456" : password));
        userMapper.updateById(u);
    }

    public void toggleStatus(Long id) {
        SysUser u = userMapper.selectById(id);
        if (u == null) {
            throw new BizException(404, "用户不存在");
        }
        if (u.getId().equals(UserContext.userId())) {
            throw new BizException(400, "不能停用当前登录账号");
        }
        u.setStatus(u.getStatus() != null && u.getStatus() == 1 ? 0 : 1);
        userMapper.updateById(u);
    }

    // ---------------- 角色
    public List<Map<String, Object>> roleList() {
        List<SysRole> roles = roleMapper.selectList(Wrappers.<SysRole>lambdaQuery().orderByAsc(SysRole::getId));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysRole r : roles) {
            int menuCount = roleMenuMapper.selectCount(Wrappers.<SysRoleMenu>lambdaQuery()
                    .eq(SysRoleMenu::getRoleId, r.getId())).intValue();
            Map<String, Object> m = new HashMap<>();
            m.put("id", r.getId());
            m.put("code", r.getCode());
            m.put("name", r.getName());
            m.put("permissions", r.getPermissions());
            m.put("remark", r.getRemark());
            m.put("menuCount", menuCount);
            rows.add(m);
        }
        return rows;
    }

    public void saveRole(Map<String, Object> body) {
        Long id = body.get("id") == null ? null : Long.valueOf(String.valueOf(body.get("id")));
        SysRole r = id == null ? new SysRole() : roleMapper.selectById(id);
        if (r == null) {
            throw new BizException(404, "角色不存在");
        }
        r.setCode(String.valueOf(body.get("code")));
        r.setName(String.valueOf(body.get("name")));
        r.setPermissions(body.get("permissions") == null ? "[]" : String.valueOf(body.get("permissions")));
        r.setRemark(body.get("remark") == null ? null : String.valueOf(body.get("remark")));
        if (id == null) {
            r.setCreateTime(LocalDateTime.now());
            roleMapper.insert(r);
        } else {
            roleMapper.updateById(r);
        }
    }

    @Transactional
    public void assignMenus(Long roleId, List<Long> menuIds) {
        roleMenuMapper.delete(Wrappers.<SysRoleMenu>lambdaQuery().eq(SysRoleMenu::getRoleId, roleId));
        for (Long mid : menuIds) {
            SysMenu m = menuMapper.selectById(mid);
            // assignable = 0 的是「菜单管理」自身，规范要求不可分配
            if (m == null || (m.getAssignable() != null && m.getAssignable() == 0)) {
                continue;
            }
            SysRoleMenu rel = new SysRoleMenu();
            rel.setRoleId(roleId);
            rel.setMenuId(mid);
            roleMenuMapper.insert(rel);
        }
    }

    public List<Long> roleMenuIds(Long roleId) {
        return roleMenuMapper.selectList(Wrappers.<SysRoleMenu>lambdaQuery()
                        .eq(SysRoleMenu::getRoleId, roleId))
                .stream().map(SysRoleMenu::getMenuId).collect(Collectors.toList());
    }

    // ---------------- 菜单
    public List<Map<String, Object>> menuTree(boolean onlyAssignable) {
        LambdaQueryWrapper<SysMenu> q = Wrappers.<SysMenu>lambdaQuery().orderByAsc(SysMenu::getSort);
        if (onlyAssignable) {
            q.ne(SysMenu::getAssignable, 0);
        }
        List<SysMenu> all = menuMapper.selectList(q);
        Map<Long, List<SysMenu>> byParent = all.stream()
                .collect(Collectors.groupingBy(m -> m.getParentId() == null ? 0L : m.getParentId(),
                        LinkedHashMap::new, Collectors.toList()));
        List<Map<String, Object>> tree = new ArrayList<>();
        for (SysMenu root : byParent.getOrDefault(0L, new ArrayList<>())) {
            Map<String, Object> node = node(root);
            List<Map<String, Object>> children = new ArrayList<>();
            for (SysMenu c : byParent.getOrDefault(root.getId(), new ArrayList<>())) {
                children.add(node(c));
            }
            node.put("children", children);
            tree.add(node);
        }
        return tree;
    }

    private Map<String, Object> node(SysMenu m) {
        Map<String, Object> n = new HashMap<>();
        n.put("id", m.getId());
        n.put("name", m.getName());
        n.put("path", m.getPath());
        n.put("icon", m.getIcon());
        n.put("sort", m.getSort());
        n.put("visible", m.getVisible());
        n.put("assignable", m.getAssignable());
        return n;
    }

    // ---------------- 学院
    public List<College> collegeList() {
        return lookup.colleges();
    }

    public void saveCollege(Map<String, Object> body) {
        Long id = body.get("id") == null ? null : Long.valueOf(String.valueOf(body.get("id")));
        College c = id == null ? new College() : collegeMapper.selectById(id);
        if (c == null) {
            throw new BizException(404, "学院不存在");
        }
        c.setName(String.valueOf(body.get("name")));
        c.setCode(String.valueOf(body.get("code")));
        c.setDean(body.get("dean") == null ? null : String.valueOf(body.get("dean")));
        c.setSort(body.get("sort") == null ? 99 : Integer.valueOf(String.valueOf(body.get("sort"))));
        if (id == null) {
            c.setCreateTime(LocalDateTime.now());
            collegeMapper.insert(c);
        } else {
            collegeMapper.updateById(c);
        }
    }

    public void deleteCollege(Long id) {
        Long used = userMapper.selectCount(Wrappers.<SysUser>lambdaQuery().eq(SysUser::getCollegeId, id));
        if (used != null && used > 0) {
            throw new BizException(400, "该学院下还有用户，不能删除");
        }
        collegeMapper.deleteById(id);
    }

    // ---------------- 字典与日志
    public List<SysDict> dict(String type) {
        return dictMapper.selectList(Wrappers.<SysDict>lambdaQuery()
                .eq(SysDict::getType, type).orderByAsc(SysDict::getSort));
    }

    public PageResult<Map<String, Object>> logPage(int page, int size, String module) {
        LambdaQueryWrapper<SysOperationLog> q = Wrappers.<SysOperationLog>lambdaQuery()
                .orderByDesc(SysOperationLog::getId);
        if (module != null && !module.isEmpty()) {
            q.eq(SysOperationLog::getModule, module);
        }
        Page<SysOperationLog> p = logMapper.selectPage(new Page<>(page, Math.min(size, 100)), q);
        Map<Long, SysUser> users = lookup.users();
        List<Map<String, Object>> rows = new ArrayList<>();
        for (SysOperationLog l : p.getRecords()) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", l.getId());
            SysUser u = users.get(l.getOperatorId());
            m.put("operatorName", u == null ? "系统" : u.getRealName());
            m.put("module", l.getModule());
            m.put("action", l.getAction());
            m.put("requestUri", l.getRequestUri());
            m.put("requestMethod", l.getRequestMethod());
            m.put("ip", l.getIp());
            m.put("costMs", l.getCostMs());
            m.put("createTime", l.getCreateTime());
            rows.add(m);
        }
        return PageResult.of(rows, p.getTotal(), p.getCurrent(), p.getSize());
    }
}
