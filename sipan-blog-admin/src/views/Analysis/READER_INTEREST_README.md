# 读者阅读兴趣迁移分析功能

## 功能概述

读者阅读兴趣迁移分析是一个智能化的数据分析模块，为管理员提供用户阅读兴趣的变化趋势、迁移路径和关联性分析，帮助优化内容推荐策略和指导内容运营方向。

## 主要功能

### 1. 标签热度趋势图
- **展示内容**：Top 10热门标签在不同时间段的访问量（PV）变化
- **可视化方式**：多折线图
- **数据维度**：按日统计每个标签的PV
- **价值**：识别热门话题的兴起和衰退周期

### 2. 用户兴趣多样性指数
- **展示内容**：
  - 平均标签数：人均访问的不同标签数量
  - 多样性指数：基于信息熵计算的兴趣多样性评分（0-1）
- **可视化方式**：双Y轴折线图
- **价值**：监控平台内容生态健康度，避免信息茧房

### 3. 兴趣迁移桑基图
- **展示内容**：用户在两个时间段之间兴趣标签的流转情况
- **示例**：上周关注"Java"的用户，本周有多少转向了"Python"或"微服务"
- **可视化方式**：桑基图（Sankey Diagram）
- **价值**：发现用户兴趣演变路径，指导内容推荐

### 4. 标签关联性热力图
- **展示内容**：不同标签之间的共现关系强度
- **示例**：喜欢"Spring Boot"的用户也常看"Docker"和"Redis"
- **可视化方式**：矩阵热力图
- **价值**：挖掘潜在的内容关联，优化标签体系

## 技术实现

### 后端实现

#### VO类
- `InterestTrendVO.java` - 标签热度趋势数据
- `InterestMigrationVO.java` - 兴趣迁移数据（桑基图）
- `TagCorrelationVO.java` - 标签相关性数据（热力图）
- `InterestDiversityVO.java` - 兴趣多样性指数数据

#### Service层
- `ReaderInterestAnalysisService.java` - 服务接口
- `ReaderInterestAnalysisServiceImpl.java` - 服务实现

核心算法：
1. **标签热度统计**：基于访问日志聚合热门标签的PV/UV
2. **兴趣迁移计算**：对比两个时间段用户的标签访问差异
3. **标签相关性**：计算标签间的共现频率和相关系数
4. **多样性指数**：基于信息熵公式计算用户兴趣分散度

#### Controller层
- `ReaderInterestAnalysisController.java` - REST API控制器

API接口：
- `GET /api/admin/reader-interest/tag-heat-trend` - 获取标签热度趋势
- `GET /api/admin/reader-interest/migration` - 获取兴趣迁移数据
- `GET /api/admin/reader-interest/correlation` - 获取标签相关性
- `GET /api/admin/reader-interest/diversity` - 获取兴趣多样性指数

#### Mapper层
- `BlogAccessLogMapper.java` - 新增5个查询方法
- `BlogAccessLogMapper.xml` - XML实现的复杂查询

### 前端实现

#### API接口
`sipan-blog-admin/src/api/analysis.js` 新增4个API函数

#### 页面组件
`sipan-blog-admin/src/views/Analysis/ReaderInterestAnalysis.vue`

主要特性：
- ECharts图表渲染（折线图、桑基图、热力图）
- 日期范围选择器（支持预设：7天、30天、90天）
- 响应式布局，自适应窗口大小
- 异步数据加载，并行请求优化性能

#### 路由配置
- 路由路径：`/analysis/reader-interest`
- 菜单项：数据分析 > 读者兴趣迁移分析

## 使用说明

### 访问路径
登录后，在左侧菜单中找到：
**数据分析 > 读者兴趣迁移分析**

或直接访问：`/admin/analysis/reader-interest`

### 操作流程

1. **查看标签热度趋势**
   - 选择时间范围（默认最近30天）
   - 查看Top 10标签的访问量变化
   - 识别上升趋势和下降趋势的标签

2. **分析兴趣多样性**
   - 观察平均标签数和多样性指数的变化
   - 关注多样性指数低于0.6的时期（黄色警戒线）
   - 评估平台内容生态的健康度

3. **探索兴趣迁移路径**
   - 使用"对比时间段"选择器设置两个时间段
   - 桑基图显示用户从哪些标签迁移到哪些标签
   - 线条粗细表示迁移用户数量的多少

4. **研究标签关联性**
   - 热力图颜色越深表示两个标签的共现频率越高
   - 发现经常被同一用户阅读的标签组合
   - 用于优化推荐算法和标签推荐

### 数据说明

- **仅统计登录用户**：匿名访问不计入兴趣分析
- **仅统计已发布文章**：草稿、待审核、下架文章不计入
- **最小样本阈值**：兴趣迁移过滤少于5人的小样本数据
- **多样性指数范围**：0-1，越高表示兴趣越分散

## 性能优化

### 后端优化
1. **SQL索引优化**：利用现有的idx_post_id、idx_user_id、idx_access_time索引
2. **查询优化**：使用子查询和JOIN减少数据库往返次数
3. **分页限制**：标签热度默认返回Top 10，可配置

### 前端优化
1. **并行加载**：4个图表数据同时请求，减少等待时间
2. **懒加载**：ECharts实例按需创建
3. **防抖处理**：窗口resize时自动调整图表大小

### 后续优化建议（Phase 2）
1. **定时预计算**：每天凌晨计算前一天的统计数据，存入缓存表
2. **Redis缓存**：热点数据缓存24小时
3. **数据归档**：定期清理6个月前的访问日志

## 注意事项

1. **数据依赖**：需要`blog_access_log`表有足够的数据才能看到有意义的分析结果
2. **权限要求**：需要ADMIN角色才能访问此页面
3. **浏览器兼容**：建议使用Chrome、Firefox等现代浏览器
4. **首次加载**：如果数据量大，首次加载可能需要几秒时间

## 故障排查

### 问题1：图表显示空白
- 检查浏览器控制台是否有API错误
- 确认`blog_access_log`表中有数据
- 确认文章状态为"已发布"（status=2）

### 问题2：桑基图没有数据
- 确保两个时间段都有用户访问记录
- 尝试减小时间间隔（如从30天改为7天）
- 降低最小用户数阈值（默认为5）

### 问题3：热力图标签太多重叠
- 减少topN参数（默认15，可改为10）
- 缩短时间范围

## 扩展方向

### Phase 2 - 增强功能
- [ ] 添加导出报告功能（PDF/Excel）
- [ ] 支持自定义标签筛选
- [ ] 添加用户分群分析（新用户 vs 老用户）
- [ ] 集成推荐系统日志，分析推荐命中率

### Phase 3 - 智能化
- [ ] 异常检测：自动识别兴趣突变
- [ ] 预测分析：预测未来热门标签
- [ ] A/B测试支持：对比不同运营策略效果

## 相关文件清单

### 后端文件
```
src/main/java/com/sipanblog/sipanblogsystem/
├── VO/
│   ├── InterestTrendVO.java
│   ├── InterestMigrationVO.java
│   ├── TagCorrelationVO.java
│   └── InterestDiversityVO.java
├── Service/
│   ├── ReaderInterestAnalysisService.java
│   └── Impl/
│       └── ReaderInterestAnalysisServiceImpl.java
├── Controller/
│   └── ReaderInterestAnalysisController.java
└── Mapper/
    └── BlogAccessLogMapper.java (新增方法)

src/main/resources/mapper/
└── BlogAccessLogMapper.xml (新建)
```

### 前端文件
```
sipan-blog-admin/
├── src/
│   ├── api/
│   │   └── analysis.js (新增4个API函数)
│   ├── views/
│   │   └── Analysis/
│   │       └── ReaderInterestAnalysis.vue (新建)
│   ├── router/
│   │   └── index.js (新增路由)
│   └── layouts/
│       └── BasicLayout.vue (新增菜单项)
```

## 版本历史

- v1.0 (2026-04-30): 初始版本，实现四大核心功能
