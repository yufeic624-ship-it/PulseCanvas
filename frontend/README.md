# 微博舆情分析系统前端

本目录为微博热点话题舆情态势分析与可视化系统的前端项目，基于 Vue 3、Element Plus、Vue Router、Axios、ECharts 和 Vite 实现。

## 技术栈

- Vue 3 Composition API
- Element Plus
- Vue Router 4
- Axios
- ECharts 5
- vue-echarts
- Vite 5

## 项目结构

```text
frontend/
├── src/
│   ├── api/              # 后端接口封装
│   ├── router/           # 路由配置
│   ├── utils/            # axios 请求封装
│   ├── views/            # 页面组件
│   │   ├── Login.vue
│   │   ├── Layout.vue
│   │   ├── Dashboard.vue
│   │   ├── TopicManage.vue
│   │   ├── TaskManage.vue
│   │   ├── Analysis.vue
│   │   ├── Summary.vue
│   │   └── AdminManage.vue
│   ├── App.vue
│   └── main.js
├── index.html
├── vite.config.js
└── package.json
```

## 启动

安装依赖：

```bash
npm install
```

启动开发服务器：

```bash
npm run dev
```

默认访问：

```text
http://127.0.0.1:3000/
```

构建生产版本：

```bash
npm run build
```

## 页面说明

### 登录页

- 输入用户名和密码。
- 选择用户登录或管理员登录。
- 登录成功后保存 token、角色和用户信息到 localStorage。

### 工作台

- 展示微博热搜候选话题。
- 支持加入话题。
- 支持加入并采集。
- 提供话题池、采集任务、分析报告等快捷入口。

### 话题池

- 展示已加入话题。
- 支持从热搜选择和手动加入。
- 支持多选后批量开始采集、批量删除。
- 单个话题支持查看任务、开始采集、分析、总结、打开微博话题。

### 采集任务

- 展示任务状态和实时进度。
- 支持创建任务、停止任务、删除任务、重试失败任务。
- 支持多选后批量停止、批量删除。

### 舆情分析

- 情感统计卡片。
- 情感分布饼图。
- 评论趋势折线图。
- 高频关键词。
- 风险等级和峰值说明。
- 评论列表、风险评论筛选、点赞数、打开帖子。

### 总结报告

- 展示舆情研判报告。
- 包括一句话结论、风险等级、舆情阶段、关键词、观点聚类、风险评论、代表评论和证据链。

### 管理员后台

- 用户和管理员账号管理。
- Cookie 池管理。
- Cookie 启用、禁用、删除、测试。

## API 代理

开发环境中，Vite 会将 API 请求代理到后端服务：

```text
http://localhost:8080
```

启动前请确保后端已经运行。

## 默认账号

| 角色 | 用户名 | 密码 |
|---|---|---|
| 管理员 | admin | 12345 |
| 普通用户 | user | 12345 |

## 注意事项

- 普通用户只能看到自己的话题和采集任务。
- 管理员可以看到所有用户的数据。
- Cookie 池只在管理员后台维护。
- 采集结果依赖微博页面结构和 Cookie 可用性。
