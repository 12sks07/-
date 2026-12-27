# 个人运动打卡健身管理系统

《Java 与数据库应用开发实践》课程项目。Java 负责业务和界面，SQL Server 负责存数据，
两边通过 JDBC 连接。

这一版特意做得简单：

- **只有一个包 `sport`**，24 个 Java 文件都在 `src\sport` 下面，按用途分成 5 个文件夹（启动和工具 / 实体类 / 数据库操作 / 业务逻辑 / 界面），一眼能找到；
- **没有 lambda、没有自绘图形、没有自定义组件**，全部用 Swing 自带的标准控件；
- **每个类只干一件事**，类名就是它的作用（`UserDao` 查用户、`RecordPanel` 是打卡页面）；
- 注释都用大白话写，看不懂的地方直接看注释。

---

## 一、目录结构

```
E:\个人运动打卡系统
├─ 1_建库建表.sql          建库、5 张表、索引、2 个视图、1 个存储过程
├─ 2_初始化数据.sql        8 种运动 + 演示账号 + 计划 / 打卡 / 体重演示数据
├─ 运行程序.bat            双击就能编译 + 启动（不用开 IDEA 也行）
├─ 运行自测.bat            双击跑一遍自测，不开窗口，逐项打印结果
├─ README.md               本文件
├─ lib\
│   └─ mssql-jdbc-13.6.0.jre11.jar    SQL Server 的 JDBC 驱动
├─ src\sport\            24 个 .java 文件，按用途分 5 个文件夹
│   ├─ 1_启动和工具\      3 个：SportApp / Test / DBUtil
│   ├─ 2_实体类\          5 个：User / SportType / SportPlan / SportRecord / WeightLog
│   ├─ 3_数据库操作\      5 个：UserDao / SportTypeDao / SportPlanDao / SportRecordDao / WeightLogDao
│   ├─ 4_业务逻辑\        4 个：UserService / RecordService / PlanService / ReportService
│   └─ 5_界面\            7 个：LoginFrame / MainFrame / 5 个 Panel
└─ out\                   编译出来的 .class，删掉也没关系，会重新生成
```

> 说明：文件夹只是用来分类的，**包名仍然是 `sport`**，所以每个 `.java` 第一行都还是
> `package sport;`，互相调用也不用写 import。文件挪位置不影响编译和运行。

---

## 二、怎么运行

**第 1 步：建数据库**（只需要做一次，重复执行也不会报错）

用 SSMS 或命令行依次执行：

```
1_建库建表.sql
2_初始化数据.sql
```

命令行方式（注意 `-C` 和 `-f 65001` 不能少）：

```
sqlcmd -S "localhost,1433" -U sa -P 123456 -C -f 65001 -i "1_建库建表.sql"
sqlcmd -S "localhost,1433" -U sa -P 123456 -C -f 65001 -i "2_初始化数据.sql"
```

**第 2 步：运行程序**，两种方式随便选一种

- 双击 `运行程序.bat`（最简单）；
- 或者用 IDEA 打开这个文件夹，运行 `src\sport\1_启动和工具\SportApp.java` 的 main 方法。

演示账号：**demo / 123456**

**第 3 步（可选，答辩前建议做）**：双击 `运行自测.bat`，会逐项打印“连接、登录、打卡、统计、
存储过程”等检查结果，全打“成功”就说明系统是通的。

---

## 三、24 个文件分别是干什么的

### 1. 启动和工具（3 个）

| 文件 | 作用 |
| --- | --- |
| `SportApp.java` | 程序入口，main 方法在这里。先检查数据库能不能连上，再打开登录窗口 |
| `DBUtil.java` | 数据库连接工具。连接地址、账号、密码只写在这一个文件里 |
| `Test.java` | 自测程序，不开窗口，在控制台逐项检查功能是否正常（答辩前跑一遍） |

### 2. 实体类（5 个，一张表一个）

| 文件 | 对应表 | 说明 |
| --- | --- | --- |
| `User.java` | user_info | 用户 |
| `SportType.java` | sport_type | 运动类型（跑步、游泳…） |
| `SportPlan.java` | sport_plan | 运动计划 |
| `SportRecord.java` | sport_record | 打卡记录 |
| `WeightLog.java` | weight_log | 体重记录 |

实体类只负责装数据，一个字段对应表里的一列，不写 SQL。

### 3. 数据库操作（5 个，一张表一个）

| 文件 | 主要方法 |
| --- | --- |
| `UserDao.java` | 按账号查用户、注册、改资料、改密码、更新体重 |
| `SportTypeDao.java` | 查全部运动类型、按编号查一个 |
| `SportPlanDao.java` | 计划增删改、查列表（连视图算完成次数） |
| `SportRecordDao.java` | 打卡增删改、按月查、查最近 8 条、算今日/近 7 天/本月汇总 |
| `WeightLogDao.java` | 体重增删查、查最早一条 |

写法统一，都是：**拿连接 → 写 SQL → 执行 → finally 里关连接**。

### 4. 业务逻辑（4 个）

| 文件 | 作用（也是答辩的重点） |
| --- | --- |
| `UserService.java` | 登录校验、注册校验、密码加密（SHA-256） |
| `RecordService.java` | **热量计算公式**、打卡的校验和保存 |
| `PlanService.java` | 计划校验（日期、目标次数）、删除前检查有没有打卡 |
| `ReportService.java` | 今日/近 7 天/本月统计、连续打卡天数、类型分布、减重进度 |

### 5. 界面（7 个）

| 文件 | 对应页面 |
| --- | --- |
| `LoginFrame.java` | 登录窗口（注册表单也在这里） |
| `MainFrame.java` | 主窗口，用选项卡装 5 个页面 |
| `DashboardPanel.java` | 首页：4 个数字卡片 + 目标进度条 + 最近打卡 |
| `RecordPanel.java` | 打卡记录：按月查、新增、修改、删除 |
| `PlanPanel.java` | 运动计划：新建、修改、标记完成/放弃、删除 |
| `ReportPanel.java` | 数据统计：本月汇总、运动类型分布、体重记录 |
| `ProfilePanel.java` | 个人中心：改资料、改密码、看 BMI |

界面之间互不干扰，每个页面自己查自己的数据，改完数据通知 `MainFrame.refreshAll()` 全部刷新。

---

## 四、三个关键设计（老师爱问）

**1. 热量怎么算的？**

```
消耗 = 该运动每分钟参考消耗 × 时长（分钟） × (当前体重 ÷ 65)
```

计算在 `RecordService.calcCalorie()` 里。为什么要乘体重系数：体重越重，做同样的运动消耗越多，
所以用 65 公斤当基准，按体重比例放大。结果保留 1 位小数。
`2_初始化数据.sql` 里那 10 条演示打卡的热量也是照这个公式算出来的，可以随手挑一条验算。

**2. 密码为什么不能直接存明文？**

`UserService.encrypt()` 把密码加上一段固定文字（盐）后做 SHA-256，得到 64 位字符串存进数据库。
登录时把输入的密码用同样方法算一遍，和数据库里的值比对，一样才放行。
即使别人拿到数据库，也看不到原始密码。

**3. 数据库里的视图和存储过程用在哪？**

| 对象 | 用途 | 谁在用 |
| --- | --- | --- |
| 视图 `v_month_stat` | 按月汇总打卡次数/分钟/热量 | `SportRecordDao.sumByMonth()` |
| 视图 `v_plan_progress` | 每个计划已完成多少次 | `SportPlanDao.findByUser()` |
| 存储过程 `sp_type_stat` | 某月各运动类型的分布 | `ReportService.typeStat()`（界面调它） |
| 索引 3 个 | 加快按用户+时间、按类型、按日期查询 | 数据库自动用 |

除了上面这些，数据库里还有 **6 个外键**（保证用户、运动类型、计划都真实存在）和
**11 条 CHECK 约束**（限制身高、体重、时长、状态等取值范围）。外键 + CHECK + 主键 + 唯一约束，
就是数据库课里讲的“数据完整性”，答辩时可以专门说这一段。

---

## 五、建议的阅读顺序

1. `DBUtil.java` —— 先搞清连接是怎么来的；
2. 5 个实体类 —— 每张表长什么样；
3. `UserDao.java` 和 `SportRecordDao.java` —— 看 JDBC 怎么增删改查；
4. `RecordService.java` —— 看业务规则和热量公式；
5. `LoginFrame.java` 和 `RecordPanel.java` —— 看界面怎么调用业务方法；
6. `SportApp.java` —— 最后看整体是怎么串起来的。

---

## 六、常见问题

**连不上数据库？**

1. SQL Server 服务没启动（服务名 `MSSQL$SQLEXPRESS01`）；
2. `DBUtil.java` 里的账号密码和本机不一致（当前是 `sa / 123456`，端口 1433）；
3. 连接串里必须有 `encrypt=false;trustServerCertificate=true`，否则会报证书错误。

**中文显示成方块？**

`SportApp` 里已经统一设了“微软雅黑”，如果换了电脑没有这个字体，改成 `宋体` 即可。

**程序启动报找不到驱动？**

`lib\mssql-jdbc-13.6.0.jre11.jar` 要加到 classpath。用 IDEA 打开时已经配好，
用 bat 运行时脚本里已经写好 `-cp`。
