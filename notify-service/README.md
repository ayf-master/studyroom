# notify-service 说明（成员 C 负责）

站内信 + 通知模板 + 时效强提示服务。其他服务通过 `common` 里的 Feign 客户端调用，不直接连本服务的数据库。

## 对外接口

| 接口 | 作用 | 调用方 |
| --- | --- | --- |
| `POST /internal/notify/send` | 直接发一条站内信（标题/正文由调用方拼好） | `common.api.NotifyClient`（credit-service 在用） |
| `POST /internal/notify/send-template` | 按模板发：传「模板编号 + 参数」，由本服务渲染后落库 | `common.api.NotifyTemplateClient`（新增） |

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
```

含义：分页默认条数 / 最大条数 / HIGH 强提示有效期天数。改完可热更新，不用重启。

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
| `TEACHER_RESCHEDULE` | 教师改期 | HIGH | newTime |
| `WAITLIST_AVAILABLE` | 候补成功 | HIGH | time |
| `ACTIVITY_CLASSROOM_CANCEL` | 活动教室取消 | HIGH | activityName / reason |
| `ACTIVITY_CLASSROOM` | 活动教室通知 | NORMAL | activityName / time / room |

> ⚠️ reservation 场景的模板编号和参数名**待与 reservation(A) 联调时确认**；确认前请勿改动 credit 场景的编号。
