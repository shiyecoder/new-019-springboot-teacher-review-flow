package com.review.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.review.entity.SysMenu;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 菜单 Mapper：角色可见菜单需要联 sys_role_menu 过滤。
 */
public interface SysMenuMapper extends BaseMapper<SysMenu> {

    /** 按角色取可见菜单（菜单按角色权限动态下发） */
    @Select("SELECT m.* FROM sys_menu m JOIN sys_role_menu rm ON rm.menu_id = m.id"
            + " WHERE rm.role_id = #{roleId} AND m.visible = 1 ORDER BY m.sort, m.id")
    List<SysMenu> selectByRole(@Param("roleId") Long roleId);
}
