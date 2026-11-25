package com.review.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * review_notice 表实体。
 */
@Data
@TableName("review_notice")
public class ReviewNotice {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 通知编号 */
    private String noticeNo;

    /** 标题 */
    private String title;

    /** 职称级别 */
    private String level;

    /** 名额 */
    private Integer quota;

    /** 申报开始 */
    private LocalDate startDate;

    /** 申报截止 */
    private LocalDate endDate;

    /** 申报条件 */
    private String conditions;

    /** 封面图 */
    private String cover;

    /** 0 未开始 1 申报中 2 评审中 3 已结束 */
    private Integer status;

    /** 创建人 */
    private Long createBy;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除 */
    private Integer deleted;
}
