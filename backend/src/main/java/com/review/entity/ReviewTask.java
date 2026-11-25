package com.review.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * review_task 表实体。
 */
@Data
@TableName("review_task")
public class ReviewTask {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 申报 */
    private Long applicationId;

    /** 专家 */
    private Long expertId;

    /** 总分 */
    private BigDecimal score;

    /** 分项分 JSON */
    private String dimensionScores;

    /** 评审意见 */
    private String comment;

    /** 提交时间 */
    private LocalDateTime submitTime;

    /** 0 待评 1 已评 */
    private Integer status;

    /** 抽取序号 */
    private Integer seq;

    /** 创建时间 */
    private LocalDateTime createTime;
}
