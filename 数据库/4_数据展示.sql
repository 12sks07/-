USE SportCheckinDB;
GO

-- ① 几个用户，各自体重目标
SELECT user_id, username, nickname, gender, height, weight, target_weight
FROM user_info
ORDER BY user_id;

-- ② 每个人分别有几条计划、打卡、体重记录
SELECT u.user_id, u.username,
       (SELECT COUNT(*) FROM sport_plan   p WHERE p.user_id = u.user_id) AS 计划数,
       (SELECT COUNT(*) FROM sport_record r WHERE r.user_id = u.user_id) AS 打卡数,
       (SELECT COUNT(*) FROM weight_log   l WHERE l.user_id = u.user_id) AS 体重记录数
FROM user_info u
ORDER BY u.user_id;

-- ③ 计划进度：done_times / target_times
SELECT user_id, plan_name, target_times, done_times, status
FROM v_plan_progress
ORDER BY user_id, plan_id;

-- ④ 月度统计：每人每月打卡次数、总时长、总热量
SELECT user_id, stat_year, stat_month, times, total_minutes, total_calorie
FROM v_month_stat
ORDER BY user_id, stat_year, stat_month;

GO