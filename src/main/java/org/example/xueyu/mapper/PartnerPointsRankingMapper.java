package org.example.xueyu.mapper;

import org.example.xueyu.model.entity.PartnerPointsRanking;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

public interface PartnerPointsRankingMapper extends BaseMapper<PartnerPointsRanking> {

    @Update("""
            UPDATE partner_points_ranking
            SET total_points = total_points + #{pointsDelta}
            WHERE id = #{id}
            """)
    int incrementTotalPoints(@Param("id") Long id, @Param("pointsDelta") int pointsDelta);
}
