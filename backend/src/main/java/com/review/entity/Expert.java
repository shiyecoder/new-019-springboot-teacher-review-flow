package com.review.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * expert 表实体。
 */
@Data
@TableName("expert")
public class Expert {

    @TableId(type = IdType.AUTO)
    /** 主键 */
    private Long id;

    /** 关联账号 */
    private Long userId;

    /** 所属单位 */
    private Long collegeId;

    /** 评审领域 */
    private String fields;

    /** 职称 */
    private String title;

    /** 是否可抽 */
    private Integer available;

    /** 已承担任务数 */
    private Integer loadCount;

    /** 创建时间 */
    private LocalDateTime createTime;
}
