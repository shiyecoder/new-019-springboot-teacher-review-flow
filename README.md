# 基于SpringBoot+Vue的教师职称评审材料流转与打分系统

**项目编号** `NEW-019`  
**技术栈** Spring Boot / Vue / MySQL

需要源码、SQL 或配套资料，请通过[领取说明](https://github.com/shiyecoder/project-showcase/blob/main/GET-PROJECT.md)里的微信或抖音联系，发送「领取项目 NEW-019，基于SpringBoot+Vue的教师职称评审材料流转与打分系统」。具体材料以回复为准。

## 项目简介

实现材料在线上传、学院初审、学校复审、专家盲审打分、结果公示的全流程，自动校验申报资格与材料完整性，专家随机抽取并回避本单位，分数自动汇总排名。

职称评审材料厚厚一摞，学院初审、学校复审、专家盲审层层流转，纸质材料要复印多份。专家打分靠纸质表汇总，谁打了几分、有没有回避关系，事后难以还原。

#### 适用角色

- **申报教师**　填报信息、上传材料、查看进度与结果。
- **学院初审员**　审核材料真实性与完整性。
- **人事处**　复审、专家抽取、结果公示。
- **评审专家**　盲审打分、填写意见。

#### 核心功能

**申报管理**

- **在线填报**　基本信息 + 分类材料，支持模板导入。
- **资格预检**　自动校验学历年限、课时量等硬条件。
- **材料补正**　退回时逐项标注问题。

**专家评审**

- **随机抽取**　按领域抽 3-5 人，自动回避同单位。
- **盲审打分**　隐去姓名单位，只显示材料。
- **分数汇总**　去掉最高最低后取平均，自动排名。

#### 业务流程与规则

**核心业务流程**

人事处发布评审通知与条件。教师在线填报并上传论文、项目、获奖等材料。人事处复审，通过后进入专家评审池。系统随机抽取专家（回避本单位），盲审打分。汇总分数排名，公示无异议后发文。

**审核流转**

- **学院初审**　核验材料真实性，通过率统计。
- **人事复审**　抽查原件，批量通过。
- **进度追踪**　教师可看当前节点与处理人。

**关键业务规则**

申报资格不符的申报在提交时即被拦截，不允许进入审核。专家不得评审本单位申报人，抽取时自动排除。盲审材料隐去姓名、单位与导师信息。分数汇总去掉一个最高分和一个最低分。

#### 系统设计

- **分层约定**　Controller 只做参数校验与协议转换，业务规则全部落在 Service，Mapper 只负责数据访问。跨表事务在 Service 层用 @Transactional 声明，禁止在 Controller 中开启事务。

#### 业务数据

- **评审通知**　相关记录包括标题、职称级别、名额、申报开始、申报截止、申报条件、未开始、申报中、评审中、已结束。
- **申报记录**　相关记录包括评审通知、申报人、所属学院、申报职称、材料清单 JSON、待审、通过、退回、评审中、通过、未通过。
- **材料条目**　相关记录包括申报、类别、名称、级别、排名、时间、附件、是否核验。
- **评审专家**　相关记录包括关联账号、所属单位、评审领域、职称、是否可抽。
- **评审任务**　相关记录包括申报、专家、总分、分项分 JSON、评审意见、提交时间、待评、已评。

#### 技术栈与数据关联

案例采用 Spring Boot、MyBatis-Plus、Vue 3、Element Plus 和 MySQL。前端按角色提供操作页面、详情和查询入口，后端集中处理数据校验和业务状态，数据库保存流程各阶段产生的记录。阅读项目时可以先用评审通知、申报记录、材料条目定位核心数据，再对照页面操作前后的记录变化。查看业务页面时，可以把当前状态、提交人和处理结果放在一起核对。同一条记录从办理页面进入汇总查询之后，可以继续按对应业务条件回查详情，便于解释统计结果来自哪些操作。

## 界面截图

[![项目界面 1](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-019/01.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-019/01.jpg)
[![项目界面 2](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-019/02.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-019/02.jpg)

[![项目界面 3](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-019/03.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-019/03.jpg)
[![项目界面 4](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-019/04.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-019/04.jpg)

[![项目界面 5](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-019/05.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-019/05.jpg)
[![项目界面 6](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-019/06.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-019/06.jpg)

[![项目界面 7](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-019/07.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-019/07.jpg)
[![项目界面 8](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-019/08.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-019/08.jpg)

[![项目界面 9](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-019/09.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-019/09.jpg)
[![项目界面 10](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-019/10.jpg)](https://raw.githubusercontent.com/shiyecoder/project-showcase/5ad9983a76d435fe94f93edc072fbd6611e673f4/assets/project-details/new-019/10.jpg)

### 功能要点

- 申报管理

- 审核流转

- 专家评审

### 演示视频

原项目包含演示视频。联系时发送「领取项目 NEW-019」，可一并询问对应视频。

[返回项目总目录](https://github.com/shiyecoder/project-showcase)
