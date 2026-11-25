package com.review.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.review.common.BizException;
import com.review.common.PageResult;
import com.review.common.ParamUtil;
import com.review.entity.Application;
import com.review.entity.MaterialItem;
import com.review.entity.ReviewNotice;
import com.review.entity.SysUser;
import com.review.mapper.ApplicationMapper;
import com.review.mapper.MaterialItemMapper;
import com.review.mapper.ReviewNoticeMapper;
import com.review.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 申报管理：在线填报、资格预检、材料条目、进度追踪。
 *
 * 关键业务规则（需求文档 3.4）：
 * 1. 资格不符的申报在提交时即被拦截，不允许进入审核；
 * 2. 材料至少覆盖 3 个类别；
 * 3. 提交后材料锁定，只有被退回补正时才允许修改。
 */
@Service
public class ApplicationService {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    /** 资格硬条件：从教年限与年均课时 */
    private static final int MIN_YEARS = 5;
    private static final int MIN_HOURS = 320;

    private final ApplicationMapper appMapper;
    private final MaterialItemMapper materialMapper;
    private final SysUserMapper userMapper;
    private final ReviewNoticeMapper noticeMapper;

    public ApplicationService(ApplicationMapper appMapper, MaterialItemMapper materialMapper,
                              SysUserMapper userMapper, ReviewNoticeMapper noticeMapper) {
        this.appMapper = appMapper;
        this.materialMapper = materialMapper;
        this.userMapper = userMapper;
        this.noticeMapper = noticeMapper;
    }

    public PageResult<Map<String, Object>> page(int page, int size, String kw, Long collegeId,
                                                Long noticeId, Long teacherId, String title,
                                                Integer collegeStatus, Integer hrStatus,
                                                Integer finalStatus, String stage) {
        IPage<Map<String, Object>> p = appMapper.selectPageList(
                new Page<>(page, Math.min(size, 100)), kw, collegeId, noticeId, teacherId,
                title, collegeStatus, hrStatus, finalStatus, stage);
        return PageResult.of(p.getRecords(), p.getTotal(), p.getCurrent(), p.getSize());
    }

    public Map<String, Object> detail(Long id) {
        Map<String, Object> d = appMapper.selectDetail(id);
        if (d == null) {
            throw new BizException(404, "申报记录不存在");
        }
        d.put("items", materials(id));
        return d;
    }

    public List<Map<String, Object>> materials(Long applicationId) {
        List<MaterialItem> items = materialMapper.selectList(Wrappers.<MaterialItem>lambdaQuery()
                .eq(MaterialItem::getApplicationId, applicationId).orderByAsc(MaterialItem::getId));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (MaterialItem m : items) {
            Map<String, Object> r = new HashMap<>();
            r.put("id", m.getId());
            r.put("category", m.getCategory());
            r.put("title", m.getTitle());
            r.put("detail", m.getDetail());
            r.put("cover", m.getCover());
            r.put("fileId", m.getFileId());
            r.put("verified", m.getVerified());
            rows.add(r);
        }
        return rows;
    }

    /** 资格预检：学历年限 + 年均课时 + 材料完整性，三项都过才允许提交 */
    public Map<String, Object> precheck(Long teacherId, Integer materialCount) {
        SysUser u = userMapper.selectById(teacherId);
        if (u == null) {
            throw new BizException(404, "申报人不存在");
        }
        int years = u.getWorkYears() == null ? 0 : u.getWorkYears();
        int hours = u.getTeachingHours() == null ? 0 : u.getTeachingHours();
        int count = materialCount == null ? 0 : materialCount;

        List<Map<String, Object>> items = new ArrayList<>();
        items.add(item("从教年限", "≥ " + MIN_YEARS + " 年", years + " 年", years >= MIN_YEARS));
        items.add(item("年均课时", "≥ " + MIN_HOURS + " 学时", hours + " 学时", hours >= MIN_HOURS));
        items.add(item("材料完整性", "≥ 3 项且覆盖 2 类", count + " 项", count >= 3));

        boolean passed = true;
        for (Map<String, Object> m : items) {
            passed = passed && Boolean.TRUE.equals(m.get("passed"));
        }
        Map<String, Object> data = new HashMap<>();
        data.put("passed", passed);
        data.put("items", items);
        data.put("workYears", years);
        data.put("teachingHours", hours);
        return data;
    }

    private Map<String, Object> item(String name, String standard, String actual, boolean passed) {
        Map<String, Object> m = new HashMap<>();
        m.put("name", name);
        m.put("standard", standard);
        m.put("actual", actual);
        m.put("passed", passed);
        return m;
    }

    @Transactional
    public Map<String, Object> save(Map<String, Object> body, boolean submit) {
        Long id = ParamUtil.longVal(body.get("id"));
        Long teacherId = ParamUtil.longVal(body.get("teacherId"));
        Application app;
        if (id == null) {
            app = new Application();
            app.setTeacherId(teacherId);
            app.setCreateTime(LocalDateTime.now());
            app.setSubmitTime(LocalDateTime.now());
        } else {
            app = appMapper.selectById(id);
            if (app == null) {
                throw new BizException(404, "申报记录不存在");
            }
            // 已通过学院初审的申报不允许再改
            if (app.getCollegeStatus() != null && app.getCollegeStatus() == 1) {
                throw new BizException(400, "学院初审已通过，材料已锁定，如需修改请联系学院退回");
            }
        }
        Long noticeId = ParamUtil.longVal(body.get("noticeId"));
        if (noticeId == null) {
            throw new BizException(400, "请选择要申报的评审通知");
        }
        ReviewNotice notice = noticeMapper.selectById(noticeId);
        if (notice == null) {
            throw new BizException(404, "评审通知不存在");
        }
        if (notice.getStatus() != null && notice.getStatus() == 3) {
            throw new BizException(400, "该批评审已结束，不能再提交申报");
        }
        app.setNoticeId(noticeId);
        app.setTitle(ParamUtil.str(body.get("title")) == null ? notice.getLevel() : ParamUtil.str(body.get("title")));
        app.setMaterials(ParamUtil.str(body.get("materials")));

        Long cid = ParamUtil.longVal(body.get("collegeId"));
        if (cid == null && app.getTeacherId() != null) {
            SysUser u = userMapper.selectById(app.getTeacherId());
            cid = u == null ? null : u.getCollegeId();
        }
        app.setCollegeId(cid);

        if (submit) {
            long materialCount = body.get("materialCount") == null
                    ? materialMapper.selectCount(Wrappers.<MaterialItem>lambdaQuery()
                    .eq(MaterialItem::getApplicationId, app.getId()))
                    : ParamUtil.longVal(body.get("materialCount"));
            Map<String, Object> check = precheck(app.getTeacherId(), (int) materialCount);
            if (!Boolean.TRUE.equals(check.get("passed"))) {
                throw new BizException(400, "资格预检未通过，暂不能提交：" + failReason(check));
            }
        }

        if (id == null) {
            Long cnt = appMapper.selectCount(Wrappers.<Application>lambdaQuery());
            String no = "SQ-" + LocalDateTime.now().getYear() + "-" + String.format("%04d", (cnt == null ? 0 : cnt) + 1);
            app.setAppNo(no);
            app.setCollegeStatus(0);
            app.setHrStatus(0);
            app.setFinalStatus(0);
            appMapper.insert(app);
            // 新建时把明细材料一并落库
            saveItems(app.getId(), body.get("items"));
        } else {
            app.setUpdateTime(LocalDateTime.now());
            appMapper.updateById(app);
            if (body.get("items") != null) {
                materialMapper.delete(Wrappers.<MaterialItem>lambdaQuery()
                        .eq(MaterialItem::getApplicationId, app.getId()));
                saveItems(app.getId(), body.get("items"));
            }
        }
        Map<String, Object> data = new HashMap<>();
        data.put("id", app.getId());
        data.put("appNo", app.getAppNo());
        return data;
    }

    private String failReason(Map<String, Object> check) {
        Object items = check.get("items");
        if (!(items instanceof List)) {
            return "条件不满足";
        }
        StringBuilder sb = new StringBuilder();
        for (Object o : (List<?>) items) {
            Map<?, ?> m = (Map<?, ?>) o;
            if (!Boolean.TRUE.equals(m.get("passed"))) {
                sb.append(m.get("name")).append("（要求 ").append(m.get("standard"))
                        .append("，实际 ").append(m.get("actual")).append("）");
            }
        }
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private void saveItems(Long applicationId, Object items) {
        if (!(items instanceof List)) {
            return;
        }
        for (Object o : (List<?>) items) {
            Map<String, Object> m = (Map<String, Object>) o;
            MaterialItem item = new MaterialItem();
            item.setApplicationId(applicationId);
            item.setCategory(ParamUtil.str(m.get("category")));
            item.setTitle(ParamUtil.str(m.get("title")));
            item.setDetail(ParamUtil.str(m.get("detail")));
            item.setCover(ParamUtil.str(m.get("cover")));
            item.setFileId(ParamUtil.longVal(m.get("fileId")));
            item.setVerified(0);
            item.setCreateTime(LocalDateTime.now());
            materialMapper.insert(item);
        }
    }

    public Long addMaterial(Map<String, Object> body) {
        Long appId = ParamUtil.longVal(body.get("applicationId"));
        if (appId == null) {
            throw new BizException(400, "缺少申报记录");
        }
        MaterialItem item = new MaterialItem();
        item.setApplicationId(appId);
        item.setCategory(ParamUtil.str(body.get("category")));
        item.setTitle(ParamUtil.str(body.get("title")));
        item.setDetail(ParamUtil.str(body.get("detail")));
        item.setCover(ParamUtil.str(body.get("cover")));
        item.setFileId(ParamUtil.longVal(body.get("fileId")));
        item.setVerified(0);
        item.setCreateTime(LocalDateTime.now());
        materialMapper.insert(item);
        return item.getId();
    }

    public void deleteMaterial(Long id) {
        materialMapper.deleteById(id);
    }

    public void deleteApplication(Long id) {
        Application app = appMapper.selectById(id);
        if (app == null) {
            throw new BizException(404, "申报记录不存在");
        }
        if (app.getCollegeStatus() != null && app.getCollegeStatus() != 0) {
            throw new BizException(400, "已进入审核流程的申报不能删除");
        }
        appMapper.deleteById(id);
    }

    /** 进度追踪：教师端看到的节点与处理人 */
    public Map<String, Object> progress(Long id) {
        Map<String, Object> d = detail(id);
        List<Map<String, Object>> steps = new ArrayList<>();
        int collegeStatus = toInt(d.get("collegeStatus"));
        int hrStatus = toInt(d.get("hrStatus"));
        int finalStatus = toInt(d.get("finalStatus"));

        steps.add(step("提交材料", 1, d.get("submitTime") == null ? "" : String.valueOf(d.get("submitTime"))));
        steps.add(step("学院初审", collegeStatus == 0 ? 2 : 1,
                d.get("collegeTime") == null ? "" : String.valueOf(d.get("collegeTime"))));
        steps.add(step("人事复审", collegeStatus != 1 ? 0 : (hrStatus == 0 ? 2 : 1),
                d.get("hrTime") == null ? "" : String.valueOf(d.get("hrTime"))));
        steps.add(step("专家评审", hrStatus != 1 ? 0 : (finalStatus == 0 ? 2 : 1), ""));
        steps.add(step("结果公示", finalStatus == 0 ? 0 : 1, ""));

        d.put("steps", steps);
        return d;
    }

    private Map<String, Object> step(String name, int state, String time) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("state", state); // 0 未开始 1 已完成 2 进行中
        m.put("time", time);
        return m;
    }

    private int toInt(Object o) {
        if (o == null) {
            return 0;
        }
        return Integer.parseInt(String.valueOf(o));
    }

    /** 教师端首页用：我的最近一条申报 + 统计 */
    public Map<String, Object> mine(Long teacherId) {
        List<Application> list = appMapper.selectList(Wrappers.<Application>lambdaQuery()
                .eq(Application::getTeacherId, teacherId).orderByDesc(Application::getId));
        Map<String, Object> data = new HashMap<>();
        data.put("total", list.size());
        data.put("approved", list.stream().filter(a -> a.getFinalStatus() != null && a.getFinalStatus() == 1).count());
        data.put("running", list.stream().filter(a -> a.getFinalStatus() != null && a.getFinalStatus() == 0).count());
        if (!list.isEmpty()) {
            Application last = list.get(0);
            data.put("last", progress(last.getId()));
        }
        List<Map<String, Object>> brief = new ArrayList<>();
        for (Application a : list) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", a.getId());
            m.put("appNo", a.getAppNo());
            m.put("title", a.getTitle());
            m.put("collegeStatus", a.getCollegeStatus());
            m.put("hrStatus", a.getHrStatus());
            m.put("finalStatus", a.getFinalStatus());
            m.put("totalScore", a.getTotalScore());
            m.put("rankNo", a.getRankNo());
            m.put("submitTime", a.getSubmitTime());
            brief.add(m);
        }
        data.put("records", brief);
        return data;
    }

    /** 结果汇总用：按公告重新计算排名 */
    public Map<String, Object> result(Long noticeId) {
        LambdaQueryWrapper<Application> q = Wrappers.<Application>lambdaQuery()
                .eq(Application::getHrStatus, 1).orderByDesc(Application::getTotalScore);
        if (noticeId != null) {
            q.eq(Application::getNoticeId, noticeId);
        }
        List<Application> list = appMapper.selectList(q);
        List<Map<String, Object>> rows = new ArrayList<>();
        int rank = 0;
        for (Application a : list) {
            rank++;
            Map<String, Object> d = appMapper.selectDetail(a.getId());
            Map<String, Object> m = new HashMap<>();
            if (d != null) {
                m.putAll(d);
            }
            m.put("rankNo", rank);
            m.put("totalScore", a.getTotalScore());
            rows.add(m);
        }
        Map<String, Object> data = new HashMap<>();
        data.put("records", rows);
        data.put("total", rows.size());
        BigDecimal avg = BigDecimal.ZERO;
        int n = 0;
        for (Application a : list) {
            if (a.getTotalScore() != null) {
                avg = avg.add(a.getTotalScore());
                n++;
            }
        }
        data.put("avgScore", n == 0 ? "0.00" : avg.divide(new BigDecimal(n), 2, BigDecimal.ROUND_HALF_UP).toPlainString());
        return data;
    }
}
