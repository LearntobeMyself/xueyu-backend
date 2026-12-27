package org.example.xueyu.mapper;

import org.example.xueyu.model.entity.Seat;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface SeatMapper extends BaseMapper<Seat> {

    @Select("SELECT * FROM seat WHERE id = #{seatId} FOR UPDATE")
    @Options(timeout = 10)
    Seat selectByIdForUpdate(@Param("seatId") Integer seatId);
}
