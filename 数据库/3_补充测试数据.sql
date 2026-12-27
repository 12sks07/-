/* ==========================================================
   个人运动打卡系统 —— 补充测试数据脚本
   三个人的定位不一样，答辩时好讲“不同使用阶段”：
     李华  lihua    —— 刚注册的新用户，计划刚开始，只打了 3 次卡
     张伟  zhangwei —— 坚持两个月的老用户，已完成 / 已放弃 / 进行中 三种计划齐全
     王芳  wangfang —— 目标定得高但没坚持住，演示“进度落后”
   ========================================================== */

USE SportCheckinDB;
GO

/* ----------------------------------------------------------
   1、加 3 个用户
   user_id 是自增，所以不写 id，让数据库自己分配。
   注意：自增值不连续很正常（插入失败、重复执行都会消耗号），
        所以可能会是 7、8、9 而不是 2、3、4，不影响功能。
   username 上有唯一索引，所以先判断有没有同名用户。
   gender 受检查约束限制，只能填 男 / 女 / 保密。
   ---------------------------------------------------------- */

IF NOT EXISTS (SELECT * FROM user_info WHERE username = 'lihua')
BEGIN
    INSERT INTO user_info (username, password, nickname, gender, height, weight, target_weight, phone, reg_time)
    VALUES ('lihua',
            '8cbeb7bf18d3794e2ecd9b02ebbf82917948d8d002f9e309d222e24db0e6bdb3',
            '李华', '女', 165.0, 55.0, 50.0, '13800000002',
            DATEADD(day, -9, GETDATE()));
END
GO

IF NOT EXISTS (SELECT * FROM user_info WHERE username = 'zhangwei')
BEGIN
    INSERT INTO user_info (username, password, nickname, gender, height, weight, target_weight, phone, reg_time)
    VALUES ('zhangwei',
            '8cbeb7bf18d3794e2ecd9b02ebbf82917948d8d002f9e309d222e24db0e6bdb3',
            '张伟', '男', 180.0, 85.0, 78.0, '13800000003',
            DATEADD(day, -55, GETDATE()));
END
GO

IF NOT EXISTS (SELECT * FROM user_info WHERE username = 'wangfang')
BEGIN
    INSERT INTO user_info (username, password, nickname, gender, height, weight, target_weight, phone, reg_time)
    VALUES ('wangfang',
            '8cbeb7bf18d3794e2ecd9b02ebbf82917948d8d002f9e309d222e24db0e6bdb3',
            '王芳', '女', 168.0, 62.0, 58.0, '13800000004',
            DATEADD(day, -20, GETDATE()));
END
GO

/* ----------------------------------------------------------
   2、李华的计划（两套，都进行中）
   日期都用 DATEADD 生成，不管哪天执行，都落在“最近”这个区间。
   ---------------------------------------------------------- */
DECLARE @uid INT;
SELECT @uid = user_id FROM user_info WHERE username = 'lihua';

IF NOT EXISTS (SELECT * FROM sport_plan WHERE user_id = @uid)
BEGIN
    -- 第一套：不限运动类型（type_id 填 NULL），一个月凑够 10 次
    INSERT INTO sport_plan (user_id, plan_name, type_id, target_times, start_date, end_date, status, remark)
    VALUES (@uid, '入门减脂计划', NULL, 10,
            DATEADD(day, -9, CAST(GETDATE() AS DATE)),
            DATEADD(day, 21, CAST(GETDATE() AS DATE)),
            '进行中', '先从每天动一动开始，什么运动都算');

    -- 第二套：只认快走（type_id = 2），目标 15 次
    INSERT INTO sport_plan (user_id, plan_name, type_id, target_times, start_date, end_date, status, remark)
    VALUES (@uid, '每天快走', 2, 15,
            DATEADD(day, -9, CAST(GETDATE() AS DATE)),
            DATEADD(day, 21, CAST(GETDATE() AS DATE)),
            '进行中', '饭后快走 40 分钟');
END
GO

/* ----------------------------------------------------------
   3、李华的打卡 + 体重
   打卡要挂 plan_id：v_plan_progress 就是靠 plan_id 数 done_times 的，
   不挂 plan_id，计划进度永远是 0。
   计划 id 是自增的、数字不固定，所以这里按 plan_name 反查。
   热量按公式现算：每分钟消耗 × 时长 × (55 ÷ 65)，保留 1 位小数。
   ---------------------------------------------------------- */
DECLARE @uid INT, @w DECIMAL(5,1), @p1 INT, @p2 INT;

SELECT @uid = user_id FROM user_info WHERE username = 'lihua';
SELECT @w   = weight   FROM user_info WHERE user_id = @uid;
SELECT @p1  = plan_id  FROM sport_plan WHERE user_id = @uid AND plan_name = '入门减脂计划';
SELECT @p2  = plan_id  FROM sport_plan WHERE user_id = @uid AND plan_name = '每天快走';

IF @uid IS NOT NULL AND NOT EXISTS (SELECT * FROM sport_record WHERE user_id = @uid)
BEGIN
    INSERT INTO sport_record (user_id, type_id, plan_id, duration_min, amount, calorie, record_time, remark) VALUES
    (@uid, 2, @p2, 40, 3.2,  ROUND(4.2 * 40 * (@w / 65.0), 1), DATEADD(day, -6, GETDATE()), '早上快走，绕操场两圈'),
    (@uid, 6, @p1, 40, NULL, ROUND(3.5 * 40 * (@w / 65.0), 1), DATEADD(day, -4, GETDATE()), '跟着视频做瑜伽'),
    (@uid, 2, @p2, 45, 3.6,  ROUND(4.2 * 45 * (@w / 65.0), 1), DATEADD(day, -1, GETDATE()), '快走 45 分钟，今天风大');
END

IF @uid IS NOT NULL AND NOT EXISTS (SELECT * FROM weight_log WHERE user_id = @uid)
BEGIN
    INSERT INTO weight_log (user_id, weight, log_date, remark) VALUES
    (@uid, 55.8, DATEADD(day, -9, CAST(GETDATE() AS DATE)), '注册时体重'),
    (@uid, 55.4, DATEADD(day, -5, CAST(GETDATE() AS DATE)), NULL),
    (@uid, 55.0, DATEADD(day, -1, CAST(GETDATE() AS DATE)), '比上周轻了 0.4');
END
GO

/* ----------------------------------------------------------
   4、张伟的计划（三种状态齐全，这段数据最值钱）
   已完成：日期已经过去，目标达成
   已放弃：日期过去但没做完
         注意 status 只能填 进行中 / 已完成 / 已放弃，
         ck_plan_status 检查约束会拦住别的写法，没有“已过期”这个词
   进行中：区间覆盖今天
   ---------------------------------------------------------- */
DECLARE @uid INT;
SELECT @uid = user_id FROM user_info WHERE username = 'zhangwei';

IF NOT EXISTS (SELECT * FROM sport_plan WHERE user_id = @uid)
BEGIN
    INSERT INTO sport_plan (user_id, plan_name, type_id, target_times, start_date, end_date, status, remark)
    VALUES (@uid, '九月减脂冲刺', NULL, 20,
            DATEADD(day, -55, CAST(GETDATE() AS DATE)),
            DATEADD(day, -25, CAST(GETDATE() AS DATE)),
            '已完成', '二十次目标全部完成，减了 3 公斤');

    INSERT INTO sport_plan (user_id, plan_name, type_id, target_times, start_date, end_date, status, remark)
    VALUES (@uid, '十月骑行计划', 3, 8,
            DATEADD(day, -44, CAST(GETDATE() AS DATE)),
            DATEADD(day, -14, CAST(GETDATE() AS DATE)),
            '已放弃', '只骑了 2 次，天冷就没坚持');

    INSERT INTO sport_plan (user_id, plan_name, type_id, target_times, start_date, end_date, status, remark)
    VALUES (@uid, '十一月增肌', 7, 10,
            DATEADD(day, -13, CAST(GETDATE() AS DATE)),
            DATEADD(day, 16, CAST(GETDATE() AS DATE)),
            '进行中', '一周三次力量训练，每次 40 分钟');
END
GO

/* ----------------------------------------------------------
   5、张伟的打卡 + 体重
   先插 8 条，紧接着再补 17 条（让“九月减脂冲刺”真的打满 20 次），
   一共 25 条打卡横跨三个月，正好能演示 v_month_stat 的月度对比。
   热量按公式现算：每分钟消耗 × 时长 × (85 ÷ 65)。
   ---------------------------------------------------------- */
DECLARE @uid INT, @w DECIMAL(5,1), @p1 INT, @p2 INT, @p3 INT;

SELECT @uid = user_id FROM user_info WHERE username = 'zhangwei';
SELECT @w   = weight   FROM user_info WHERE user_id = @uid;
SELECT @p1  = plan_id  FROM sport_plan WHERE user_id = @uid AND plan_name = '九月减脂冲刺';
SELECT @p2  = plan_id  FROM sport_plan WHERE user_id = @uid AND plan_name = '十月骑行计划';
SELECT @p3  = plan_id  FROM sport_plan WHERE user_id = @uid AND plan_name = '十一月增肌';

IF @uid IS NOT NULL AND NOT EXISTS (SELECT * FROM sport_record WHERE user_id = @uid)
BEGIN
    INSERT INTO sport_record (user_id, type_id, plan_id, duration_min, amount, calorie, record_time, remark) VALUES
    -- 三个月前，都属于“九月减脂冲刺”
    (@uid, 1, @p1, 30, 5.0,  ROUND(9.5 * 30 * (@w / 65.0), 1), DATEADD(day, -53, GETDATE()), '刚起步，跑 5 公里'),
    (@uid, 5, @p1, 40, NULL, ROUND(9.0 * 40 * (@w / 65.0), 1), DATEADD(day, -49, GETDATE()), '游泳，自由泳为主'),
    (@uid, 8, @p1, 50, NULL, ROUND(7.5 * 50 * (@w / 65.0), 1), DATEADD(day, -45, GETDATE()), '和朋友打半场'),
    -- 一个多月前，属于“十月骑行计划”（只完成 2 次）
    (@uid, 3, @p2, 60, 15.0, ROUND(8.0 * 60 * (@w / 65.0), 1), DATEADD(day, -41, GETDATE()), '沿海骑行 15 公里'),
    (@uid, 3, @p2, 45, 11.0, ROUND(8.0 * 45 * (@w / 65.0), 1), DATEADD(day, -26, GETDATE()), '来回骑了两趟'),
    -- 最近两周，属于“十一月增肌”
    (@uid, 7, @p3, 40, 6.0,  ROUND(6.0 * 40 * (@w / 65.0), 1), DATEADD(day, -12, GETDATE()), '练胸和背'),
    (@uid, 7, @p3, 35, 5.0,  ROUND(6.0 * 35 * (@w / 65.0), 1), DATEADD(day, -8, GETDATE()),  '练腿，强度加大'),
    (@uid, 7, @p3, 45, 7.0,  ROUND(6.0 * 45 * (@w / 65.0), 1), DATEADD(day, -3, GETDATE()),  '练肩，加了哑铃');
END

/* ----------------------------------------------------------
   “九月减脂冲刺”目标是 20 次，上面只打了 3 次。
   它的状态写的是“已完成”，按数据库的逻辑就必须真的打满，
   所以这里补齐剩下 17 次，让 done_times = target_times = 20。
   判断条件是“这个计划下的记录不足 20 条才补”，重跑脚本不会插重复。
   ---------------------------------------------------------- */
IF @uid IS NOT NULL AND (SELECT COUNT(*) FROM sport_record WHERE plan_id = @p1) < 20
BEGIN
    INSERT INTO sport_record (user_id, type_id, plan_id, duration_min, amount, calorie, record_time, remark) VALUES
    (@uid, 1, @p1, 30, 5.0,   ROUND(9.5 * 30 * (@w / 65.0), 1), DATEADD(day, -54, GETDATE()), '补录：第一次跑就跑了 5 公里'),
    (@uid, 2, @p1, 45, 4.0,   ROUND(4.2 * 45 * (@w / 65.0), 1), DATEADD(day, -52, GETDATE()), '补录：腿酸，改成快走'),
    (@uid, 3, @p1, 50, 12.0,  ROUND(8.0 * 50 * (@w / 65.0), 1), DATEADD(day, -50, GETDATE()), '补录：骑车去郊区'),
    (@uid, 4, @p1, 20, 400.0, ROUND(11.0 * 20 * (@w / 65.0), 1), DATEADD(day, -48, GETDATE()), '补录：跳绳 400 个'),
    (@uid, 1, @p1, 35, 5.5,   ROUND(9.5 * 35 * (@w / 65.0), 1), DATEADD(day, -47, GETDATE()), '补录：夜跑，配速 6 分'),
    (@uid, 5, @p1, 40, NULL,  ROUND(9.0 * 40 * (@w / 65.0), 1), DATEADD(day, -44, GETDATE()), '补录：游泳，蛙泳为主'),
    (@uid, 8, @p1, 45, NULL,  ROUND(7.5 * 45 * (@w / 65.0), 1), DATEADD(day, -41, GETDATE()), '补录：打半场，赢了'),
    (@uid, 6, @p1, 40, NULL,  ROUND(3.5 * 40 * (@w / 65.0), 1), DATEADD(day, -40, GETDATE()), '补录：练完拉伸'),
    (@uid, 1, @p1, 30, 5.0,   ROUND(9.5 * 30 * (@w / 65.0), 1), DATEADD(day, -39, GETDATE()), '补录：状态一般，慢跑'),
    (@uid, 3, @p1, 60, 15.0,  ROUND(8.0 * 60 * (@w / 65.0), 1), DATEADD(day, -38, GETDATE()), '补录：骑行 15 公里'),
    (@uid, 2, @p1, 50, 4.5,   ROUND(4.2 * 50 * (@w / 65.0), 1), DATEADD(day, -35, GETDATE()), '补录：快走，绕湖一圈'),
    (@uid, 4, @p1, 25, 500.0, ROUND(11.0 * 25 * (@w / 65.0), 1), DATEADD(day, -33, GETDATE()), '补录：跳绳 500 个'),
    (@uid, 5, @p1, 45, NULL,  ROUND(9.0 * 45 * (@w / 65.0), 1), DATEADD(day, -30, GETDATE()), '补录：游了 45 分钟'),
    (@uid, 1, @p1, 40, 6.0,   ROUND(9.5 * 40 * (@w / 65.0), 1), DATEADD(day, -29, GETDATE()), '补录：跑满 6 公里'),
    (@uid, 8, @p1, 50, NULL,  ROUND(7.5 * 50 * (@w / 65.0), 1), DATEADD(day, -28, GETDATE()), '补录：篮球全场'),
    (@uid, 2, @p1, 45, 4.0,   ROUND(4.2 * 45 * (@w / 65.0), 1), DATEADD(day, -26, GETDATE()), '补录：快走恢复'),
    (@uid, 1, @p1, 25, 4.0,   ROUND(9.5 * 25 * (@w / 65.0), 1), DATEADD(day, -25, GETDATE()), '补录：最后一次，凑满 20 次');
END

IF @uid IS NOT NULL AND NOT EXISTS (SELECT * FROM weight_log WHERE user_id = @uid)
BEGIN
    INSERT INTO weight_log (user_id, weight, log_date, remark) VALUES
    (@uid, 88.0, DATEADD(day, -55, CAST(GETDATE() AS DATE)), '开始记录，起点 88'),
    (@uid, 87.2, DATEADD(day, -48, CAST(GETDATE() AS DATE)), NULL),
    (@uid, 86.4, DATEADD(day, -37, CAST(GETDATE() AS DATE)), NULL),
    (@uid, 85.8, DATEADD(day, -20, CAST(GETDATE() AS DATE)), NULL),
    (@uid, 85.0, DATEADD(day, -2,  CAST(GETDATE() AS DATE)), '两个月减了 3 公斤');
END
GO

/* ----------------------------------------------------------
   6、王芳的计划（一条进行中、一条已放弃）
   ---------------------------------------------------------- */
DECLARE @uid INT;
SELECT @uid = user_id FROM user_info WHERE username = 'wangfang';

IF NOT EXISTS (SELECT * FROM sport_plan WHERE user_id = @uid)
BEGIN
    INSERT INTO sport_plan (user_id, plan_name, type_id, target_times, start_date, end_date, status, remark)
    VALUES (@uid, '十一月跑步计划', 1, 12,
            DATEADD(day, -13, CAST(GETDATE() AS DATE)),
            DATEADD(day, 16, CAST(GETDATE() AS DATE)),
            '进行中', '瘦下来就买新鞋');

    INSERT INTO sport_plan (user_id, plan_name, type_id, target_times, start_date, end_date, status, remark)
    VALUES (@uid, '十月瑜伽放松', 6, 10,
            DATEADD(day, -20, CAST(GETDATE() AS DATE)),
            DATEADD(day, -4,  CAST(GETDATE() AS DATE)),
            '已放弃', '只做了 2 次就没有然后了');
END
GO

/* ----------------------------------------------------------
   7、王芳的打卡 + 体重
   目标 12 次的跑步计划才完成 1 次，进度条很难看 ——
   正好拿来演示“计划进度落后、该催一催了”。
   热量按公式现算：每分钟消耗 × 时长 × (62 ÷ 65)。
   ---------------------------------------------------------- */
DECLARE @uid INT, @w DECIMAL(5,1), @p1 INT, @p2 INT;

SELECT @uid = user_id FROM user_info WHERE username = 'wangfang';
SELECT @w   = weight   FROM user_info WHERE user_id = @uid;
SELECT @p1  = plan_id  FROM sport_plan WHERE user_id = @uid AND plan_name = '十一月跑步计划';
SELECT @p2  = plan_id  FROM sport_plan WHERE user_id = @uid AND plan_name = '十月瑜伽放松';

IF @uid IS NOT NULL AND NOT EXISTS (SELECT * FROM sport_record WHERE user_id = @uid)
BEGIN
    INSERT INTO sport_record (user_id, type_id, plan_id, duration_min, amount, calorie, record_time, remark) VALUES
    (@uid, 6, @p2, 30, NULL, ROUND(3.5 * 30 * (@w / 65.0), 1), DATEADD(day, -17, GETDATE()), '睡前拉伸'),
    (@uid, 6, @p2, 35, NULL, ROUND(3.5 * 35 * (@w / 65.0), 1), DATEADD(day, -12, GETDATE()), '跟着视频练'),
    (@uid, 1, @p1, 25, 4.0,  ROUND(9.5 * 25 * (@w / 65.0), 1), DATEADD(day, -2,  GETDATE()), '第一次跑，喘得厉害');
END

IF @uid IS NOT NULL AND NOT EXISTS (SELECT * FROM weight_log WHERE user_id = @uid)
BEGIN
    INSERT INTO weight_log (user_id, weight, log_date, remark) VALUES
    (@uid, 62.6, DATEADD(day, -20, CAST(GETDATE() AS DATE)), '注册时体重'),
    (@uid, 62.4, DATEADD(day, -13, CAST(GETDATE() AS DATE)), NULL),
    (@uid, 62.0, DATEADD(day, -1,  CAST(GETDATE() AS DATE)), '动力不太足');
END
GO


PRINT '补充测试数据完成';
GO

