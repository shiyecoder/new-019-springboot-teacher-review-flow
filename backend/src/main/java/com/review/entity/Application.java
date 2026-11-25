package com.review.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * review_application 表实体。
 */
@Data
@TableName("review_application")
public class Application {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 申报编号 */
    private String appNo;

    /** 评审通知 */
    private Long noticeId;

    /** 申报人 */
    private Long teacherId;

    /** 所属学院 */
    private Long collegeId;

    /** 申报职称 */
    private String title;

    /** 材料清单 JSON */
    private String materials;

    /** 0 待审 1 通过 2 退回 */
    private Integer collegeStatus;

    /** 学院意见 */
    private String collegeOpinion;

    /** 学院审核人 */
    private Long collegeAuditorId;

    /** 学院审核时间 */
    private LocalDateTime collegeTime;

    /** 0 待审 1 通过 2 退回 */
    private Integer hrStatus;

    /** 人事意见 */
    private String hrOpinion;

    /** 人事审核人 */
    private Long hrAuditorId;

    /** 人事审核时间 */
    private LocalDateTime hrTime;

    /** 0 评审中 1 通过 2 未通过 */
    private Integer finalStatus;

    /** 最终得分 */
    private BigDecimal totalScore;

    /** 排名 */
    private Integer rankNo;

    /** 提交时间 */
    private LocalDateTime submitTime;

    /** 创建时间 */
    private LocalDateTime createTime;

    /** 更新时间 */
    private LocalDateTime updateTime;

    /** 逻辑删除 */
    private Integer deleted;
}
