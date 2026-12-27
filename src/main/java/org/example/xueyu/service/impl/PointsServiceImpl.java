package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.mapper.PartnerPointsRankingMapper;
import org.example.xueyu.mapper.PartnerRelationMapper;
import org.example.xueyu.mapper.PointsLedgerMapper;
import org.example.xueyu.mapper.PointsRankingMapper;
import org.example.xueyu.mapper.UserMapper;
import org.example.xueyu.model.dto.response.points.PointsLedgerResponse;
import org.example.xueyu.model.dto.response.points.PointsMeResponse;
import org.example.xueyu.model.dto.response.points.PointsPartnersResponse;
import org.example.xueyu.model.dto.response.points.SeasonCurrentResponse;
import org.example.xueyu.model.entity.PartnerPointsRanking;
import org.example.xueyu.model.entity.PartnerRelation;
import org.example.xueyu.model.entity.PointsLedger;
import org.example.xueyu.model.entity.PointsRanking;
import org.example.xueyu.model.entity.User;
import org.example.xueyu.common.result.PageResult;
import org.example.xueyu.service.PointsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.ArrayList;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PointsServiceImpl implements PointsService {

    private static final int LEADERBOARD_LIMIT = 50;
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final Logger log = LoggerFactory.getLogger(PointsServiceImpl.class);

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PointsRankingMapper pointsRankingMapper;

    @Autowired
    private PartnerRelationMapper partnerRelationMapper;

    @Autowired
    private PartnerPointsRankingMapper partnerPointsRankingMapper;

    @Autowired
    private PointsLedgerMapper pointsLedgerMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String getCurrentPersonId() {
        Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (principal instanceof String personId && !personId.isBlank()) {
            return personId;
        }
        throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "未授权：用户未登录");
    }

    @Override
    public PointsMeResponse getPersonalPoints() {
        String currentPersonId = getCurrentPersonId();
        User currentUser = userMapper.selectByPersonId(currentPersonId);
        if (currentUser == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        String seasonName = currentUser.getSeasonName();
        Integer personalPoints = currentUser.getPersonalPoints() == null ? 0 : currentUser.getPersonalPoints();

        // 个人排名：优先使用排行榜快照中的rank，缺失时按积分降序动态估算
        PointsRanking myRanking = pointsRankingMapper.selectOne(
                new LambdaQueryWrapper<PointsRanking>()
                        .eq(PointsRanking::getSeasonName, seasonName)
                        .eq(PointsRanking::getPersonId, currentPersonId)
                        .last("LIMIT 1")
        );

        Integer rank;
        if (myRanking != null && myRanking.getRank() != null) {
            rank = myRanking.getRank();
        } else {
            Long higherCount = pointsRankingMapper.selectCount(
                    new LambdaQueryWrapper<PointsRanking>()
                            .eq(PointsRanking::getSeasonName, seasonName)
                            .gt(PointsRanking::getPoints, personalPoints)
            );
            rank = (higherCount == null ? 0 : higherCount.intValue()) + 1;
        }

        // 查询该赛季排行榜（取前50）
        List<PointsRanking> rankingList = pointsRankingMapper.selectList(
                new LambdaQueryWrapper<PointsRanking>()
                        .eq(PointsRanking::getSeasonName, seasonName)
                        .orderByAsc(PointsRanking::getRank)
                        .orderByDesc(PointsRanking::getPoints)
                        .last("LIMIT " + LEADERBOARD_LIMIT)
        );

        List<PointsMeResponse.LeaderboardItem> leaderboard;
        if (rankingList == null || rankingList.isEmpty()) {
            leaderboard = Collections.emptyList();
        } else {
            List<String> personIds = rankingList.stream()
                    .map(PointsRanking::getPersonId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());

            Map<String, User> userMap = userMapper.selectList(
                    new LambdaQueryWrapper<User>().in(User::getPersonId, personIds)
            ).stream().collect(Collectors.toMap(User::getPersonId, Function.identity(), (a, b) -> a));

            leaderboard = rankingList.stream().map(r -> {
                PointsMeResponse.LeaderboardItem item = new PointsMeResponse.LeaderboardItem();
                item.setPersonId(r.getPersonId());
                item.setPoints(r.getPoints() == null ? 0 : r.getPoints());
                User u = userMap.get(r.getPersonId());
                item.setRealName(u == null ? "" : u.getRealName());
                return item;
            }).collect(Collectors.toList());
        }

        PointsMeResponse response = new PointsMeResponse();
        response.setSeasonName(seasonName);
        response.setPersonalPoints(personalPoints);
        response.setRank(rank);
        response.setLeaderboard(leaderboard);
        return response;
    }

    @Override
    public PointsPartnersResponse getPartnerPoints(Integer partnerId) {
        if (partnerId == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST.getCode(), "伙伴关系ID不能为空");
        }

        String currentPersonId = getCurrentPersonId();
        User currentUser = userMapper.selectByPersonId(currentPersonId);
        if (currentUser == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        PartnerRelation relation = partnerRelationMapper.selectById(Long.valueOf(partnerId));
        if (relation == null) {
            throw new BusinessException(ResultCode.NOT_FOUND.getCode(), "伙伴关系不存在");
        }
        if (!currentPersonId.equals(relation.getPersonId())) {
            throw new BusinessException(ResultCode.FORBIDDEN.getCode(), "无权限访问该伙伴关系");
        }

        User partnerUser = userMapper.selectByPersonId(relation.getPartnerPersonId());
        if (partnerUser == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "伙伴用户不存在");
        }

        String seasonName = currentUser.getSeasonName();
        Integer personalPoints = currentUser.getPersonalPoints() == null ? 0 : currentUser.getPersonalPoints();
        Integer partnerPoints = partnerUser.getPersonalPoints() == null ? 0 : partnerUser.getPersonalPoints();
        Integer totalPoints = personalPoints + partnerPoints;

        PartnerPointsRanking myPairRanking = partnerPointsRankingMapper.selectOne(
                new LambdaQueryWrapper<PartnerPointsRanking>()
                        .eq(PartnerPointsRanking::getSeasonName, seasonName)
                        .eq(PartnerPointsRanking::getPairId, relation.getId())
                        .last("LIMIT 1")
        );

        Integer pairRank;
        if (myPairRanking != null && myPairRanking.getRank() != null) {
            pairRank = myPairRanking.getRank();
        } else {
            Long higherCount = partnerPointsRankingMapper.selectCount(
                    new LambdaQueryWrapper<PartnerPointsRanking>()
                            .eq(PartnerPointsRanking::getSeasonName, seasonName)
                            .gt(PartnerPointsRanking::getTotalPoints, totalPoints)
            );
            pairRank = (higherCount == null ? 0 : higherCount.intValue()) + 1;
        }

        List<PartnerPointsRanking> pairRankingList = partnerPointsRankingMapper.selectList(
                new LambdaQueryWrapper<PartnerPointsRanking>()
                        .eq(PartnerPointsRanking::getSeasonName, seasonName)
                        .orderByAsc(PartnerPointsRanking::getRank)
                        .orderByDesc(PartnerPointsRanking::getTotalPoints)
                        .last("LIMIT " + LEADERBOARD_LIMIT)
        );

        List<PointsPartnersResponse.LeaderboardItem> leaderboard;
        if (pairRankingList == null || pairRankingList.isEmpty()) {
            leaderboard = Collections.emptyList();
        } else {
            List<Long> pairIds = pairRankingList.stream()
                    .map(PartnerPointsRanking::getPairId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());

            Map<Long, PartnerRelation> relationMap = pairIds.isEmpty()
                    ? Collections.emptyMap()
                    : partnerRelationMapper.selectBatchIds(pairIds).stream()
                            .collect(Collectors.toMap(PartnerRelation::getId, Function.identity(), (a, b) -> a));

            List<String> personIds = relationMap.values().stream()
                    .flatMap(pr -> List.of(pr.getPersonId(), pr.getPartnerPersonId()).stream())
                    .filter(Objects::nonNull)
                    .distinct()
                    .collect(Collectors.toList());

            Map<String, User> userMap = personIds.isEmpty()
                    ? Collections.emptyMap()
                    : userMapper.selectList(new LambdaQueryWrapper<User>().in(User::getPersonId, personIds))
                            .stream()
                            .collect(Collectors.toMap(User::getPersonId, Function.identity(), (a, b) -> a));

            leaderboard = pairRankingList.stream().map(pr -> {
                PointsPartnersResponse.LeaderboardItem item = new PointsPartnersResponse.LeaderboardItem();
                item.setPairId(pr.getPairId());
                item.setTotalPoints(pr.getTotalPoints() == null ? 0 : pr.getTotalPoints());
                item.setRank(pr.getRank() == null ? 0 : pr.getRank());

                PartnerRelation prRelation = relationMap.get(pr.getPairId());
                if (prRelation != null) {
                    item.setMembers(buildMembersFromRelation(prRelation, userMap));
                } else {
                    item.setMembers(parseMembersFromJson(pr.getMembers()));
                }
                return item;
            }).collect(Collectors.toList());
        }

        PointsPartnersResponse response = new PointsPartnersResponse();
        response.setSeasonName(seasonName);
        response.setPersonalPoints(personalPoints);
        response.setPartnerPoints(partnerPoints);
        response.setTotalPoints(totalPoints);
        response.setPairRank(pairRank);
        response.setLeaderboard(leaderboard);
        return response;
    }

    private List<PointsPartnersResponse.MemberItem> buildMembersFromRelation(PartnerRelation relation, Map<String, User> userMap) {
        List<PointsPartnersResponse.MemberItem> members = new ArrayList<>(2);
        members.add(buildMemberItem(relation.getPersonId(), userMap));
        members.add(buildMemberItem(relation.getPartnerPersonId(), userMap));
        return members;
    }

    private PointsPartnersResponse.MemberItem buildMemberItem(String personId, Map<String, User> userMap) {
        PointsPartnersResponse.MemberItem item = new PointsPartnersResponse.MemberItem();
        item.setPersonId(personId);
        User user = userMap.get(personId);
        item.setRealName(user == null ? "" : user.getRealName());
        return item;
    }

    private List<PointsPartnersResponse.MemberItem> parseMembersFromJson(String membersJson) {
        if (membersJson == null || membersJson.isBlank()) {
            return Collections.emptyList();
        }
        try {
            List<MemberSnapshot> snapshots = OBJECT_MAPPER.readValue(membersJson, new TypeReference<List<MemberSnapshot>>() {});
            if (snapshots == null || snapshots.isEmpty()) {
                return Collections.emptyList();
            }
            return snapshots.stream().map(s -> {
                PointsPartnersResponse.MemberItem item = new PointsPartnersResponse.MemberItem();
                item.setPersonId(s.personId);
                item.setRealName(s.realName == null ? "" : s.realName);
                return item;
            }).collect(Collectors.toList());
        } catch (Exception exception) {
            log.warn("伙伴排行成员快照解析失败", exception);
            return Collections.emptyList();
        }
    }

    private static class MemberSnapshot {
        public String personId;
        public String realName;
    }

    /**
     * 更新个人积分排行榜排名
     * @param seasonName 赛季名称
     */
    public void updatePersonalRankings(String seasonName) {
        jdbcTemplate.update("{call update_points_ranking(?)}", seasonName);
    }

    /**
     * 更新伙伴积分排行榜排名
     * @param seasonName 赛季名称
     */
    public void updatePartnerRankings(String seasonName) {
        jdbcTemplate.update("{call update_partner_points_ranking(?)}", seasonName);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean changePoints(String personId, int pointsDelta, String reason, String bizKey,
                                boolean refreshRankings) {
        if (pointsDelta == 0) {
            return false;
        }
        if (bizKey == null || bizKey.isBlank()) {
            throw new IllegalArgumentException("积分业务键不能为空");
        }

        User user = userMapper.selectByPersonIdForUpdate(personId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        String seasonName = seasonNameOf(user);
        int personalPoints = pointsOf(user) + pointsDelta;
        if (personalPoints < 0) {
            throw new IllegalArgumentException("积分变更后不能小于零");
        }

        PointsLedger ledger = new PointsLedger();
        ledger.setPersonId(personId);
        ledger.setSeasonName(seasonName);
        ledger.setChangeType(pointsDelta >= 0 ? "增加" : "扣除");
        ledger.setChangePoints(pointsDelta);
        ledger.setCurrentPoints(personalPoints);
        ledger.setReason(reason);
        ledger.setBizKey(bizKey);
        ledger.setCreateTime(LocalDateTime.now());
        try {
            pointsLedgerMapper.insert(ledger);
        } catch (DuplicateKeyException duplicate) {
            return false;
        }

        user.setPersonalPoints(personalPoints);
        userMapper.updateById(user);

        if (refreshRankings) {
            PointsRanking ranking = pointsRankingMapper.selectOne(new LambdaQueryWrapper<PointsRanking>()
                    .eq(PointsRanking::getSeasonName, seasonName)
                    .eq(PointsRanking::getPersonId, personId)
                    .last("LIMIT 1"));
            if (ranking == null) {
                ranking = new PointsRanking();
                ranking.setSeasonName(seasonName);
                ranking.setPersonId(personId);
                ranking.setPoints(personalPoints);
                ranking.setRank(0);
                pointsRankingMapper.insert(ranking);
            } else {
                ranking.setPoints(personalPoints);
                pointsRankingMapper.updateById(ranking);
            }

            incrementPartnerTotals(personId, seasonName, pointsDelta);
            updatePersonalRankings(seasonName);
            updatePartnerRankings(seasonName);
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean resetPoints(String personId, String reason, String bizKey) {
        User user = userMapper.selectByPersonIdForUpdate(personId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }
        int currentPoints = pointsOf(user);
        if (currentPoints == 0) {
            if (user.getPersonalPoints() == null) {
                user.setPersonalPoints(0);
                userMapper.updateById(user);
            }
            return false;
        }
        return changePoints(personId, -currentPoints, reason, bizKey, false);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void initializePartnerRanking(Long pairId, String personId1, String personId2) {
        User user1 = requireUser(personId1);
        User user2 = requireUser(personId2);
        String seasonName = seasonNameOf(user1);

        PartnerPointsRanking existing = partnerPointsRankingMapper.selectOne(new LambdaQueryWrapper<PartnerPointsRanking>()
                .eq(PartnerPointsRanking::getSeasonName, seasonName)
                .eq(PartnerPointsRanking::getPairId, pairId)
                .last("LIMIT 1"));
        if (existing != null) {
            return;
        }

        PartnerPointsRanking ranking = new PartnerPointsRanking();
        ranking.setSeasonName(seasonName);
        ranking.setPairId(pairId);
        ranking.setMembers(memberJson(personId1, user1.getRealName(), personId2, user2.getRealName()));
        ranking.setTotalPoints(pointsOf(user1) + pointsOf(user2));
        ranking.setRank(0);
        partnerPointsRankingMapper.insert(ranking);
        updatePartnerRankings(seasonName);
    }

    private void incrementPartnerTotals(String personId, String seasonName, int pointsDelta) {
        List<PartnerRelation> relations = partnerRelationMapper.selectList(new LambdaQueryWrapper<PartnerRelation>()
                .eq(PartnerRelation::getPersonId, personId)
                .or()
                .eq(PartnerRelation::getPartnerPersonId, personId));
        for (PartnerRelation relation : relations) {
            PartnerPointsRanking ranking = partnerPointsRankingMapper.selectOne(new LambdaQueryWrapper<PartnerPointsRanking>()
                    .eq(PartnerPointsRanking::getSeasonName, seasonName)
                    .eq(PartnerPointsRanking::getPairId, relation.getId())
                    .last("LIMIT 1"));
            if (ranking == null) {
                continue;
            }
            partnerPointsRankingMapper.incrementTotalPoints(ranking.getId(), pointsDelta);
        }
    }

    private User requireUser(String personId) {
        User user = userMapper.selectByPersonId(personId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }
        return user;
    }

    private String seasonNameOf(User user) {
        if (user.getSeasonName() == null || user.getSeasonName().isBlank()) {
            return "2024春季赛季";
        }
        return user.getSeasonName();
    }

    private int pointsOf(User user) {
        return user.getPersonalPoints() == null ? 0 : user.getPersonalPoints();
    }

    private String memberJson(String personId1, String name1, String personId2, String name2) {
        try {
            return OBJECT_MAPPER.writeValueAsString(List.of(
                    Map.of("personId", personId1, "realName", name1 == null ? "" : name1),
                    Map.of("personId", personId2, "realName", name2 == null ? "" : name2)
            ));
        } catch (com.fasterxml.jackson.core.JsonProcessingException exception) {
            throw new IllegalStateException("伙伴成员序列化失败", exception);
        }
    }

    @Override
    public PageResult<PointsLedgerResponse> getPointsLedger(Integer pageNum, Integer pageSize) {
        String currentPersonId = getCurrentPersonId();

        Page<PointsLedger> page = pointsLedgerMapper.selectPage(
                new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<PointsLedger>()
                        .eq(PointsLedger::getPersonId, currentPersonId)
                        .orderByDesc(PointsLedger::getCreateTime));

        List<PointsLedgerResponse> responseList = page.getRecords().stream().map(ledger -> {
            PointsLedgerResponse response = new PointsLedgerResponse();
            response.setLedgerId(ledger.getId());
            response.setSeasonName(ledger.getSeasonName());
            response.setChangeType(ledger.getChangeType());
            response.setChangePoints(ledger.getChangePoints());
            response.setCurrentPoints(ledger.getCurrentPoints());
            response.setReason(ledger.getReason());
            response.setCreateTime(ledger.getCreateTime());
            return response;
        }).collect(Collectors.toList());

        return new PageResult<>(
                page.getTotal(),
                (int) page.getPages(),
                (int) page.getCurrent(),
                (int) page.getSize(),
                responseList
        );
    }

    @Override
    public SeasonCurrentResponse getCurrentSeason() {
        String currentPersonId = getCurrentPersonId();
        User currentUser = userMapper.selectByPersonId(currentPersonId);
        if (currentUser == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        Integer personalPoints = currentUser.getPersonalPoints() == null ? 0 : currentUser.getPersonalPoints();

        // 与排行榜一致：优先快照 rank，缺失时动态估算
        Integer rank;
        PointsRanking myRanking = pointsRankingMapper.selectOne(
                new LambdaQueryWrapper<PointsRanking>()
                        .eq(PointsRanking::getSeasonName, currentUser.getSeasonName())
                        .eq(PointsRanking::getPersonId, currentPersonId)
                        .last("LIMIT 1"));
        if (myRanking != null && myRanking.getRank() != null) {
            rank = myRanking.getRank();
        } else {
            Long higherCount = pointsRankingMapper.selectCount(
                    new LambdaQueryWrapper<PointsRanking>()
                            .eq(PointsRanking::getSeasonName, currentUser.getSeasonName())
                            .gt(PointsRanking::getPoints, personalPoints));
            rank = (higherCount == null ? 0 : higherCount.intValue()) + 1;
        }

        SeasonCurrentResponse response = new SeasonCurrentResponse();
        response.setSeasonName(currentUser.getSeasonName());
        response.setPersonalPoints(personalPoints);
        response.setRank(rank);
        return response;
    }
}
