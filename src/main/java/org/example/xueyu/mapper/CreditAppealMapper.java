package org.example.xueyu.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.example.xueyu.model.entity.CreditAppeal;

public interface CreditAppealMapper extends BaseMapper<CreditAppeal> {

    @Select("SELECT * FROM credit_appeal WHERE id = #{id} FOR UPDATE")
    CreditAppeal selectByIdForUpdate(@Param("id") Long id);
}
