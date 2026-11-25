package com.review.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;


/**
 * sys_dict 表实体。
 */
@Data
@TableName("sys_dict")
public class SysDict {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 字典类型 */
    private String type;

    /** 显示名 */
    private String label;

    /** 值 */
    private String value;

    /** 排序 */
    private Integer sort;
}
