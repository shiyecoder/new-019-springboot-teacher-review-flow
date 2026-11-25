package com.review.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * sys_menu 表实体。
 */
@Data
@TableName("sys_menu")
public class SysMenu {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 父级菜单 */
    private Long parentId;

    /** 菜单名 */
    private String name;

    /** 路由地址 */
    private String path;

    /** 图标标识 */
    private String icon;

    /** 排序 */
    private Integer sort;

    /** 1 显示 0 隐藏 */
    private Integer visible;

    /** 1 可分配 0 不参与角色分配 */
    private Integer assignable;

    /** 创建时间 */
    private LocalDateTime createTime;
}
