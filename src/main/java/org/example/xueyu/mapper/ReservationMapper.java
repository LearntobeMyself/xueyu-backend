package org.example.xueyu.mapper;

import org.example.xueyu.model.entity.Reservation;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

public interface ReservationMapper extends BaseMapper<Reservation> {

    @Update("""
            UPDATE reservation
            SET check_out_time = #{checkOutTime}, status = '已结束'
            WHERE id = #{reserveId} AND status = '进行中' AND check_in_time IS NOT NULL
            """)
    int checkOutIfInProgress(@Param("reserveId") Integer reserveId,
                             @Param("checkOutTime") LocalDateTime checkOutTime);
}
