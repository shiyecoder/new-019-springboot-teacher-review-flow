package com.review.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * college 表实体。
 */
@Data
@TableName("college")
public class College {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 学院名称 */
    private String name;

    /** 学院编码 */
    private String code;

    /** 负责人 */
    private String dean;

    /** 排序 */
    private Integer sort;

    /** 创建时间 */
    private LocalDateTime createTime;
}
