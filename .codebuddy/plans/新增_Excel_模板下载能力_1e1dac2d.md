---
name: 新增 Excel 模板下载能力
overview: 在“修改箱号信息”弹窗增加模板下载按钮；后端用通用模板注册机制从 classpath/resources/template 提供 xlsx，前端提供可复用的下载 API，便于后续扩展物流单、车辆计划等模板。
todos:
  - id: template-file
    content: 使用 [skill:xlsx] 校验并复制模板到 resources/template
    status: completed
  - id: backend-api
    content: 新增模板枚举、下载服务与 Controller 接口
    status: completed
    dependencies:
      - template-file
  - id: frontend-api
    content: 新增前端模板 API 与通用 blob 下载工具
    status: completed
  - id: ui-button
    content: 在修改箱号信息弹窗添加模板下载按钮
    status: completed
    dependencies:
      - frontend-api
  - id: docs-test
    content: 补充模板下载测试与 README 文档
    status: completed
    dependencies:
      - backend-api
  - id: verify
    content: 运行 Maven 测试与前端构建验证
    status: completed
    dependencies:
      - ui-button
      - docs-test
---

## User Requirements

- 在“修改箱号信息”弹窗的提示区域增加模板下载入口，文案为“下载修改收货通知单箱号信息模板”。
- 用户提供的 Excel 文件作为该模板入库，点击入口后由浏览器下载，下载文件名使用中文可读名称。
- 现有提示文案、拖拽上传区、上传并处理流程保持不变。
- 模板需要支持后续扩展：采购物流单模板、车辆计划模板等。
- 模板维护应低耦合，新增模板时无需改动上传处理逻辑或页面渲染组件。

## Product Overview

弹窗保持现有布局，仅在灰色提示区域内增加带下载图标的文字按钮。用户点击后浏览器直接下载 xlsx 模板；下载过程中按钮可短暂禁用，避免重复点击。

## Core Features

- 收货通知单箱号信息模板下载
- 多业务模板统一维护机制
- 中文下载文件名与错误提示
- 不侵入现有 Excel 上传处理流程

## Tech Stack Selection

- 后端：现有 Spring Boot + Java 8 工程，复用 Spring MVC、classpath 资源读取和现有 `AjaxResult` 约定。
- 前端：现有 Vue 2 + Element UI + RuoYi `request` 封装，复用 `responseType: 'blob'` 下载模式。
- 模板文件：xlsx 原样存放于 `src/main/resources/template/`，不新增文件解析依赖。

## Implementation Approach

采用“模板 key 注册表 + 通用下载接口”的方案。后端用枚举维护 `key 到 classpath路径、下载文件名` 的映射，Service 按 key 读取资源字节，Controller 统一输出 xlsx 下载响应。前端新增通用模板 API 和通用 blob 下载工具，页面只传入 `receiveBoxNo` 这个 key。

关键决策：

- 选择枚举注册表而非数据库或配置文件：当前模板数量少，编译期白名单更安全、改动集中；后续模板增多时可平滑改为配置驱动。
- 选择通用 `/kingdee/template/download?key=...` 而非按业务独立接口：物流单、车辆计划后续复用同一套下载链路，避免重复 Controller 和 API。
- 模板物理文件名使用 ASCII，下载时使用中文名：规避 classpath 路径和 URL 编码问题，同时保留用户可读体验。
- 不改动 `/kingdee/tool/excel/process`：下载模板和上传处理是两个独立关注点，降低回归风险。

性能与可靠性：

- 单次下载复杂度为 O(模板文件大小)，模板为小体积 xlsx，直接读入 `byte[]` 即可，不做缓存。
- key 走枚举白名单，避免任意 classpath 文件读取。
- 未知 key 由 `IllegalArgumentException` 返回 400 JSON；资源缺失返回明确错误文案。
- 前端对 blob 响应做 JSON 检测，后端报错时展示 `msg`，避免把错误 JSON 当成 Excel 下载。

## Implementation Notes

- 复制用户提供的 `修改采购收货单模板.xlsx` 到 `src/main/resources/template/receive-box-no-template.xlsx`。
- 使用 [skill:xlsx] 校验模板可正常打开，并核对固定 11 列、K 列表头“收货通知单号”与现有处理逻辑一致。
- 新增模板枚举时只登记三项：key、classpath 路径、浏览器下载文件名。
- 读取资源使用 Spring `ClassPathResource` 与 `FileCopyUtils.copyToByteArray`，不引入新依赖。
- 下载响应复用 `ExcelResponseWriter.write`，并补充 `Cache-Control: no-store`。
- 前端把现有 `saveExcelBlob` 的通用逻辑抽到工具函数，保持现有导出成功提示不变。
- 弹窗使用 `el-alert` 的 title slot 放入按钮，保持原提示文案与上传区分组。
- 验证命令需沿用项目约定：`mvn "-Dmaven.resolver.transport=wagon" -B test` 与 `cd ruoyi-ui; npm run build`。

## Architecture Design

前端按钮只负责传模板 key，不感知后端文件路径；后端 Controller 只负责响应下载，不感知业务上传流程；Service 和枚举集中维护所有模板。新增物流单或车辆计划模板时，只需增加资源文件和一条枚举记录，前端其他模块可直接复用同一个 API。

数据流：
按钮点击 → 前端模板 API → 后端模板 Controller → 模板 Service → 模板枚举定位 classpath 资源 → 写入下载响应 → 前端 blob 工具触发浏览器下载。

## Directory Structure

```text
project-root/
├── src/main/resources/template/
│   └── receive-box-no-template.xlsx  # [NEW] 从用户提供的“修改采购收货单模板.xlsx”复制而来；作为收货通知单箱号信息模板原样存储。
├── src/main/java/com/ruoyi/kingdee/constant/
│   └── ExcelTemplate.java            # [NEW] 模板枚举。维护 key、classpath 资源路径、中文下载文件名；提供按 key 查找与未知 key 校验，后续新增模板只改此处。
├── src/main/java/com/ruoyi/kingdee/service/
│   └── ExcelTemplateDownloadService.java # [NEW] 模板下载服务。按 key 从枚举取配置，使用 ClassPathResource 读取字节；资源缺失时抛出可读 IllegalArgumentException。
├── src/main/java/com/ruoyi/kingdee/controller/
│   └── ExcelTemplateController.java # [NEW] 通用模板下载接口。提供 GET /kingdee/template/download?key=...，复用 ExcelResponseWriter 输出 xlsx 附件响应，设置 no-store。
├── src/test/java/com/ruoyi/kingdee/
│   └── ExcelTemplateControllerTest.java # [NEW] 模板下载测试。覆盖合法 key 返回 xlsx 附件头与文件字节、未知 key 返回 400 JSON、下载文件名为中文。
├── ruoyi-ui/src/api/kingdee/
│   └── template.js                   # [NEW] 通用模板 API。封装 downloadExcelTemplate(key)，GET /kingdee/template/download，responseType 为 blob，供收货单及其他模块复用。
├── ruoyi-ui/src/utils/
│   └── download.js                   # [NEW] 通用 blob 下载工具。识别 JSON 错误 blob、创建对象 URL、触发 a 标签下载并释放 URL；导出 saveBlob(blob, fileName, successMessage)。
├── ruoyi-ui/src/views/kingdee/receive/
│   └── index.vue                     # [MODIFY] 在“修改箱号信息”弹窗提示区域用 title slot 增加模板下载按钮；新增 templateDownloading 状态和 downloadTemplate 方法；复用通用 saveBlob。
└── README.md                         # [MODIFY] 增加模板下载接口说明与模板维护说明，说明后续新增模板只需添加资源和枚举项。

## Agent Extensions

### Skill

- **xlsx**
- Purpose: 校验用户提供的模板文件是有效 xlsx，并核对固定 11 列及 K 列表头“收货通知单号”等结构与现有上传处理逻辑一致。
- Expected outcome: 确认该文件可作为 `receive-box-no-template.xlsx` 入库；若结构不一致，在执行前给出明确提示，避免发布错误模板。