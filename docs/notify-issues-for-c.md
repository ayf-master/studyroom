# notify-service 待处理清单（给成员 C）

来源：reservation(A) 在接入前通读 `notify-service` + `common` 的 notify 相关代码后的核对结果。
排序按“是否会挡住别人开发”从高到低。每条给出位置，方便直接定位。

---

## P0 必须先修：现在会让 credit / reservation 起不来

### 1. 两个 `@FeignClient` 同名 `notify-service`，没有 `contextId`

- 位置：`common/src/main/java/edu/zjut/studyroom/common/api/NotifyClient.java:9`
  与 `common/src/main/java/edu/zjut/studyroom/common/api/NotifyTemplateClient.java:12`
- 现象：两个接口都是 `@FeignClient(name = "notify-service", path = "/internal/notify")`。
  Spring Cloud OpenFeign 会用 `contextId`（默认取 `name`）去注册 `FeignClientSpecification` Bean，
  两个接口算出同一个 Bean 名 `notify-service.FeignClientSpecification`，而工程没有开
  `spring.main.allow-bean-definition-overriding`，第二个注册时直接抛：

  ```
  The bean 'notify-service.FeignClientSpecification' could not be registered.
  A bean with that name has already been defined and overriding is disabled.
  ```

- 影响：`credit-service` 和 `reservation-service` 都用
  `@EnableFeignClients(basePackages = "edu.zjut.studyroom.common.api")`，会把同一个包下的两个接口都注册。
  所以 credit 也会一起启动失败（`CreditServiceImpl:37` 注入 `NotifyClient`，服务起不来）。
- 建议：加 `contextId`，最简单、零副作用：

  ```java
  @FeignClient(name = "notify-service", contextId = "notifySend",     path = "/internal/notify")
  @FeignClient(name = "notify-service", contextId = "notifyTemplate", path = "/internal/notify")
  ```

### 2. `send` 只支持单个接收人，批量通知要循环 N 次

- 位置：`NotifyInternalController`、`NotifyReq.userId`（单个 `Long`）
- 现象：设计里“教师改期、教师取消”要通知整堂答疑的学生，现在只能 for 循环调 N 次 HTTP。
- 影响：一次改期可能几十次远程调用，超时/部分失败的概率成倍上升。
- 建议：加一个批量入口，内部一次渲染、一次批量落库：

  ```java
  @PostMapping("/send-template-batch")
  Result<Void> sendTemplateBatch(@RequestBody NotifyTemplateBatchReq req); // userIds: List<Long>
  ```

### 3. 调用失败没有幂等键，定时任务重试会重复发消息

- 位置：`NotifyReq` / `NotifyTemplateReq` 没有业务键；`sys_notice` 没有唯一约束
- 现象：reservation 侧定时任务（超时爽约、自动取消答疑）如果重跑，或 Feign 客户端超时重试，
  同一条业务事件会落两条甚至多条消息。
- 建议：请求体加 `bizKey`（如 `reservationId:templateCode`），`sys_notice` 加唯一键
  `uk_biz (biz_key)`，重复插入直接忽略。

---

## P1 建议尽快对齐：reservation 马上要用的模板不全

### 4. 缺 reservation 场景的 5 类模板

现有的是 `TEACHER_CANCEL`、`TEACHER_RESCHEDULE`、`WAITLIST_AVAILABLE`、
`ACTIVITY_CLASSROOM_CANCEL`、`ACTIVITY_CLASSROOM`。还缺：

| 建议 code | 场景 | 需要的参数 |
| --- | --- | --- |
| `RESERVATION_NO_SHOW` | 超时未签到判定爽约、扣分 | room / time / points / score |
| `RESERVATION_REMIND` | 开始前 15 分钟提醒签到 | room / time |
| `WAITLIST_TIMEOUT` | 候补 10 分钟未确认，名额顺延给下一位 | room / time |
| `MAKEUP_RESULT` | 补签审核结果（通过 / 驳回） | result / comment |
| `QA_AUTO_CANCEL` | 教师 20 分钟未确认，系统自动取消答疑 | room / time / teacherName |

### 5. 模板的 `action_url` 全是 NULL，消息点不进去

- 位置：`notify-service/sql/sys_notify_template.sql` 全部 `action_url = NULL`
- 建议：reservation 的消息前端要能跳到预约详情，模板里预置
  `/reservation/{reservationId}` 这类带占位符的链接，参数由调用方传。

### 6. `WAITLIST_AVAILABLE` 参数不足

- 现象：正文只有 `{time}`，没说“多久内必须确认”，也没有预约 id。
- 影响：学生看到通知也不知道什么时候截止、点哪里去确认，10 分钟窗口形同虚设。
- 建议：至少补 `deadline`、`reservationId`。

---

## P2 契约与健壮性：建议明确约定，不一定马上改

### 7. 模板渲染失败会让调用方的本地事务一起回滚

- 位置：`NotifyTemplateServiceImpl.render`，缺参数直接 `throw BusinessException`；
  `sendByTemplate` 在模板停用（`status=0`）时也抛异常。
- 现象：被 `GlobalExceptionHandler` 兜住后返回 **HTTP 200 + code=400**，Feign 侧不会抛异常；
  但调用方一旦判 `code != 0` 就抛自己的异常，reservation 的预约事务会整体回滚。
- 期望约定（二选一，请 C 明确其中一个）：
  - A. notify 侧对“模板配置类错误”降级：记 error 日志、接口仍返回 code=0，不阻断业务；
  - B. 明确要求调用方“通知必须放在事务提交后（`afterCommit`）并 try-catch 吞掉失败”。
- reservation 侧目前按 B 实现，需要 C 确认 B 是团队约定。

### 8. `/internal/**` 没有任何身份校验

- 现象：直连 `9003` 端口的 `/internal/notify/send-template` 可以给任意用户发任意内容的站内信。
- 建议：加一个服务间共享密钥请求头（例如 `X-Internal-Token`）做最简校验；
  至少要在部署层面保证这几个端口不对外暴露。

### 9. `sys_notice` 缺组合索引

- 位置：`notify-service/sql/sys_notice.sql`，现在只有 `KEY idx_user_id (user_id)`
- 现象：未读数、消息列表都是 `user_id + is_read [+ top_flag] + created_at` 组合查询，用户消息一多会扫很多行。
- 建议：`KEY idx_user_read (user_id, is_read, created_at)`。

### 10. 小项

- `NotifyServiceImpl.send` 用 `LocalDateTime.now()` 作 `created_at`，多机部署时钟漂移；可交给 DB 默认值。
- `markRead` 对不存在的 id 静默返回成功，前端无法区分“已读成功”和“消息不存在”。
- `render` 的正则 `\{(\w+)\}` 会把正文里的其它花括号内容也当占位符，模板里别写 JSON 片段。
- `application.yml` 用的是 `optional:nacos:`，Nacos 没起时会静默用默认值，联调时容易误判“配置没生效”。
- README 里写了“不要把改过的 application.yml 提交”，但 `credit-service/src/main/resources/application.yml`
  已经带明文数据库密码进了仓库，建议改成占位符或环境变量。
