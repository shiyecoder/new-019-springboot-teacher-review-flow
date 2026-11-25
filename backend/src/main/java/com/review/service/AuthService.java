package com.review.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.review.common.BizException;
import com.review.common.JwtUtil;
import com.review.common.RequireRole;
import com.review.common.TokenStore;
import com.review.common.UserContext;
import com.review.entity.College;
import com.review.entity.SysMenu;
import com.review.entity.SysRole;
import com.review.entity.SysRoleMenu;
import com.review.entity.SysUser;
import com.review.mapper.CollegeMapper;
import com.review.mapper.SysMenuMapper;
import com.review.mapper.SysRoleMapper;
import com.review.mapper.SysRoleMenuMapper;
import com.review.mapper.SysUserMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 认证与菜单服务：
 * 登录签发 JWT、退出加入黑名单、个人资料维护、按角色下发菜单树。
 */
@Service
public class AuthService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final CollegeMapper collegeMapper;
    private final JwtUtil jwtUtil;
    private final TokenStore tokenStore;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthService(SysUserMapper userMapper, SysRoleMapper roleMapper, SysMenuMapper menuMapper,
                       SysRoleMenuMapper roleMenuMapper, CollegeMapper collegeMapper,
                       JwtUtil jwtUtil, TokenStore tokenStore) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.menuMapper = menuMapper;
        this.roleMenuMapper = roleMenuMapper;
        this.collegeMapper = collegeMapper;
        this.jwtUtil = jwtUtil;
        this.tokenStore = tokenStore;
    }

    public Map<String, Object> login(String username, String password) {
        if (username == null || username.isEmpty() || password == null || password.isEmpty()) {
            throw new BizException(400, "账号与密码不能为空");
        }
        SysUser user = userMapper.selectOne(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getUsername, username).last("limit 1"));
        if (user == null) {
            throw new BizException(400, "账号不存在");
        }
        if (!encoder.matches(password, user.getPassword())) {
            throw new BizException(400, "密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(400, "该账号已被停用，请联系人事处");
        }
        user.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(user);

        String token = jwtUtil.create(user.getId(), user.getUsername(), user.getRoleCode());
        Map<String, Object> data = new HashMap<>();
        data.put("token", token);
        data.put("userInfo", userInfo(user));
        SysRole role = roleMapper.selectOne(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getCode, user.getRoleCode()).last("limit 1"));
        data.put("roleName", role == null ? user.getRoleCode() : role.getName());
        data.put("permissions", splitPerms(role));
        return data;
    }

    public void logout(String token) {
        if (token != null && !token.isEmpty()) {
            tokenStore.blacklist(token, jwtUtil.remainSeconds(token));
        }
    }

    public Map<String, Object> profile() {
        SysUser user = userMapper.selectById(UserContext.userId());
        if (user == null) {
            throw new BizException(401, "账号不存在");
        }
        SysRole role = roleMapper.selectOne(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getCode, user.getRoleCode()).last("limit 1"));
        Map<String, Object> data = userInfo(user);
        data.put("roleName", role == null ? user.getRoleCode() : role.getName());
        data.put("permissions", splitPerms(role));
        return data;
    }

    private Map<String, Object> userInfo(SysUser user) {
        Map<String, Object> m = new HashMap<>();
        m.put("id", user.getId());
        m.put("username", user.getUsername());
        m.put("realName", user.getRealName());
        m.put("phone", user.getPhone());
        m.put("avatar", user.getAvatar());
        m.put("roleCode", user.getRoleCode());
        m.put("collegeId", user.getCollegeId());
        m.put("titleLevel", user.getTitleLevel());
        m.put("workYears", user.getWorkYears());
        m.put("teachingHours", user.getTeachingHours());
        m.put("lastLoginAt", user.getLastLoginAt());
        if (user.getCollegeId() != null) {
            College c = collegeMapper.selectById(user.getCollegeId());
            m.put("collegeName", c == null ? "" : c.getName());
        }
        return m;
    }

    private List<String> splitPerms(SysRole role) {
        if (role == null || role.getPermissions() == null) {
            return new ArrayList<>();
        }
        return Arrays.stream(role.getPermissions().replaceAll("[\\[\\]\"]", "").split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toList());
    }

    public void updateProfile(Map<String, Object> body) {
        SysUser user = userMapper.selectById(UserContext.userId());
        if (user == null) {
            throw new BizException(401, "账号不存在");
        }
        if (body.get("realName") != null) {
            user.setRealName(String.valueOf(body.get("realName")));
        }
        if (body.get("phone") != null) {
            user.setPhone(String.valueOf(body.get("phone")));
        }
        if (body.get("avatar") != null) {
            user.setAvatar(String.valueOf(body.get("avatar")));
        }
        userMapper.updateById(user);
    }

    public void updatePassword(String oldPassword, String newPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new BizException(400, "新密码不少于 6 位");
        }
        SysUser user = userMapper.selectById(UserContext.userId());
        if (user == null || !encoder.matches(oldPassword == null ? "" : oldPassword, user.getPassword())) {
            throw new BizException(400, "原密码不正确");
        }
        user.setPassword(encoder.encode(newPassword));
        userMapper.updateById(user);
    }

    public String encode(String raw) {
        return encoder.encode(raw);
    }

    public boolean matches(String raw, String encoded) {
        return encoder.matches(raw, encoded);
    }

    /** 菜单树：只下发当前角色被分配的、可见的菜单；管理员不受分配表限制，直接给全量 */
    public List<Map<String, Object>> menus() {
        SysUser user = userMapper.selectById(UserContext.userId());
        SysRole role = roleMapper.selectOne(Wrappers.<SysRole>lambdaQuery()
                .eq(SysRole::getCode, user.getRoleCode()).last("limit 1"));
        if (role == null) {
            return new ArrayList<>();
        }
        List<SysMenu> all;
        if ("admin".equals(role.getCode())) {
            // 「菜单管理」标记为不可分配，不会出现在任何角色的分配表里，
            // 管理员必须靠全量下发才能看到这个入口；教师门户菜单不进后台侧栏
            all = menuMapper.selectList(Wrappers.<SysMenu>lambdaQuery().orderByAsc(SysMenu::getSort))
                    .stream()
                    .filter(m -> m.getPath() == null || !m.getPath().startsWith("/portal/"))
                    .collect(Collectors.toList());
        } else {
            all = menuMapper.selectByRole(role.getId());
        }
        Map<Long, List<SysMenu>> byParent = all.stream()
                .collect(Collectors.groupingBy(m -> m.getParentId() == null ? 0L : m.getParentId(),
                        LinkedHashMap::new, Collectors.toList()));
        List<Map<String, Object>> tree = new ArrayList<>();
        for (SysMenu root : byParent.getOrDefault(0L, new ArrayList<>())) {
            Map<String, Object> node = menuNode(root);
            List<Map<String, Object>> children = new ArrayList<>();
            for (SysMenu c : byParent.getOrDefault(root.getId(), new ArrayList<>())) {
                children.add(menuNode(c));
            }
            if (!children.isEmpty()) {
                node.put("children", children);
            }
            tree.add(node);
        }
        return tree;
    }

    private Map<String, Object> menuNode(SysMenu m) {
        Map<String, Object> n = new HashMap<>();
        n.put("id", m.getId());
        n.put("name", m.getName());
        n.put("path", m.getPath());
        n.put("icon", m.getIcon());
        return n;
    }
}
