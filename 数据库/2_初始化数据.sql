USE SportCheckinDB;
GO

/* ----------------------------------------------------------
   1、演示账号：
   账号 demo，密码 123456
   数据库里存的是密码的加密结果（SHA-256），不是明文。
   下面这个 64 位字符串就是 "123456" 经过加密算出来的。
   ---------------------------------------------------------- */
IF NOT EXISTS (SELECT * FROM user_info WHERE username = 'demo')
BEGIN
    INSERT INTO user_info (username, password, nickname, gender, height, weight, target_weight, phone)
    VALUES ('demo',
            '8cbeb7bf18d3794e2ecd9b02ebbf82917948d8d002f9e309d222e24db0e6bdb3',
            '小帅', '男', 175.0, 72.5, 65.0, '13800000000');
END
GO

-- 2、运动类型（字典表，必须预先放好这 8 条）
IF NOT EXISTS (SELECT * FROM sport_type)--EXISTS子查询，找到是true,否则是false
BEGIN
    INSERT INTO sport_type (type_name, unit, calorie_per_min) VALUES
    ('跑步',     '公里', 9.50),
    ('快走',     '公里', 4.20),
    ('骑行',     '公里', 8.00),
    ('跳绳',     '个',   11.00),
    ('游泳',     '分钟', 9.00),
    ('瑜伽',     '分钟', 3.50),
    ('力量训练', '组',   6.00),
    ('篮球',     '分钟', 7.50);
END
GO

-- 下面这几段都要用到用户编号，所以先查出来存到变量里
DECLARE @uid INT;--声明
SELECT @uid = user_id FROM user_info WHERE username = 'demo';

-- 3、两个运动计划
IF NOT EXISTS (SELECT * FROM sport_plan WHERE user_id = @uid)
BEGIN
    INSERT INTO sport_plan (user_id, plan_name, type_id, target_times, start_date, end_date, status, remark)
    VALUES (@uid, '十一月减脂计划', NULL, 12,
            DATEADD(day, -15, CAST(GETDATE() AS DATE)),
            --GETDATE()                -- 获取数据库当前时间（带时分秒）
            --CAST(GETDATE() AS DATE) -- 转成纯日期，扔掉小时分钟，比如 2026-11-14，CAST是转换函数，DATE是日期类型
            --DATEADD(day, -15, 日期) -- 往前推 15 天
            --DATEADD(day, 15, 日期)  -- 往后推 15 天
            DATEADD(day, 15, CAST(GETDATE() AS DATE)),
            '进行中', '每周至少运动 3 次，什么运动都算');

    INSERT INTO sport_plan (user_id, plan_name, type_id, target_times, start_date, end_date, status, remark)
    VALUES (@uid, '核心力量提升', 7, 8,
            DATEADD(day, -10, CAST(GETDATE() AS DATE)),
            DATEADD(day, 20, CAST(GETDATE() AS DATE)),
            '进行中', '主要练力量训练，每次 30 分钟以上');
END
GO

/* ----------------------------------------------------------
   4、打卡记录（10 条）
   时间用 DATEADD(day, -n, GETDATE()) 生成，
   这样不管什么时候执行，数据都落在“最近半个月”，
   今日 / 近 7 天 / 本月 的统计都有数据可看。

   热量的算法和 Java 里一模一样：
   每分钟参考消耗 × 时长 × (72.5 ÷ 65)，保留 1 位小数。
   所以随便挑一条都能手算验证，不会出现“库里数字和界面算的不一样”。
   ---------------------------------------------------------- */
DECLARE @uid2 INT, @plan1 INT, @plan2 INT;
SELECT @uid2 = user_id FROM user_info WHERE username = 'demo';

-- plan_id 是自增的，数字不固定：现在是 1、2，但如果以后删了计划重插，
-- 或者整个库重建过，就可能变成 5、6。写死 1、2 会把打卡挂到错计划上，
-- 而且不报错，只是计划进度悄悄变成 0。所以按计划名把 id 查出来。
SELECT @plan1 = plan_id FROM sport_plan WHERE user_id = @uid2 AND plan_name = '十一月减脂计划';
SELECT @plan2 = plan_id FROM sport_plan WHERE user_id = @uid2 AND plan_name = '核心力量提升';

IF NOT EXISTS (SELECT * FROM sport_record WHERE user_id = @uid2)
BEGIN
    INSERT INTO sport_record (user_id, type_id, plan_id, duration_min, amount, calorie, record_time, remark) VALUES
    (@uid2, 1, @plan1, 40.0, 6.0,  423.8, DATEADD(hour, -2, GETDATE()),  '晨跑，状态不错'),
    (@uid2, 7, @plan2, 35.0, 6.0,  234.2, DATEADD(day, -1, GETDATE()),   '力量训练，练了背'),
    (@uid2, 2, @plan1, 50.0, 4.5,  234.2, DATEADD(day, -2, GETDATE()),   '快走，绕操场'),
    (@uid2, 4, @plan1, 15.0, 300.0, 184.0, DATEADD(day, -3, GETDATE()),  '跳绳 300 个'),
    (@uid2, 1, @plan1, 30.0, 4.5,  317.9, DATEADD(day, -4, GETDATE()),   '傍晚慢跑'),
    (@uid2, 5, @plan1, 45.0, NULL, 451.7, DATEADD(day, -5, GETDATE()),   '游泳，蛙泳'),
    (@uid2, 3, @plan1, 60.0, 15.0, 535.4, DATEADD(day, -6, GETDATE()),   '骑行去海边'),
    (@uid2, 6, @plan1, 50.0, NULL, 195.2, DATEADD(day, -8, GETDATE()),   '瑜伽拉伸'),
    (@uid2, 7, @plan2, 40.0, 7.0,  267.7, DATEADD(day, -10, GETDATE()),  '力量训练，练腿'),
    (@uid2, 1, @plan1, 35.0, 5.0,  370.9, DATEADD(day, -12, GETDATE()),  '周末长跑');
END
GO

-- 5、体重记录（6 条，从 74.6 慢慢降到 72.5）
DECLARE @uid3 INT;
SELECT @uid3 = user_id FROM user_info WHERE username = 'demo';

IF NOT EXISTS (SELECT * FROM weight_log WHERE user_id = @uid3)
BEGIN
    INSERT INTO weight_log (user_id, weight, log_date, remark) VALUES
    (@uid3, 74.6, DATEADD(day, -30, CAST(GETDATE() AS DATE)), '开始记录'),
    (@uid3, 74.2, DATEADD(day, -24, CAST(GETDATE() AS DATE)), NULL),
    (@uid3, 73.8, DATEADD(day, -18, CAST(GETDATE() AS DATE)), NULL),
    (@uid3, 73.4, DATEADD(day, -12, CAST(GETDATE() AS DATE)), NULL),
    (@uid3, 73.0, DATEADD(day, -6,  CAST(GETDATE() AS DATE)), NULL),
    (@uid3, 72.5, CAST(GETDATE() AS DATE),                    '这个月保持得不错');
END
GO

PRINT '初始化数据完成';
GO
