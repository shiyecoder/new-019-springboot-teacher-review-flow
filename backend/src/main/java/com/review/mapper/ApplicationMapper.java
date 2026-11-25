package com.review.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.review.entity.Application;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 申报表 Mapper。
 * 列表页需要跨 4 张表取申报人姓名、学院、通知标题与材料数，
 * 单表 CRUD 走 MyBatis-Plus，联表查询写在这里。
 */
public interface ApplicationMapper extends BaseMapper<Application> {

    /** 申报列表（管理员 / 人事 / 学院共用，按角色传不同过滤条件） */
    @Select("<script>"
            + "SELECT a.id AS id, a.app_no AS appNo, a.notice_id AS noticeId, a.teacher_id AS teacherId,"
            + " a.college_id AS collegeId, a.title AS title, a.materials AS materials,"
            + " a.college_status AS collegeStatus, a.college_opinion AS collegeOpinion,"
            + " a.college_time AS collegeTime, a.hr_status AS hrStatus, a.hr_opinion AS hrOpinion,"
            + " a.hr_time AS hrTime, a.final_status AS finalStatus, a.total_score AS totalScore,"
            + " a.rank_no AS rankNo, a.submit_time AS submitTime, a.create_time AS createTime,"
            + " u.real_name AS teacherName, u.avatar AS teacherAvatar, u.title_level AS titleLevel,"
            + " u.teaching_hours AS teachingHours, c.name AS collegeName,"
            + " n.title AS noticeTitle, n.level AS noticeLevel,"
            + " (SELECT COUNT(*) FROM material_item m WHERE m.application_id = a.id) AS materialCount"
            + " FROM review_application a"
            + " LEFT JOIN sys_user u ON u.id = a.teacher_id"
            + " LEFT JOIN college c ON c.id = a.college_id"
            + " LEFT JOIN review_notice n ON n.id = a.notice_id"
            + " WHERE a.deleted = 0"
            + "<if test='kw != null and kw.length() > 0'> AND (u.real_name LIKE CONCAT('%',#{kw},'%')"
            + " OR a.app_no LIKE CONCAT('%',#{kw},'%'))</if>"
            + "<if test='collegeId != null'> AND a.college_id = #{collegeId}</if>"
            + "<if test='noticeId != null'> AND a.notice_id = #{noticeId}</if>"
            + "<if test='teacherId != null'> AND a.teacher_id = #{teacherId}</if>"
            + "<if test='title != null and title.length() > 0'> AND a.title = #{title}</if>"
            + "<if test='collegeStatus != null'> AND a.college_status = #{collegeStatus}</if>"
            + "<if test='hrStatus != null'> AND a.hr_status = #{hrStatus}</if>"
            + "<if test='finalStatus != null'> AND a.final_status = #{finalStatus}</if>"
            + "<if test='stage == &#34;college&#34;'> AND a.college_status = 0</if>"
            + "<if test='stage == &#34;hr&#34;'> AND a.college_status = 1 AND a.hr_status = 0</if>"
            + " ORDER BY a.submit_time DESC, a.id DESC"
            + "</script>")
    IPage<Map<String, Object>> selectPageList(IPage<Map<String, Object>> page,
                                              @Param("kw") String kw,
                                              @Param("collegeId") Long collegeId,
                                              @Param("noticeId") Long noticeId,
                                              @Param("teacherId") Long teacherId,
                                              @Param("title") String title,
                                              @Param("collegeStatus") Integer collegeStatus,
                                              @Param("hrStatus") Integer hrStatus,
                                              @Param("finalStatus") Integer finalStatus,
                                              @Param("stage") String stage);

    /** 单条申报详情（含申报人、学院、通知） */
    @Select("SELECT a.id AS id, a.app_no AS appNo, a.notice_id AS noticeId, a.teacher_id AS teacherId,"
            + " a.college_id AS collegeId, a.title AS title, a.materials AS materials,"
            + " a.college_status AS collegeStatus, a.college_opinion AS collegeOpinion,"
            + " a.college_time AS collegeTime, a.hr_status AS hrStatus, a.hr_opinion AS hrOpinion,"
            + " a.hr_time AS hrTime, a.final_status AS finalStatus, a.total_score AS totalScore,"
            + " a.rank_no AS rankNo, a.submit_time AS submitTime, a.create_time AS createTime,"
            + " u.real_name AS teacherName, u.avatar AS teacherAvatar, u.title_level AS titleLevel,"
            + " u.teaching_hours AS teachingHours, u.work_years AS workYears, c.name AS collegeName,"
            + " n.title AS noticeTitle, n.level AS noticeLevel, n.quota AS quota"
            + " FROM review_application a"
            + " LEFT JOIN sys_user u ON u.id = a.teacher_id"
            + " LEFT JOIN college c ON c.id = a.college_id"
            + " LEFT JOIN review_notice n ON n.id = a.notice_id"
            + " WHERE a.id = #{id} AND a.deleted = 0")
    Map<String, Object> selectDetail(@Param("id") Long id);

    /** 结果排名：去极值均分在 Service 里算，这里只取回已提交的评审记录 */
    @Select("SELECT t.application_id AS applicationId, t.score AS score, t.expert_id AS expertId"
            + " FROM review_task t WHERE t.status = 1 AND t.application_id IN"
            + " (SELECT id FROM review_application WHERE notice_id = #{noticeId} AND deleted = 0)")
    List<Map<String, Object>> selectScores(@Param("noticeId") Long noticeId);

    /** 学院维度统计：各学院申报数与通过数 */
    @Select("SELECT c.id AS collegeId, c.name AS collegeName, COUNT(a.id) AS total,"
            + " SUM(CASE WHEN a.college_status = 1 THEN 1 ELSE 0 END) AS passed"
            + " FROM college c LEFT JOIN review_application a ON a.college_id = c.id AND a.deleted = 0"
            + " GROUP BY c.id, c.name ORDER BY total DESC")
    List<Map<String, Object>> selectCollegeStat();

    /** 各月申报量：按提交时间聚合 */
    @Select("SELECT DATE_FORMAT(submit_time, '%Y-%m') AS ym, COUNT(*) AS cnt"
            + " FROM review_application WHERE deleted = 0 AND submit_time IS NOT NULL"
            + " GROUP BY ym ORDER BY ym")
    List<Map<String, Object>> selectMonthStat();

    /** 我的评审任务（专家端，盲审：不带姓名与单位） */
    @Select("<script>SELECT t.id AS taskId, t.application_id AS applicationId, t.status AS status,"
            + " t.score AS score, t.submit_time AS submitTime, t.seq AS seq,"
            + " a.app_no AS appNo, a.title AS title, n.level AS level, n.end_date AS endDate,"
            + " (SELECT COUNT(*) FROM material_item m WHERE m.application_id = a.id) AS materialCount"
            + " FROM review_task t"
            + " JOIN review_application a ON a.id = t.application_id"
            + " LEFT JOIN review_notice n ON n.id = a.notice_id"
            + " WHERE t.expert_id = #{expertId} AND a.deleted = 0"
            + "<if test='status != null'> AND t.status = #{status}</if>"
            + " ORDER BY t.status ASC, t.id DESC</script>")
    List<Map<String, Object>> selectMyTasks(@Param("expertId") Long expertId,
                                            @Param("status") Integer status);

    /** 盲审材料：只取材料本身，不含申报人信息 */
    @Select("SELECT m.id AS id, m.category AS category, m.title AS title, m.detail AS detail,"
            + " m.cover AS cover, m.verified AS verified FROM material_item m"
            + " JOIN review_task t ON t.application_id = m.application_id"
            + " WHERE t.id = #{taskId} ORDER BY m.category, m.id")
    List<Map<String, Object>> selectBlindMaterials(@Param("taskId") Long taskId);
}
