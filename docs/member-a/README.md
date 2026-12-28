# 成员 A 技术手册：预约核心与网关

这份手册对应成员 A 负责的 `reservation-service` 与 `gateway-service`。当前完成的是第一个可运行核心闭环：统一预约状态机、30 分钟时段占用、自习座位预约的提交/取消/位置签到/结束，以及网关 JWT 鉴权。

## 先建立正确的心智模型

预约业务分成三层，读代码时不要把职责混在一起：

1. **状态机**只决定“当前状态能不能做这个动作”。例如只有 `PENDING_CHECKIN` 能签到，只有 `IN_USE` 能结束。入口是 `ReservationStateMachine`。
2. **规则对象**只做与数据库无关的计算。签到窗口和卡点取消在 `ReservationTimePolicy`，Haversine 距离和精度检查在 `GeoUtils`，教室时段规则在 `OccupancyRules`。
3. **应用服务**负责一次业务动作的完整事务。`ReservationServiceImpl` 锁定数据库记录、写预约、占用或释放资源、更新状态。

状态流转如下：

```mermaid
stateDiagram-v2
    [*] --> PENDING_CHECKIN: 创建预约
    PENDING_CHECKIN --> IN_USE: 位置签到
    PENDING_CHECKIN --> CANCELLED: 开始前取消
    PENDING_CHECKIN --> NO_SHOW: 超时未签到
    IN_USE --> COMPLETED: 到点或正常结束
    IN_USE --> ENDED_EARLY: 主动提前结束
```

## 为什么需要三张占用表

只查一次“有没有冲突”再插入，两个并发请求可能同时查到“没有”，最后一起写入，这就是超卖。当前实现让数据库成为并发裁判。

| 表 | 唯一约束 | 解决的问题 |
| --- | --- | --- |
| `classroom_slot_occupancy` | `classroom_id + slot_date + slot_start` | 一个教室时段只有一行，事务里 `FOR UPDATE` 后串行更新容量和占用模式 |
| `seat_slot_occupancy` | `seat_id + slot_date + slot_start` | 同一个座位同一时段只能被一个有效预约占用 |
| `student_slot_occupancy` | `user_id + slot_date + slot_start` | 同一个学生同一时段只能有一个待签到或使用中的预约 |

教室时段行有三种模式：`OPEN`、`SEAT`、`QA`、`ACTIVITY`。

- 自习座位使用 `SEAT`，多个学生共享教室容量，`booked_count` 加一。
- 答疑和活动教室按“整间教室”占用，只有 `OPEN` 才允许进入。
- 取消、爽约或提前结束时，先删除座位和学生时段记录，再把教室时段计数减一；计数归零时模式恢复为 `OPEN`。

这里有一个需要和团队确认的业务解释：当前模型假设“教师答疑占用整间教室，不能同时安排自习座位”。如果团队希望答疑与自习共存，只需调整 `OccupancyRules` 和占用更新逻辑，不需要改状态机。

## `FOR UPDATE` 如何解决并发

创建座位预约的事务顺序是：

1. 校验时间、教室、座位和禁约状态。
2. 插入 `reservation`，初始状态为 `PENDING_CHECKIN`。
3. 插入 `student_slot_occupancy`，同一学生并发抢同一时段会被唯一键拦住。
4. 插入 `seat_slot_occupancy`，同一座位并发抢同一时段会被唯一键拦住。
5. 对每个 30 分钟教室时段执行 `INSERT IGNORE` 初始化，再 `SELECT ... FOR UPDATE` 锁行。
6. 在锁内检查模式和容量，更新 `booked_count`。

事务中任意一步抛异常，前面写入全部回滚。

## Haversine 和签到窗口

浏览器上报纬度、经度和 `accuracy`。后端先检查 `accuracy <= 100` 米，再用 Haversine 公式计算“教室坐标到用户坐标”的球面距离，距离超过教室 `radius_meters` 时拒绝签到。

正常签到窗口是开始前 5 分钟到开始后 15 分钟，首尾都包含。开始后 15 到 30 分钟返回补签提示，开始后 30 分钟之后视为过期。补签审核接口属于后续里程碑。

## 网关安全边界

`JwtAuthFilter` 负责三件事：

1. 登录、注册和 GET 健康检查放行。
2. 校验 `Authorization: Bearer ...`，从 JWT 中取出用户 ID 和角色。
3. **先删除客户端传入的 `X-User-Id`、`X-User-Role`，再写入 JWT 中的可信值**，防止客户端伪造管理员头。

网关还会拒绝所有包含 `/internal/` 的外部请求。服务间 Feign 调用直连目标服务，不应该经统一网关暴露。

## 按这个顺序读代码

1. `ReservationStateMachine`：先看状态流转，再看两个非法流转测试。
2. `ReservationTimePolicy`：看 5/15/30 分钟边界和卡点取消 30 分钟边界。
3. `OccupancyRules` 和 `reservation_schema.sql`：看唯一约束与 `mode`。
4. `ReservationServiceImpl.createSeatReservation`：跟着一次成功预约读完事务。
5. `cancelReservation` 和 `checkIn`：对照成功与失败测试看锁定和状态变化。
6. `JwtAuthFilter` 和 `JwtAuthFilterTest`：重点看请求头覆盖。

## 自己复现核心代码

先跑通自动化验证：

```powershell
mvn test
mvn -pl reservation-service -am test
mvn -pl gateway-service -am test
```

当前测试覆盖 29 个场景：状态流转、签到时间边界、卡点取消边界、Haversine 距离与精度、容量共享、整间占用冲突、禁约拦截、座位重复冲突、免费/卡点取消、签到成功/精度不足、提前结束、服务上下文启动、网关路由绑定，以及网关缺失 token、伪造请求头、公开健康检查、internal 拦截和非法 token。

准备数据库后执行：

```sql
SOURCE docs/sql/reservation_schema.sql;
SOURCE docs/sql/reservation_seed.sql;
```

外部接口经网关访问。下面示例假设已经通过用户服务登录取得学生 token：

```http
POST /api/reservation/seat
Authorization: Bearer <student-token>
Content-Type: application/json

{
  "classroomId": 1,
  "seatId": 101,
  "date": "2026-12-23",
  "startTime": "10:00:00",
  "endTime": "11:00:00"
}
```

其他接口：`GET /api/reservation/{id}`、`POST /api/reservation/{id}/cancel`、`POST /api/reservation/{id}/check-in`、`POST /api/reservation/{id}/end?early=true`。

## 建议的复现练习

1. 不看代码，在纸上写出 6 个状态和 5 类动作，再对照 `ReservationStateMachine`。
2. 把 `10:00-11:00` 拆成两个 30 分钟时段，手写每一步会写哪几张表。
3. 解释为什么只给 `classroom_slot_occupancy` 加唯一约束还不够，必须再给具体座位和学生加唯一约束。
4. 用 Haversine 公式手算纬度相差 `0.01` 度时约 1111 米。
5. 运行测试后，故意把签到窗口的 `15` 改成 `14`，观察哪个边界测试失败，再改回。
6. 自己新增一个测试：学生尝试操作他人预约，应得到 `403`。

## 当前里程碑边界与下一步

这个里程碑已经能独立验证预约状态、时间、定位、占用并发规则和网关鉴权。以下部分尚未接入，按依赖顺序继续：

1. `NO_SHOW` 定时判定与自动结束；接入信誉扣分、教师履约记录。跨服务结算应使用 outbox 或 Seata，不要只把 Feign 调用塞进本地事务。
2. 候补队列：等待、通知、10 分钟确认、顺延和转预约。
3. 续约：校验下一时段、候补队列优先、同步取消续约时段。
4. 教师答疑预约与活动教室预约，复用同一状态机和教室时段模式。
5. 教师改期、批量取消和通知模板调用。
6. 真实 MySQL、Nacos 和多服务端到端联调。

当前 `cancelPenaltyPoints` 只记录本次取消按规则应扣的分数，尚未调用 `credit-service` 实际扣分。

## 本次顺带修复的框架问题

原工程能通过旧版本编译，但 `Spring Boot 4.1.4` 与 `Spring Cloud 2023.0.1` 在运行时不兼容，服务启动会因缺少 Boot 4 迁移后的类而失败。另外根 POM 重复声明了模块，MyBatis Plus 仍在使用 Boot 3 starter，Gateway 5 的依赖名和配置前缀也已变化。

本次统一调整为：Spring Cloud `2025.1.6`、Spring Cloud Alibaba `2025.1.0.0`、MyBatis Plus `3.5.19` Boot 4 starter，以及 Gateway `spring-cloud-starter-gateway-server-webflux` 和 `spring.cloud.gateway.server.webflux` 配置前缀。调整后其余成员模块仍可编译，网关路由和 reservation 上下文都能正常启动。
