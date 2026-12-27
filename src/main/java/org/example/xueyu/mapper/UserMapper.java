package org.example.xueyu.mapper;

import org.example.xueyu.model.entity.User;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface UserMapper extends BaseMapper<User> {

    /**
     * 根据学号/工号查询用户
     */
    @Select("SELECT * FROM user WHERE person_id = #{personId}")
    User selectByPersonId(String personId);

    /**
     * 锁定积分所属用户，串行化该用户的积分变更。
     */
    @Select("SELECT * FROM user WHERE person_id = #{personId} FOR UPDATE")
    User selectByPersonIdForUpdate(@Param("personId") String personId);

    /**
     * 赛季切换时锁定全部用户，避免积分入账与批量重置交叉执行。
     */
    @Select("SELECT * FROM user FOR UPDATE")
    List<User> selectAllForUpdate();

    /**
     * 根据手机号查询用户
     */
    @Select("SELECT * FROM user WHERE phone = #{phone}")
    User selectByPhone(String phone);
}
