/* ==========================================================
  一、建库
   ========================================================== */
IF DB_ID('SportCheckinDB') IS NULL      /*作用：传入数据库名字，去系统里查找这个数据库，返回它的内部编号（是一个数字）。*/
BEGIN
    CREATE DATABASE SportCheckinDB;
END
GO

USE SportCheckinDB;  /*接下来我所有的建表、建视图、插入数据，全都在 `SportCheckinDB` 这个数据库里面操作。*/
GO

/* ==========================================================
   二、建 6 张表（5 张业务表 + 1 张体重修改日志表）
   ========================================================== */

-- 1、用户表
IF OBJECT_ID('user_info', 'U') IS NULL  /*去当前数据库查找一个对象，- `user_info`：对象名字- `'U'`：代表 user table，普通用户自己建的表*/
CREATE TABLE user_info0
(
    user_id       INT IDENTITY(1,1) NOT NULL,       -- 用户编号，自动增加
    username      NVARCHAR(30)  NOT NULL,          -- 登录账号
    password      NVARCHAR(64)  NOT NULL,          -- 密码（存的是加密后的摘要，不是明文）4_业务逻辑\UserService.java` 的 encrypt 方法（21～38 行）
    nickname      NVARCHAR(30)  NULL,              -- 昵称
    gender        NVARCHAR(2)   NULL,              -- 性别：男 / 女 / 保密
    height        DECIMAL(5,1)  NULL,              -- 身高，厘米
    weight        DECIMAL(5,1)  NULL,              -- 当前体重，公斤一共最多 5 位数字，小数点后面 1 位。
    target_weight DECIMAL(5,1)  NULL,              -- 目标体重，公斤
    phone         NVARCHAR(20)  NULL,              -- 手机号
    reg_time      DATETIME      NOT NULL DEFAULT GETDATE(),  -- 注册时间，如果我们不给这个字段传时间，数据库自动填入数据库服务器当前的日期时间。
    CONSTRAINT pk_user_info PRIMARY KEY (user_id),         -- 主键            前两个单词为约束起名字
    CONSTRAINT uq_user_username UNIQUE (username),         -- 账号不能重复
    CONSTRAINT ck_user_gender CHECK (gender IN ('男','女','保密') OR gender IS NULL),
    CONSTRAINT ck_user_height CHECK (height IS NULL OR (height >= 100 AND height <= 250)),
    CONSTRAINT ck_user_weight CHECK (weight IS NULL OR (weight >= 20 AND weight <= 300)),
    CONSTRAINT ck_user_target CHECK (target_weight IS NULL OR (target_weight >= 20 AND target_weight <= 300))
);
GO

-- 2、运动类型表（字典表：跑步、游泳这些选项都存在这里）
IF OBJECT_ID('sport_type', 'U') IS NULL
CREATE TABLE sport_type
(
    type_id         INT IDENTITY(1,1) NOT NULL,     -- 类型编号
    type_name       NVARCHAR(30)  NOT NULL,         -- 运动名称
    unit            NVARCHAR(10)  NOT NULL,         -- 单位：公里 / 个 / 分钟 / 组
    calorie_per_min DECIMAL(6,2)  NOT NULL,         -- 每分钟大约消耗多少千卡
    CONSTRAINT pk_sport_type PRIMARY KEY (type_id), -- 主键
    CONSTRAINT uq_type_name UNIQUE (type_name),     -- 运动名称不能重复
    CONSTRAINT ck_type_calorie CHECK (calorie_per_min > 0)  -- 每分钟消耗必须是正数
);
GO

-- 3、运动计划表
IF OBJECT_ID('sport_plan', 'U') IS NULL 
CREATE TABLE sport_plan
(
    plan_id      INT IDENTITY(1,1) NOT NULL,      -- 计划编号
    user_id      INT           NOT NULL,          -- 属于哪个用户
    plan_name    NVARCHAR(50)  NOT NULL,           -- 计划名称
    type_id      INT           NULL,              -- 针对哪种运动，NULL 表示不限
    target_times INT           NOT NULL,          -- 目标打卡次数
    start_date   DATE          NOT NULL,          -- 开始日期
    end_date     DATE          NOT NULL,          -- 结束日期
    status       NVARCHAR(10)  NOT NULL DEFAULT '进行中',  -- 进行中 / 已完成 / 已放弃   
    remark       NVARCHAR(200) NULL,              -- 备注
    CONSTRAINT pk_sport_plan PRIMARY KEY (plan_id),                   -- 主键
    CONSTRAINT fk_plan_user FOREIGN KEY (user_id) REFERENCES user_info(user_id),
    CONSTRAINT fk_plan_type FOREIGN KEY (type_id) REFERENCES sport_type(type_id),
    CONSTRAINT ck_plan_target CHECK (target_times >= 1),              -- 目标次数至少 1 次
    CONSTRAINT ck_plan_date CHECK (end_date >= start_date),           -- 结束日期不能早于开始日期
    CONSTRAINT ck_plan_status CHECK (status IN ('进行中','已完成','已放弃'))
);
GO

-- 4、打卡记录表（最核心的一张表）
IF OBJECT_ID('sport_record', 'U') IS NULL
CREATE TABLE sport_record
(
    record_id    INT IDENTITY(1,1) NOT NULL,      -- 记录编号
    user_id      INT           NOT NULL,          -- 谁打的卡
    type_id      INT           NOT NULL,          -- 做的什么运动
    plan_id      INT           NULL,              -- 属于哪个计划，NULL 表示不关联
    duration_min DECIMAL(6,1)  NOT NULL,          -- 运动时长（分钟）
    amount       DECIMAL(8,1)  NULL,              -- 数量：公里数 / 个数 / 组数
    calorie      DECIMAL(8,1)  NOT NULL,          -- 消耗热量（千卡），由 Java 算出后存进来
    record_time  DATETIME      NOT NULL DEFAULT GETDATE(),  -- 打卡时间
    remark       NVARCHAR(200) NULL,              -- 备注
    CONSTRAINT pk_sport_record PRIMARY KEY (record_id),               -- 主键
    CONSTRAINT fk_record_user FOREIGN KEY (user_id) REFERENCES user_info(user_id),
    CONSTRAINT fk_record_type FOREIGN KEY (type_id) REFERENCES sport_type(type_id),
    CONSTRAINT fk_record_plan FOREIGN KEY (plan_id) REFERENCES sport_plan(plan_id),
    CONSTRAINT ck_record_duration CHECK (duration_min > 0 AND duration_min <= 1440),
    CONSTRAINT ck_record_calorie CHECK (calorie >= 0)   -- 热量不能是负数
);
GO

-- 5、体重记录表 
IF OBJECT_ID('weight_log', 'U') IS NULL
CREATE TABLE weight_log
(
    log_id   INT IDENTITY(1,1) NOT NULL,     -- 记录编号
    user_id  INT          NOT NULL,          -- 属于哪个用户
    weight   DECIMAL(5,1) NOT NULL,          -- 体重
    log_date DATE         NOT NULL,          -- 记录日期
    remark   NVARCHAR(100) NULL,             -- 备注
    CONSTRAINT pk_weight_log PRIMARY KEY (log_id),                    -- 主键
    CONSTRAINT fk_weight_user FOREIGN KEY (user_id) REFERENCES user_info(user_id),
    CONSTRAINT ck_weight_value CHECK (weight >= 20 AND weight <= 300)
);
GO

/*
   6、体重修改日志表（触发器写历史用的）
*/
IF OBJECT_ID('weight_change_log', 'U') IS NULL
CREATE TABLE weight_change_log
(
    log_id      INT IDENTITY(1,1) NOT NULL,  -- 日志编号，自动增加
    user_id     INT           NOT NULL,      -- 被改的是哪个用户（只存编号，不建外键）
    old_weight  DECIMAL(5,1)  NULL,          -- 修改前的体重，原来没填就是 NULL
    new_weight  DECIMAL(5,1)  NULL,          -- 修改后的体重
    change_time DATETIME      NOT NULL DEFAULT GETDATE(),  -- 什么时候改的，默认当前时间
    CONSTRAINT pk_weight_change_log PRIMARY KEY (log_id)
);
GO

/* ==========================================================
   三、索引
   ========================================================== */

-- 索引 1：打卡记录按“用户 + 时间”查
--【Java 对应】3_数据库操作/SportRecordDao.java
--   ① findByUser（92 行）： 打卡记录页
--   ② findRecent（122 行）： 首页最近记录
--   ③ sumLast7Days（157 行）、findRecordDates（199 行）：同样按 user_id + 时间范围筛
IF NOT EXISTS (SELECT * FROM sys.indexes WHERE name = 'ix_record_user_time')
    CREATE INDEX ix_record_user_time ON sport_record(user_id, record_time DESC);--先筛选出该用户所有打卡记录，时间**倒序**（新的打卡排在前面）
GO

-- 索引 2：打卡记录按“运动类型”关联
--【Java 对应】
--   ① SportRecordDao.findByUser（92 行）/ findRecent（122 行）：
--      INNER JOIN sport_type st ON st.type_id = r.type_id（界面上要显示运动名称）
--   ② 下面的存储过程 sp_type_stat 里同一条 JOIN。
IF NOT EXISTS (SELECT * FROM sys.indexes WHERE name = 'ix_record_type')
    CREATE INDEX ix_record_type ON sport_record(type_id);--外键不会自动建索引。大量打卡数据时，按`type_id`筛选、关联查询会受益。
GO

-- 索引 3：体重记录按“用户 + 日期”查
--【Java 对应】3_数据库操作/WeightLogDao.java
--   ① findRecent（36~64 行，SQL 在 43 行）（统计页体重列表）
--   ② findFirstWeight（98~118 行，SQL 在 104 行）（取最早体重，算减重进度）
IF NOT EXISTS (SELECT * FROM sys.indexes WHERE name = 'ix_weight_user_date')
    CREATE INDEX ix_weight_user_date ON weight_log(user_id, log_date DESC);--先过滤用户，索引内日期预先排好倒序
GO

/* ==========================================================
   四、视图
   ========================================================== */

-- 视图 1：每个用户每个月的打卡汇总
--【Java 对应】3_数据库操作/SportRecordDao.sumByMonth（163~188 行）
-- 4_业务逻辑/ReportService.month（32 行）
-- DashboardPanel（114 行，首页本月次数与消耗）和 ReportPanel（155 行，统计页月度汇总）。
IF OBJECT_ID('v_month_stat', 'V') IS NULL   
EXEC('                             
CREATE VIEW v_month_stat AS
SELECT user_id,
       YEAR(record_time)  AS stat_year,
       MONTH(record_time) AS stat_month,
       COUNT(*)           AS times,
       SUM(duration_min)  AS total_minutes,
       SUM(calorie)       AS total_calorie
FROM sport_record
GROUP BY user_id, YEAR(record_time), MONTH(record_time)
');
GO

-- 视图 2：每个计划的完成进度（目标次数 vs 已完成次数）
--【Java 对应】3_数据库操作/SportPlanDao.java，三处都在用：
--   ① findByUser（188~227 行，重点是 198 行）：→ 计划页表格的“已完成次数”done_times
--   ② autoFinishIfDone（121~139 行，128 行）：判断达标，调用方：4_业务逻辑/RecordService 130 行（打完卡自动结算）
--   ③ settleOneUser（148 行起，158、170 行）； 调用方：4_业务逻辑/PlanService 95 行（打开页面后自动更新）
-- 左链接

IF OBJECT_ID('v_plan_progress', 'V') IS NULL
EXEC('
CREATE VIEW v_plan_progress AS
SELECT p.plan_id,
       p.user_id,
       p.plan_name,
       p.target_times,
       p.start_date,
       p.end_date,
       p.status,
       ISNULL(x.done_times, 0) AS done_times
FROM sport_plan p
OUTER APPLY (
    SELECT COUNT(*) AS done_times
    FROM sport_record r
    WHERE r.plan_id = p.plan_id
) x
');
GO

/* ==========================================================
   五、存储过程
   某个用户某个月，每种运动各做了几次、多少分钟、多少热量。
   ========================================================== */
   --【Java 对应】4_业务逻辑/ReportService.typeStat（62~93 行），这是全项目唯一一处“调存储过程”：
   --   界面入口：5_界面/ReportPanel 162 行调用
IF OBJECT_ID('sp_type_stat', 'P') IS NULL
EXEC('
CREATE PROCEDURE sp_type_stat
    @user_id INT,
    @year    INT,
    @month   INT
AS
BEGIN
    SET NOCOUNT ON;
    SELECT st.type_name,
           COUNT(*)            AS times,
           SUM(r.duration_min) AS total_minutes,
           SUM(r.calorie)      AS total_calorie
    FROM sport_record r
    INNER JOIN sport_type st ON st.type_id = r.type_id
    WHERE r.user_id = @user_id
      AND YEAR(r.record_time) = @year
      AND MONTH(r.record_time) = @month
    GROUP BY st.type_name
    ORDER BY total_calorie DESC;
END
');
GO

/* ==========================================================
   六、触发器
   ========================================================== */

--【Java 对应】只要执行到 UPDATE user_info 就触发，两处会触发它：
--   ① 3_数据库操作/UserDao.updateProfile（63~84 行）：68~69 行的 SET 里带 weight，
--      个人中心点“保存资料”改了体重就会写一条日志（改昵称/身高/密码不写）
--   ② 3_数据库操作/UserDao.updateWeight（105 行起）：110 行 
--      由新增体重记录触发同步用户表当前体重，也会写一条日志
--AFTER UPDATE，在修改后触发
IF OBJECT_ID('trg_user_info_weight_log', 'TR') IS NULL
EXEC('
CREATE TRIGGER trg_user_info_weight_log
ON user_info
AFTER UPDATE
AS
BEGIN
    SET NOCOUNT ON;

    IF UPDATE(weight)
    BEGIN
        INSERT INTO weight_change_log (user_id, old_weight, new_weight, change_time)   
        SELECT i.user_id,
               d.weight,          -- 旧体重
               i.weight,          -- 新体重
               GETDATE()
        FROM inserted i
        INNER JOIN deleted d ON d.user_id = i.user_id       --内连接
        WHERE ISNULL(i.weight, -1) <> ISNULL(d.weight, -1);  -- 如果这个字段是 NULL，就把它当成 -1，真没变就不写，NULL 也能正确比较
    END
END
');
GO

PRINT '建库建表完成';
GO
