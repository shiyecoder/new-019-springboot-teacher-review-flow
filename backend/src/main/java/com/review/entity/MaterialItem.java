package com.review.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * material_item 表实体。
 */
@Data
@TableName("material_item")
public class MaterialItem {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 申报 */
    private Long applicationId;

    /** 类别 */
    private String category;

    /** 名称 */
    private String title;

    /** 级别、排名、时间 */
    private String detail;

    /** 材料封面图 */
    private String cover;

    /** 附件 */
    private Long fileId;

    /** 是否核验 */
    private Integer verified;

    /** 创建时间 */
    private LocalDateTime createTime;
}
