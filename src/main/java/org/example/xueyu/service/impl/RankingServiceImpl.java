package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.mapper.PointsRankingMapper;
import org.example.xueyu.mapper.UserMapper;
import org.example.xueyu.model.dto.response.ranking.RankingItemResponse;
import org.example.xueyu.model.entity.PointsRanking;
import org.example.xueyu.model.entity.User;
import org.example.xueyu.service.RankingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class RankingServiceImpl implements RankingService {

    @Autowired
    private PointsRankingMapper pointsRankingMapper;

    @Autowired
    private UserMapper userMapper;

    private String getCurrentPersonId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof String personId && !personId.isBlank()) {
            return personId;
        }
        throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "未授权：用户未登录");
    }

    @Override
    public PageResult<RankingItemResponse> getRankingList(Integer pageNum, Integer pageSize) {
        String personId = getCurrentPersonId();
        User currentUser = userMapper.selectByPersonId(personId);
        if (currentUser == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        // 按当前用户的赛季查询，按积分降序
        Page<PointsRanking> page = pointsRankingMapper.selectPage(
                new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<PointsRanking>()
                        .eq(PointsRanking::getSeasonName, currentUser.getSeasonName())
                        .orderByDesc(PointsRanking::getPoints)
                        .orderByAsc(PointsRanking::getUpdateTime)
        );

        List<PointsRanking> records = page.getRecords();
        List<RankingItemResponse> responseList;
        if (records.isEmpty()) {
            responseList = List.of();
        } else {
            List<String> personIds = records.stream()
                    .map(PointsRanking::getPersonId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());
            Map<String, User> userMap = userMapper.selectList(
                            new LambdaQueryWrapper<User>().in(User::getPersonId, personIds))
                    .stream()
                    .collect(Collectors.toMap(User::getPersonId, Function.identity(), (a, b) -> a));

            responseList = records.stream().map(r -> {
                RankingItemResponse item = new RankingItemResponse();
                item.setPersonId(r.getPersonId());
                item.setPoints(r.getPoints() == null ? 0 : r.getPoints());
                item.setRank(r.getRank() == null ? 0 : r.getRank());
                User u = userMap.get(r.getPersonId());
                if (u != null) {
                    item.setUserId(u.getId());
                    item.setRealName(u.getRealName());
                } else {
                    item.setRealName("");
                }
                return item;
            }).collect(Collectors.toList());
        }

        return new PageResult<>(
                page.getTotal(),
                (int) page.getPages(),
                (int) page.getCurrent(),
                (int) page.getSize(),
                responseList
        );
    }
}
