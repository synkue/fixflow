-- 修正 V2 种子数据中 tech3 技师档案的技能等级与服务区域列错位
UPDATE dsp_technician_profile
SET skill_level = 'JUNIOR',
    service_areas = '静安区,黄浦区',
    updated_at = now()
WHERE service_areas = 'JUNIOR'
  AND skill_level = '静安区,黄浦区';
