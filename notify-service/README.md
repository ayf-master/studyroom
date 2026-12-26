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
- `notify-service/sql/sys_notify_template.sql` —— 模板表（自带 5 条示例模板）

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
