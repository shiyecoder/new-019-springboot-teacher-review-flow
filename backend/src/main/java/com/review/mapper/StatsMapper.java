package com.review.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 统计看板专用 Mapper：只做聚合查询，不承载业务写入。
 */
public interface StatsMapper {

    /** 各状态申报数 */
    @Select("SELECT"
            + " (SELECT COUNT(*) FROM review_application WHERE deleted = 0) AS total,"
            + " (SELECT COUNT(*) FROM review_application WHERE deleted = 0 AND college_status = 1) AS collegePassed,"
            + " (SELECT COUNT(*) FROM review_application WHERE deleted = 0 AND college_status = 0) AS collegeWaiting,"
            + " (SELECT COUNT(*) FROM review_application WHERE deleted = 0 AND hr_status = 1) AS hrPassed,"
            + " (SELECT COUNT(*) FROM review_application WHERE deleted = 0 AND final_status = 1) AS approved,"
            + " (SELECT COUNT(*) FROM expert WHERE available = 1) AS expertAvailable,"
            + " (SELECT COUNT(*) FROM review_task) AS taskTotal,"
            + " (SELECT COUNT(*) FROM review_task WHERE status = 1) AS taskDone,"
            + " (SELECT IFNULL(ROUND(AVG(total_score), 2), 0) FROM review_application"
            + "   WHERE deleted = 0 AND total_score IS NOT NULL) AS avgScore")
    Map<String, Object> selectOverview();

    /** 职称级别分布 */
    @Select("SELECT a.title AS title, COUNT(*) AS cnt FROM review_application a"
            + " WHERE a.deleted = 0 GROUP BY a.title ORDER BY cnt DESC")
    List<Map<String, Object>> selectTitleStat();

    /** 评分分布（按 10 分一档） */
    @Select("SELECT FLOOR(total_score / 10) * 10 AS bucket, COUNT(*) AS cnt"
            + " FROM review_application WHERE deleted = 0 AND total_score IS NOT NULL"
            + " GROUP BY bucket ORDER BY bucket")
    List<Map<String, Object>> selectScoreStat();

    /** 审核阶段分布 */
    @Select("SELECT CASE"
            + " WHEN hr_status = 1 AND final_status <> 0 THEN '已评审'"
            + " WHEN hr_status = 1 THEN '专家评审中'"
            + " WHEN college_status = 1 THEN '人事复审中'"
            + " WHEN college_status = 2 THEN '已退回'"
            + " ELSE '学院初审中' END AS stage, COUNT(*) AS cnt"
            + " FROM review_application WHERE deleted = 0 GROUP BY stage")
    List<Map<String, Object>> selectStageStat();

    /** 学院统计（人事处与管理员看全院） */
    @Select("SELECT c.name AS collegeName, COUNT(a.id) AS total,"
            + " SUM(CASE WHEN a.college_status = 1 THEN 1 ELSE 0 END) AS passed,"
            + " SUM(CASE WHEN a.college_status = 2 THEN 1 ELSE 0 END) AS rejected"
            + " FROM college c LEFT JOIN review_application a ON a.college_id = c.id AND a.deleted = 0"
            + " GROUP BY c.id, c.name ORDER BY total DESC")
    List<Map<String, Object>> selectCollegeStat();

    /** 专家工作量 Top10 */
    @Select("SELECT u.real_name AS expertName, COUNT(t.id) AS cnt,"
            + " IFNULL(ROUND(AVG(t.score), 1), 0) AS avgScore"
            + " FROM expert e JOIN sys_user u ON u.id = e.user_id"
            + " LEFT JOIN review_task t ON t.expert_id = e.id"
            + " GROUP BY e.id, u.real_name ORDER BY cnt DESC LIMIT 10")
    List<Map<String, Object>> selectExpertStat();

    /** 单个申报的评审专家与分数（人事处看明细用） */
    @Select("SELECT t.id AS taskId, u.real_name AS expertName, e.fields AS fields,"
            + " t.score AS score, t.status AS status, t.submit_time AS submitTime, t.comment AS comment"
            + " FROM review_task t JOIN expert e ON e.id = t.expert_id"
            + " JOIN sys_user u ON u.id = e.user_id WHERE t.application_id = #{applicationId}"
            + " ORDER BY t.seq")
    List<Map<String, Object>> selectTaskByApp(@Param("applicationId") Long applicationId);
}
