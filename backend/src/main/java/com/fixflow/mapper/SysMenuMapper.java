package com.fixflow.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fixflow.entity.SysMenu;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface SysMenuMapper extends BaseMapper<SysMenu> {
    @Select("<script>select distinct m.* from sys_menu m join sys_role_menu rm on rm.menu_id = m.id " +
            "where m.status = 1 and rm.role_id in " +
            "<foreach collection='roleIds' item='id' open='(' separator=',' close=')'>#{id}</foreach>" +
            " order by m.sort, m.id</script>")
    List<SysMenu> selectByRoleIds(@Param("roleIds") List<Long> roleIds);
}
