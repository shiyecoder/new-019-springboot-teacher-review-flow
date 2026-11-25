package com.review.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.review.entity.College;
import com.review.entity.SysUser;
import com.review.mapper.CollegeMapper;
import com.review.mapper.SysUserMapper;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 轻量字典查询：列表接口把 collegeId / teacherId 翻成名称，避免前端再发一轮请求。
 * 数据量小（学院十来个、用户两百内），一次性装进 Map 即可。
 */
@Component
public class Lookup {

    private final CollegeMapper collegeMapper;
    private final SysUserMapper userMapper;

    public Lookup(CollegeMapper collegeMapper, SysUserMapper userMapper) {
        this.collegeMapper = collegeMapper;
        this.userMapper = userMapper;
    }

    public Map<Long, String> collegeNames() {
        Map<Long, String> map = new HashMap<>();
        for (College c : collegeMapper.selectList(Wrappers.<College>lambdaQuery().orderByAsc(College::getSort))) {
            map.put(c.getId(), c.getName());
        }
        return map;
    }

    public List<College> colleges() {
        return collegeMapper.selectList(Wrappers.<College>lambdaQuery().orderByAsc(College::getSort));
    }

    public Map<Long, SysUser> users() {
        Map<Long, SysUser> map = new HashMap<>();
        for (SysUser u : userMapper.selectList(Wrappers.<SysUser>lambdaQuery())) {
            map.put(u.getId(), u);
        }
        return map;
    }
}
