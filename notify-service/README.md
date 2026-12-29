# notify-service 说明（成员 C 负责）

站内信 + 通知模板 + 时效强提示服务。其他服务通过 `common` 里的 Feign 客户端调用，不直接连本服务的数据库。

## 对外接口

| 接口 | 作用 | 调用方 |
| --- | --- | --- |
| `POST /internal/notify/send` | 直接发一条站内信（标题/正文由调用方拼好） | `common.api.NotifyClient`（credit-service 在用） |
| `POST /internal/notify/send-template` | 按模板发：传「模板编号 + 参数」，由本服务渲染后落库 | `common.api.NotifyTemplateClient` |
| `POST /internal/notify/send-template-batch` | 按模板批量发：一次渲染、循环落库给多个用户 | `common.api.NotifyTemplateClient` |

## 调用约定（给 credit / reservation 看）

- **幂等键 `bizKey`**：`send` / `send-template` / `send-template-batch` 的请求体都带可选 `bizKey`。
  填了之后，同一业务事件重复调用会**直接忽略**，不会重复落库（`sys_notice` 上有唯一键 `uk_biz`）。
  建议格式 `reservationId:templateCode`；批量时本服务自动拼成 `bizKey:userId`。
- **通知失败不能回滚业务**：按团队约定（成员 A 提出的方案 B），调用方必须把发通知放在
  **本地事务提交后（`afterCommit`）**，并用 try-catch 吞掉通知异常。模板渲染失败、模板停用等
  错误本服务会返回 `code != 0`，但**不应**因此回滚预约/信用等业务事务。

## 怎么把 notify-service 跑起来

三步：建表 → 建 Nacos 配置 → 改数据库密码。

### 1. 建表

在自己本机 MySQL 里建库 `notify_db`，然后依次执行这两个 SQL：

- `notify-service/sql/sys_notice.sql` —— 站内信表
- `notify-service/sql/sys_notify_template.sql` —— 模板表（自带模板，编号见下文「模板编号约定」）

### 2. 建 Nacos 配置

在 Nacos 控制台（`http://127.0.0.1:8848/nacos`）新建配置：

- **Data ID**：`notify-service.yaml`
- **Group**：`DEFAULT_GROUP`（默认）
- **配置格式**：`YAML`
- **配置内容**：

```yaml
notify:
  page-default-size: 10
  page-max-size: 100
  strong-remind-expire-days: 7
  notice-retention-days: 90
  cleanup-cron: "0 0 3 * * *"
  keep-forever-types:
    - CREDIT_VIOLATION
    - CREDIT_BAN
    - TEACHER_AUDIT
    - TEACHER_CANCEL
    - ACTIVITY_CLASSROOM_CANCEL
```

含义：

- 分页默认条数 / 最大条数 / HIGH 强提示有效期天数
- `notice-retention-days`：消息保留天数，默认 90 天；设为 0 或负数可关闭自动清理
- `cleanup-cron`：每天几点清理（默认凌晨 3 点）；**cron 表达式改动需重启生效**
- `keep-forever-types`：永久保留的消息类型白名单，对应违约/取消/禁约/教师履约审核，不参与自动清理

除 `cleanup-cron` 外，其余参数改完可热更新，不用重启。新增业务消息类型若要永久保留，把它的 `type` 加进 `keep-forever-types` 即可。

### 全项目共享配置（Nacos）

项目根目录 `nacos/studyroom-common.yaml` 是成员 C 维护的**全项目参数清单**，集中了需求文档第八章的 22 项时限参数、信誉分数值和教师履约数值。在 Nacos 控制台再建一份配置：

- **Data ID**：`studyroom-common.yaml`
- **Group**：`DEFAULT_GROUP`
- **配置格式**：`YAML`

各服务要在自己的 `application.yml` 里通过 `spring.cloud.nacos.config.shared-configs` 引入它，再用 `@ConfigurationProperties(prefix = "studyroom.reservation")` 之类的类去绑定，参数才会真正生效。目前 notify-service 只读取自己的 `notify-service.yaml`（前缀 `notify`）；共享文件里的 `studyroom.notify.notice-retention-days: 90` 与它保持同值，A/B 接入时照此办理即可。

### 3. 改数据库密码

把 `notify-service/src/main/resources/application.yml` 里的 `spring.datasource.password` 改成**你自己电脑 MySQL 的密码**。

> ⚠️ 密码是各人本地不同的，**不要把改后的 application.yml 提交进 git**。

## 模板占位符说明

模板的标题/正文里用 `{参数名}` 占位，例如：

```
你有一条违约记录：{reason}，扣 {points} 分，当前 {score} 分。
```

调用 `send-template` 时在 `params` 里传对应值；缺参数会直接报错，不会发出残缺内容。

## 模板编号约定

其他服务按「模板编号 + 参数」调用 `send-template`，编号（`code`）必须与下表一致。

### credit 场景

| code | 名称 | 优先级 | 参数 |
| --- | --- | --- | --- |
| `CREDIT_BAN` | 禁约通知 | HIGH | 无 |
| `CREDIT_VIOLATION` | 违约判定 | NORMAL | reason / points / score |
| `TEACHER_AUDIT` | 教师履约审核提醒 | HIGH | count |
| `APPEAL_REJECT` | 申诉结果通知（驳回） | NORMAL | comment |
| `APPEAL_APPROVE` | 申诉结果通知（通过） | NORMAL | 无 |

### reservation 场景

| code | 名称 | 优先级 | 参数 |
| --- | --- | --- | --- |
| `TEACHER_CANCEL` | 教师取消预约 | HIGH | reason |
| `TEACHER_RESCHEDULE` | 教师改期 | HIGH | newTime / reservationId |
| `WAITLIST_CONFIRM` | 候补待确认 | HIGH | deadline / time / reservationId |
| `RESERVATION_REMIND` | 开始前提醒 | NORMAL | time / room |
| `CHECKIN_TIMEOUT_SOON` | 签到即将超时 | HIGH | deadline / points / reservationId |
| `WAITLIST_FAILED` | 候补未成功 | NORMAL | time |
| `ACTIVITY_CLASSROOM_CANCEL` | 活动教室取消（管理员取消） | HIGH | activityName / reason |
| `ACTIVITY_CLASSROOM` | 活动教室通知 | NORMAL | activityName / time / room |
| `RESERVATION_NO_SHOW` | 爽约判定（超时未签到扣分） | NORMAL | room / time / points / score |
| `WAITLIST_TIMEOUT` | 候补超时（名额顺延） | NORMAL | room / time |
| `MAKEUP_RESULT` | 补签结果 | NORMAL | result / comment |
| `QA_AUTO_CANCEL` | 答疑自动取消 | HIGH | room / time / teacherName |

> ⚠️ reservation 场景的模板编号和参数名**待与 reservation(A) 联调时确认**；确认前请勿改动 credit 场景的编号。
> 上面 reservation 的节点与需求文档对应：候补待确认、开始前提醒、即将超时、教师改期/取消、违约判定（爽约）、候补未成功/超时、管理员取消活动教室、补签结果、答疑自动取消。
> 已建过表的本机数据库：先执行 `UPDATE sys_notify_template SET code='RESERVATION_REMIND' WHERE code='START_REMIND'`（若存在旧名），再重新执行一遍 `sys_notify_template.sql` 补进新增模板。
