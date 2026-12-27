package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.mapper.MedalAssignmentMapper;
import org.example.xueyu.mapper.MedalMapper;
import org.example.xueyu.model.dto.response.medal.MedalDetailResponse;
import org.example.xueyu.model.dto.response.medal.MedalListResponse;
import org.example.xueyu.model.entity.Medal;
import org.example.xueyu.model.entity.MedalAssignment;
import org.example.xueyu.service.MedalService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MedalServiceImpl implements MedalService {

    @Autowired
    private MedalAssignmentMapper medalAssignmentMapper;

    @Autowired
    private MedalMapper medalMapper;

    private String getCurrentPersonId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof String personId && !personId.isBlank()) {
            return personId;
        }
        throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "未授权：用户未登录");
    }

    @Override
    public MedalListResponse getMedalList() {
        String currentPersonId = getCurrentPersonId();

        List<MedalAssignment> assignments = medalAssignmentMapper.selectList(
                new LambdaQueryWrapper<MedalAssignment>()
                        .eq(MedalAssignment::getPersonId, currentPersonId)
                        .orderByDesc(MedalAssignment::getAssignTime)
        );

        MedalListResponse response = new MedalListResponse();
        if (assignments == null || assignments.isEmpty()) {
            response.setData(Collections.emptyList());
            return response;
        }

        List<Long> medalIds = assignments.stream()
                .map(MedalAssignment::getMedalId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, Medal> medalMap = medalIds.isEmpty()
                ? Collections.emptyMap()
                : medalMapper.selectBatchIds(medalIds).stream()
                        .collect(Collectors.toMap(Medal::getId, Function.identity(), (a, b) -> a));

        List<MedalListResponse.MedalItem> items = assignments.stream().map(assign -> {
            Medal medal = medalMap.get(assign.getMedalId());
            if (medal == null) {
                return null;
            }

            MedalListResponse.MedalItem item = new MedalListResponse.MedalItem();
            item.setMedalId(medal.getId());
            item.setMedalName(medal.getMedalName());
            item.setDescription(medal.getDescription());
            item.setIconUrl(medal.getIconUrl());
            item.setAssignTime(assign.getAssignTime());
            return item;
        }).filter(Objects::nonNull).collect(Collectors.toList());

        response.setData(items);
        return response;
    }

    @Override
    public MedalDetailResponse getMedalDetail(Integer medalId) {
        if (medalId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "勋章ID不能为空");
        }

        String currentPersonId = getCurrentPersonId();

        MedalAssignment assignment = medalAssignmentMapper.selectOne(
                new LambdaQueryWrapper<MedalAssignment>()
                        .eq(MedalAssignment::getPersonId, currentPersonId)
                        .eq(MedalAssignment::getMedalId, Long.valueOf(medalId))
                        .last("LIMIT 1")
        );
        if (assignment == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "未找到该勋章或无访问权限");
        }

        Medal medal = medalMapper.selectById(Long.valueOf(medalId));
        if (medal == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "勋章不存在");
        }

        MedalDetailResponse response = new MedalDetailResponse();
        response.setMedalId(medal.getId());
        response.setMedalName(medal.getMedalName());
        response.setDescription(medal.getDescription());
        response.setIconUrl(medal.getIconUrl());
        response.setRequirements(Collections.emptyList());
        return response;
    }
}
