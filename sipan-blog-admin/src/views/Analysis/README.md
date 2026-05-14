# 评论数据分析模块

## 功能概述

评论数据分析模块是一个智能化的垃圾评论识别和监控系统，为管理员和运营人员提供直观的数据可视化界面，帮助快速识别和处理垃圾评论。

## 目录结构

```
sipan-blog-admin/
├── src/
│   ├── api/
│   │   └── analysis.js              # 数据分析API接口
│   ├── views/
│   │   └── Analysis/
│   │       └── CommentAnalysis.vue  # 评论数据分析页面
│   └── layouts/
│       └── BasicLayout.vue          # 已添加数据分析菜单
└── router/
    └── index.js                     # 已添加数据分析路由

sipanblog/
└── src/main/java/com/sipanblog/sipanblogsystem/
    ├── Controller/
    │   └── SpamAnalysisController.java      # 分析控制器
    ├── Service/
    │   ├── SpamAnalysisService.java         # 分析服务接口
    │   └── Impl/
    │       └── SpamAnalysisServiceImpl.java # 分析服务实现
    └── VO/
        ├── SpamDashboardVO.java             # Dashboard数据VO
        ├── DailyStatVO.java                 # 每日统计VO
        ├── CommentAnalysisVO.java           # 评论分析详情VO
        ├── RiskDimensionVO.java             # 风险维度VO
        ├── RiskFactorDetail.java            # 风险因素详情VO
        ├── UserRiskVO.java                  # 用户风险VO
        ├── WordStatVO.java                  # 敏感词统计VO
        └── HeatmapVO.java                   # 热力图数据VO
```

## 主要功能

### 1. Dashboard 概览

- **今日评论总数**：显示今日评论数量及较昨日的变化率
- **垃圾评论识别**：自动识别的垃圾评论数量和占比
- **待审核评论**：当前待人工审核的评论数量
- **识别准确率**：算法识别的准确率统计

### 2. 趋势分析

- **近7天评论质量趋势**：双Y轴折线图展示总评论数和垃圾率变化
- 支持自定义时间范围（7天、30天、本月）

### 3. 分布分析

- **垃圾评论类型分布**：饼图展示不同类型垃圾评论的占比
  - 广告推广
  - 恶意灌水
  - 违规内容
  - 其他

- **高风险用户TOP10**：柱状图展示风险评分最高的用户

### 4. 时空分析

- **24小时×7天热力图**：展示不同时间段的垃圾评论密度
- 横轴：0-23时
- 纵轴：周一至周日
- 颜色深浅表示风险密度

### 5. 内容分析

- **高频敏感词云**：词云图展示出现频率最高的敏感词汇
- TOP50敏感词可视化

### 6. 实时监控

- **实时评论风险监控列表**：
  - 评论内容预览
  - 风险评分进度条（0-100）
  - 风险等级标签（LOW/MEDIUM/HIGH/CRITICAL）
  - 建议操作（自动通过/人工审核/自动屏蔽）
  - 支持按风险等级筛选
  - 点击查看详情

### 7. 详情分析

点击评论可查看详细的风险分析：
- 综合风险评分
- 四个维度的风险分解：
  - 文本风险（40%权重）
  - 行为风险（30%权重）
  - 时间风险（20%权重）
  - 社交风险（10%权重）
- 风险因素列表
- 建议操作

## 技术实现

### 前端技术栈

- **图表库**：ECharts 5.x + echarts-wordcloud
- **UI框架**：Ant Design Vue 4.x
- **状态管理**：Pinia
- **日期处理**：dayjs

### 后端技术栈

- **框架**：Spring Boot
- **ORM**：MyBatis Plus
- **安全**：Spring Security（需要ADMIN角色）

### 风险评分算法

当前采用基于规则的评分系统：

```
综合评分 = 文本风险×0.55 + 行为风险×0.15 + 时间风险×0.2 + 社交风险×0.1
```

#### 文本风险特征
- 敏感词密度
- 链接数量
- 特殊字符比例
- 文本长度异常

#### 行为风险特征
- 用户历史举报次数
- 评论频率
- 账号注册时间

#### 时间风险特征
- 发布时段（凌晨0-5点为高风险）
- 批量评论集中度

#### 社交风险特征
- IP关联度
- 互动模式异常

## API接口

所有接口都需要 ADMIN 角色权限：

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/admin/spam-analysis/dashboard` | GET | 获取Dashboard概览数据 |
| `/api/admin/spam-analysis/trend` | GET | 获取风险趋势数据 |
| `/api/admin/spam-analysis/high-risk-users` | GET | 获取高风险用户列表 |
| `/api/admin/spam-analysis/sensitive-words` | GET | 获取敏感词统计 |
| `/api/admin/spam-analysis/comment/{id}/analysis` | GET | 获取单条评论详细分析 |
| `/api/admin/spam-analysis/heatmap` | GET | 获取热力图数据 |
| `/api/admin/spam-analysis/type-distribution` | GET | 获取垃圾评论类型分布 |
| `/api/admin/spam-analysis/realtime-comments` | GET | 获取实时评论列表 |

## 使用说明

### 访问路径

登录后，在左侧菜单中找到：
**数据分析 > 评论数据分析**

或直接访问：`/admin/analysis/comment`

### 操作流程

1. **查看概览**：进入页面后自动加载Dashboard数据
2. **选择时间范围**：使用右上角日期选择器切换时间范围
3. **分析趋势**：查看各图表了解整体趋势
4. **监控实时评论**：在下方的表格中查看实时评论风险
5. **查看详情**：点击"详情"按钮查看单条评论的详细风险分析
6. **处理评论**：根据建议操作进行相应处理

### 风险等级说明

- **CRITICAL (80-100分)**：极高风险，建议自动屏蔽
- **HIGH (60-79分)**：高风险，需要人工审核
- **MEDIUM (40-59分)**：中等风险，建议关注
- **LOW (0-39分)**：低风险，可自动通过

### 权重分配说明

- **文本风险 (55%)**：核心维度，检测敏感词、广告特征、链接等
- **行为风险 (15%)**：降低权重防止恶意举报导致系统异常针对
- **时间风险 (20%)**：凌晨时段风险较低(40分)，考虑程序员加班需求
- **社交风险 (10%)**：当前固定20分，后续可扩展实际数据分析

## 后续优化方向

### Phase 2 - 机器学习模型
- [ ] 收集标注数据训练分类模型
- [ ] 引入NLP技术分析文本语义
- [ ] 实现自适应阈值调整

### Phase 3 - 实时推送
- [ ] WebSocket实时推送新评论分析结果
- [ ] 高风险评论即时通知
- [ ] 实时数据更新

### Phase 4 - 自动化处理
- [ ] 配置自动化处理规则
- [ ] A/B测试不同策略效果
- [ ] 自动生成分析报告

### Phase 5 - 扩展分析
- [ ] 文章维度的评论质量分析
- [ ] 用户信用评分体系
- [ ] 预测性分析（预测未来垃圾评论趋势）

## 注意事项

1. **性能优化**：大数据量时建议启用缓存机制
2. **隐私保护**：分析过程不存储用户敏感信息
3. **误判处理**：保留人工复核机制，避免误判
4. **算法透明**：向管理员展示评分依据，提高可信度

## 依赖安装

前端需要安装 echarts-wordcloud：

```bash
cd sipan-blog-admin
npm install echarts-wordcloud
```

后端无需额外依赖，使用现有的 Spring Boot 和 MyBatis Plus 即可。

## 常见问题

**Q: 为什么风险评分不准确？**
A: 当前使用的是基于规则的简化版本，后续会引入机器学习模型提高准确性。

**Q: 如何添加自定义敏感词？**
A: 目前敏感词列表硬编码在 `SpamAnalysisServiceImpl` 中，后续会改为从数据库或配置文件读取。

**Q: 数据更新频率是多少？**
A: 目前需要手动刷新，后续会实现自动定时刷新和WebSocket实时推送。

## 开发者

如有问题或建议，请联系开发团队。
