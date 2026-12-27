package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.example.xueyu.common.exception.BusinessException;
import org.example.xueyu.common.result.ResultCode;
import org.example.xueyu.mapper.PomodoroMapper;
import org.example.xueyu.mapper.ReservationMapper;
import org.example.xueyu.mapper.SeatMapper;
import org.example.xueyu.mapper.StudyRecordMapper;
import org.example.xueyu.mapper.StudyRoomMapper;
import org.example.xueyu.mapper.TodoMapper;
import org.example.xueyu.mapper.UserMapper;
import org.example.xueyu.model.dto.response.study.StudyPortraitResponse;
import org.example.xueyu.model.entity.Pomodoro;
import org.example.xueyu.model.entity.Reservation;
import org.example.xueyu.model.entity.Seat;
import org.example.xueyu.model.entity.StudyRecord;
import org.example.xueyu.model.entity.StudyRoom;
import org.example.xueyu.model.entity.Todo;
import org.example.xueyu.model.entity.User;
import org.example.xueyu.service.StudyPortraitService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class StudyPortraitServiceImpl implements StudyPortraitService {

    static final int WINDOW_DAYS = 14;
    static final int RHYTHM_DAYS = 7;
    private static final int TIME_TAG_MIN = 5;
    private static final int PERIOD_MIN = 3;
    private static final int HABIT_MIN_DAYS = 3;
    private static final int STEADY_DAYS = 8;
    private static final int SPRINT_MAX_DAYS = 4;
    private static final int SPRINT_AVG_MINUTES = 90;
    private static final int SPACE_MIN = 5;
    private static final int SPACE_LIMIT = 10;
    private static final int SPACE_PERCENT = 60;
    private static final int TASK_MIN = 3;
    private static final int TASK_DRIVEN_PERCENT = 70;
    private static final int TASK_FLEXIBLE_PERCENT = 40;
    private static final int WEEKDAY_GAP_MINUTES = 20;
    private static final int QUESTION_LIMIT = 500;

    @Autowired
    private StudyRecordMapper studyRecordMapper;

    @Autowired
    private PomodoroMapper pomodoroMapper;

    @Autowired
    private TodoMapper todoMapper;

    @Autowired
    private ReservationMapper reservationMapper;

    @Autowired
    private SeatMapper seatMapper;

    @Autowired
    private StudyRoomMapper studyRoomMapper;

    @Autowired
    private UserMapper userMapper;

    private Clock clock = Clock.systemDefaultZone();

    void setClock(Clock clock) {
        this.clock = clock;
    }

    @Override
    public StudyPortraitResponse getPortrait() {
        String personId = currentPersonId();
        User user = userMapper.selectByPersonId(personId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        LocalDate today = LocalDate.now(clock);
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDate windowStart = today.minusDays(WINDOW_DAYS - 1L);
        LocalDate rhythmStart = today.minusDays(RHYTHM_DAYS - 1L);

        List<StudyRecord> records = loadRecords(personId, windowStart, today);
        List<Pomodoro> pomodoros = loadPomodoros(personId, windowStart, today);
        List<Todo> todos = loadTodos(personId, windowStart, today);
        List<Reservation> reservations = loadReservations(personId, windowStart, today);

        Map<LocalDate, Integer> minutesByDate = minutesByDate(records);
        int studiedDays = (int) minutesByDate.values().stream().filter(minutes -> minutes > 0).count();
        int focusSum = minutesByDate.values().stream().mapToInt(Integer::intValue).sum();
        Integer avgFocus = studiedDays == 0 ? null : roundMinutes(focusSum, studiedDays);

        List<Pomodoro> timed = pomodoros.stream().filter(item -> item.getStartTime() != null).toList();
        String timeCode = timeCode(timed);
        String usualPeriod = usualPeriod(timed, timeCode);
        String usualPeriodName = usualPeriod == null ? null : periodName(timeCode);

        int taskTotal = todos.size();
        int taskDone = (int) todos.stream().filter(item -> "DONE".equals(item.getStatus())).count();
        BigDecimal taskRate = rate(taskDone, taskTotal);

        List<Reservation> settled = settledReservations(reservations, personId, now);
        int kept = (int) settled.stream().filter(item -> item.getCheckInTime() != null).count();
        BigDecimal keepRate = rate(kept, settled.size());

        List<SpaceVisit> visits = spaceVisits(reservations, personId, windowStart, today);
        List<StudyPortraitResponse.Tag> tags = new ArrayList<>();
        addTimeTag(tags, timed, timeCode);
        addHabitTag(tags, studiedDays, focusSum);
        SpaceChoice space = spaceChoice(visits);
        if (space != null) {
            tags.add(space.tag());
        }
        addTaskTag(tags, taskDone, taskTotal);

        StudyPortraitResponse.Overview overview = new StudyPortraitResponse.Overview();
        overview.setAvgFocusMinutes(avgFocus);
        overview.setStudiedDays(studiedDays);
        overview.setUsualPeriod(usualPeriod);
        overview.setUsualPeriodName(usualPeriodName);
        overview.setTaskCompletionRate(taskRate);
        overview.setTaskDoneCount(taskDone);
        overview.setTaskTotalCount(taskTotal);
        overview.setReservationKeepRate(keepRate);
        overview.setReservationKeptCount(kept);
        overview.setReservationSettledCount(settled.size());

        StudyPortraitResponse.Profile profile = new StudyPortraitResponse.Profile();
        profile.setTags(tags);
        profile.setTitle(title(tags));
        profile.setSummary(tags.isEmpty() ? null : tags.stream().map(this::summaryOf).reduce("", String::concat));

        List<StudyPortraitResponse.Insight> insights = insights(
                timed, timeCode, usualPeriod, space, minutesByDate);

        StudyPortraitResponse response = new StudyPortraitResponse();
        response.setWindowDays(WINDOW_DAYS);
        response.setRhythmDays(RHYTHM_DAYS);
        response.setProfile(profile);
        response.setOverview(overview);
        response.setRhythm(rhythm(minutesByDate, rhythmStart, today));
        response.setInsights(insights);
        response.setAi(ai(tags, overview, space));
        response.setEmptyReason(emptyReason(tags, overview));
        return response;
    }

    private String currentPersonId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        Object principal = authentication == null ? null : authentication.getPrincipal();
        if (principal instanceof String personId && !personId.isBlank()) {
            return personId;
        }
        throw new BusinessException(ResultCode.UNAUTHORIZED.getCode(), "未授权：用户未登录");
    }

    private List<StudyRecord> loadRecords(String personId, LocalDate start, LocalDate end) {
        List<StudyRecord> loaded = studyRecordMapper.selectList(new LambdaQueryWrapper<StudyRecord>()
                .eq(StudyRecord::getPersonId, personId)
                .ge(StudyRecord::getStudyDate, start)
                .le(StudyRecord::getStudyDate, end));
        return loaded.stream()
                .filter(item -> personId.equals(item.getPersonId()))
                .filter(item -> inWindow(item.getStudyDate(), start, end))
                .toList();
    }

    private List<Pomodoro> loadPomodoros(String personId, LocalDate start, LocalDate end) {
        List<Pomodoro> loaded = pomodoroMapper.selectList(new LambdaQueryWrapper<Pomodoro>()
                .eq(Pomodoro::getPersonId, personId)
                .isNotNull(Pomodoro::getCloseTime)
                .ge(Pomodoro::getCloseTime, start.atStartOfDay())
                .lt(Pomodoro::getCloseTime, end.plusDays(1).atStartOfDay()));
        return loaded.stream()
                .filter(item -> personId.equals(item.getPersonId()))
                .filter(item -> item.getCloseTime() != null)
                .filter(item -> inWindow(item.getCloseTime().toLocalDate(), start, end))
                .toList();
    }

    private List<Todo> loadTodos(String personId, LocalDate start, LocalDate end) {
        List<Todo> loaded = todoMapper.selectList(new LambdaQueryWrapper<Todo>()
                .eq(Todo::getPersonId, personId)
                .ge(Todo::getCreateTime, start.atStartOfDay())
                .lt(Todo::getCreateTime, end.plusDays(1).atStartOfDay()));
        return loaded.stream()
                .filter(item -> personId.equals(item.getPersonId()))
                .filter(item -> item.getCreateTime() != null)
                .filter(item -> inWindow(item.getCreateTime().toLocalDate(), start, end))
                .toList();
    }

    private List<Reservation> loadReservations(String personId, LocalDate start, LocalDate end) {
        List<Reservation> loaded = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                .and(wrapper -> wrapper.eq(Reservation::getPersonId, personId)
                        .or()
                        .like(Reservation::getUserList, personId))
                .ge(Reservation::getReserveDate, start)
                .le(Reservation::getReserveDate, end));
        return loaded.stream()
                .filter(item -> inWindow(item.getReserveDate(), start, end))
                .filter(item -> participates(item, personId))
                .toList();
    }

    private Map<LocalDate, Integer> minutesByDate(List<StudyRecord> records) {
        Map<LocalDate, Integer> minutes = new HashMap<>();
        for (StudyRecord record : records) {
            int duration = record.getDuration() == null ? 0 : record.getDuration();
            minutes.merge(record.getStudyDate(), duration, Integer::sum);
        }
        return minutes;
    }

    private String timeCode(List<Pomodoro> pomodoros) {
        if (pomodoros.size() < TIME_TAG_MIN) {
            return null;
        }
        int evening = 0;
        int morning = 0;
        for (Pomodoro pomodoro : pomodoros) {
            int hour = pomodoro.getStartTime().getHour();
            if (hour >= 18) {
                evening++;
            } else if (hour >= 6 && hour < 12) {
                morning++;
            }
        }
        if (atLeastPercent(evening, pomodoros.size(), 50)) {
            return "EVENING";
        }
        if (atLeastPercent(morning, pomodoros.size(), 50)) {
            return "MORNING";
        }
        return "BALANCED";
    }

    private String usualPeriod(List<Pomodoro> pomodoros, String timeCode) {
        if (pomodoros.size() < PERIOD_MIN) {
            return null;
        }
        Map<String, Integer> counts = new HashMap<>();
        for (Pomodoro pomodoro : pomodoros) {
            int hour = pomodoro.getStartTime().getHour();
            if (!inPeriodBand(hour, timeCode)) {
                continue;
            }
            counts.merge(bucket(hour), 1, Integer::sum);
        }
        return counts.entrySet().stream()
                .max(Comparator.<Map.Entry<String, Integer>>comparingInt(Map.Entry::getValue)
                        .thenComparing(Map.Entry::getKey, Comparator.reverseOrder()))
                .map(Map.Entry::getKey)
                .orElse(null);
    }

    private boolean inPeriodBand(int hour, String timeCode) {
        if ("EVENING".equals(timeCode)) {
            return hour >= 18;
        }
        if ("MORNING".equals(timeCode)) {
            return hour >= 6 && hour < 12;
        }
        return true;
    }

    private String bucket(int hour) {
        int start = (hour / 2) * 2;
        return String.format("%02d:00-%02d:00", start, start + 2);
    }

    private String periodName(String timeCode) {
        if ("EVENING".equals(timeCode)) {
            return "晚间最常开始时段";
        }
        if ("MORNING".equals(timeCode)) {
            return "晨间最常开始时段";
        }
        return "最常学习时段";
    }

    private void addTimeTag(List<StudyPortraitResponse.Tag> tags, List<Pomodoro> pomodoros, String timeCode) {
        if (timeCode == null) {
            return;
        }
        int hit = 0;
        String label;
        String range;
        if ("EVENING".equals(timeCode)) {
            label = "晚间型";
            range = "18:00–24:00";
            hit = (int) pomodoros.stream().filter(item -> item.getStartTime().getHour() >= 18).count();
        } else if ("MORNING".equals(timeCode)) {
            label = "晨间型";
            range = "06:00–12:00";
            hit = (int) pomodoros.stream()
                    .filter(item -> {
                        int hour = item.getStartTime().getHour();
                        return hour >= 6 && hour < 12;
                    }).count();
        } else {
            label = "时段均衡型";
            range = "各时段";
            hit = pomodoros.size();
        }
        tags.add(tag("TIME", timeCode, label,
                "近 14 天已关闭的番茄钟中，" + hit + "/" + pomodoros.size() + " 次开始于 " + range));
    }

    private void addHabitTag(List<StudyPortraitResponse.Tag> tags, int studiedDays, int focusSum) {
        if (studiedDays < HABIT_MIN_DAYS) {
            return;
        }
        if (studiedDays >= STEADY_DAYS) {
            tags.add(tag("HABIT", "STEADY", "稳定坚持型",
                    "近 14 天有学习记录 " + studiedDays + "/" + WINDOW_DAYS + " 天"));
            return;
        }
        if (studiedDays <= SPRINT_MAX_DAYS && focusSum >= studiedDays * SPRINT_AVG_MINUTES) {
            tags.add(tag("HABIT", "SPRINT", "集中冲刺型",
                    "近 14 天有学习记录 " + studiedDays + "/" + WINDOW_DAYS + " 天，这些天平均 "
                            + roundMinutes(focusSum, studiedDays) + " 分钟"));
        }
    }

    private void addTaskTag(List<StudyPortraitResponse.Tag> tags, int done, int total) {
        if (total < TASK_MIN) {
            return;
        }
        String evidence = "近 14 天新建待办完成 " + done + "/" + total;
        if (atLeastPercent(done, total, TASK_DRIVEN_PERCENT)) {
            tags.add(tag("TASK", "TASK_DRIVEN", "任务导向型", evidence));
        } else if (belowPercent(done, total, TASK_FLEXIBLE_PERCENT)) {
            tags.add(tag("TASK", "FLEXIBLE", "灵活学习型", evidence));
        }
    }

    private List<Reservation> settledReservations(List<Reservation> reservations, String personId, LocalDateTime now) {
        List<Reservation> settled = new ArrayList<>();
        for (Reservation reservation : reservations) {
            if (!personId.equals(reservation.getPersonId()) || "已取消".equals(reservation.getStatus())) {
                continue;
            }
            if (reservation.getEndTime() == null || reservation.getReserveDate() == null) {
                continue;
            }
            LocalDateTime end = LocalDateTime.of(reservation.getReserveDate(), reservation.getEndTime());
            boolean checkedIn = reservation.getCheckInTime() != null;
            if (checkedIn || !now.isBefore(end)) {
                settled.add(reservation);
            }
        }
        return settled;
    }

    private List<SpaceVisit> spaceVisits(List<Reservation> reservations, String personId,
                                         LocalDate start, LocalDate end) {
        List<Reservation> candidates = reservations.stream()
                .filter(item -> participates(item, personId))
                .filter(item -> !"已取消".equals(item.getStatus()))
                .filter(item -> inWindow(item.getReserveDate(), start, end))
                .sorted(Comparator.comparing(Reservation::getReserveDate, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Reservation::getStartTime, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(Reservation::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        if (candidates.isEmpty()) {
            return List.of();
        }
        Map<Integer, Seat> seats = loadSeats(candidates.stream().map(Reservation::getSeatId).filter(Objects::nonNull).distinct().toList());
        Map<Integer, StudyRoom> rooms = loadRooms(seats.values().stream().map(Seat::getRoomId).filter(Objects::nonNull).distinct().toList());
        List<SpaceVisit> visits = new ArrayList<>();
        for (Reservation reservation : candidates) {
            Seat seat = reservation.getSeatId() == null ? null : seats.get(reservation.getSeatId());
            StudyRoom room = seat == null || seat.getRoomId() == null ? null : rooms.get(seat.getRoomId());
            if (seat == null || room == null) {
                continue;
            }
            visits.add(new SpaceVisit(reservation, seat, room));
            if (visits.size() == SPACE_LIMIT) {
                break;
            }
        }
        return visits;
    }

    private Map<Integer, Seat> loadSeats(List<Integer> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return seatMapper.selectList(new LambdaQueryWrapper<Seat>().in(Seat::getId, ids)).stream()
                .collect(HashMap::new, (map, seat) -> map.put(seat.getId(), seat), Map::putAll);
    }

    private Map<Integer, StudyRoom> loadRooms(List<Integer> ids) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        return studyRoomMapper.selectList(new LambdaQueryWrapper<StudyRoom>().in(StudyRoom::getId, ids)).stream()
                .collect(HashMap::new, (map, room) -> map.put(room.getId(), room), Map::putAll);
    }

    private SpaceChoice spaceChoice(List<SpaceVisit> visits) {
        if (visits.size() < SPACE_MIN) {
            return null;
        }
        int quiet = 0;
        int window = 0;
        int power = 0;
        for (SpaceVisit visit : visits) {
            if ("SILENT".equals(visit.room().getRoomType())) {
                quiet++;
            }
            if (Integer.valueOf(1).equals(visit.seat().getHasWindow())) {
                window++;
            }
            if (Integer.valueOf(1).equals(visit.seat().getHasPower())) {
                power++;
            }
        }
        SpaceOption best = null;
        best = prefer(best, new SpaceOption("QUIET", "安静偏好", "QUIET_ROOM", "静音自习室", quiet));
        best = prefer(best, new SpaceOption("WINDOW", "靠窗偏好", "WINDOW_SEAT", "靠窗座位", window));
        best = prefer(best, new SpaceOption("POWER", "便利优先", "POWER_SEAT", "带电源座位", power));
        if (best == null || !atLeastPercent(best.hit(), visits.size(), SPACE_PERCENT)) {
            return null;
        }
        String evidence = "近 14 天最近 " + visits.size() + " 次未取消预约中，" + best.hit() + " 次在" + best.place();
        StudyPortraitResponse.Tag tag = tag("SPACE", best.code(), best.label(), evidence);
        return new SpaceChoice(tag, best, visits.size());
    }

    private SpaceOption prefer(SpaceOption current, SpaceOption candidate) {
        if (current == null || candidate.hit() > current.hit()) {
            return candidate;
        }
        return current;
    }

    private List<StudyPortraitResponse.Insight> insights(List<Pomodoro> pomodoros, String timeCode, String usualPeriod,
                                                         SpaceChoice space, Map<LocalDate, Integer> minutesByDate) {
        List<StudyPortraitResponse.Insight> insights = new ArrayList<>();
        if (usualPeriod != null) {
            int bandTotal = 0;
            int bucketHit = 0;
            for (Pomodoro pomodoro : pomodoros) {
                int hour = pomodoro.getStartTime().getHour();
                if (!inPeriodBand(hour, timeCode)) {
                    continue;
                }
                bandTotal++;
                if (usualPeriod.equals(bucket(hour))) {
                    bucketHit++;
                }
            }
            StudyPortraitResponse.Insight insight = new StudyPortraitResponse.Insight();
            insight.setCode("USUAL_PERIOD");
            insight.setEvidence(bucketHit + "/" + bandTotal);
            insight.setText(periodText(timeCode, usualPeriod, bucketHit, bandTotal));
            insights.add(insight);
        }
        if (space != null) {
            insights.add(spaceInsight(space));
        } else {
            StudyPortraitResponse.Insight weekday = weekdayInsight(minutesByDate);
            if (weekday != null) {
                insights.add(weekday);
            }
        }
        return insights;
    }

    private String periodText(String timeCode, String usualPeriod, int hit, int bandTotal) {
        if ("EVENING".equals(timeCode)) {
            return "近 14 天已关闭的番茄钟里，18:00–24:00 这 " + bandTotal + " 次中有 " + hit + " 次开始于 " + usualPeriod + "。";
        }
        if ("MORNING".equals(timeCode)) {
            return "近 14 天已关闭的番茄钟里，06:00–12:00 这 " + bandTotal + " 次中有 " + hit + " 次开始于 " + usualPeriod + "。";
        }
        return "近 14 天已关闭的番茄钟中，有 " + hit + "/" + bandTotal + " 次开始于 " + usualPeriod + "。";
    }

    private StudyPortraitResponse.Insight spaceInsight(SpaceChoice space) {
        StudyPortraitResponse.Insight insight = new StudyPortraitResponse.Insight();
        insight.setCode(space.option().insightCode());
        insight.setEvidence(space.option().hit() + "/" + space.sampleSize());
        insight.setText("近 14 天最近 " + space.sampleSize() + " 次预约中，有 " + space.option().hit()
                + " 次选择了" + space.option().place() + "。");
        return insight;
    }

    private StudyPortraitResponse.Insight weekdayInsight(Map<LocalDate, Integer> minutesByDate) {
        int weekdaySum = 0;
        int weekdayDays = 0;
        int weekendSum = 0;
        int weekendDays = 0;
        for (Map.Entry<LocalDate, Integer> entry : minutesByDate.entrySet()) {
            if (entry.getValue() <= 0) {
                continue;
            }
            DayOfWeek day = entry.getKey().getDayOfWeek();
            if (day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY) {
                weekendSum += entry.getValue();
                weekendDays++;
            } else {
                weekdaySum += entry.getValue();
                weekdayDays++;
            }
        }
        if (weekdayDays == 0 || weekendDays == 0) {
            return null;
        }
        double weekdayAvg = weekdaySum / (double) weekdayDays;
        double weekendAvg = weekendSum / (double) weekendDays;
        String direction;
        if (weekdayAvg - weekendAvg >= WEEKDAY_GAP_MINUTES) {
            direction = "工作日平均时长高于周末";
        } else if (weekendAvg - weekdayAvg >= WEEKDAY_GAP_MINUTES) {
            direction = "周末平均时长高于工作日";
        } else {
            return null;
        }
        StudyPortraitResponse.Insight insight = new StudyPortraitResponse.Insight();
        insight.setCode("WEEKDAY_PATTERN");
        insight.setText("近 14 天的学习记录里，" + direction + "。");
        insight.setEvidence("工作日平均" + roundMinutes(weekdaySum, weekdayDays) + "分钟，周末平均"
                + roundMinutes(weekendSum, weekendDays) + "分钟");
        return insight;
    }

    private List<StudyPortraitResponse.RhythmPoint> rhythm(Map<LocalDate, Integer> minutesByDate,
                                                           LocalDate start, LocalDate end) {
        List<StudyPortraitResponse.RhythmPoint> points = new ArrayList<>();
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            StudyPortraitResponse.RhythmPoint point = new StudyPortraitResponse.RhythmPoint();
            point.setDate(date);
            point.setFocusMinutes(minutesByDate.getOrDefault(date, 0));
            points.add(point);
        }
        return points;
    }

    private StudyPortraitResponse.AiEntry ai(List<StudyPortraitResponse.Tag> tags,
                                             StudyPortraitResponse.Overview overview,
                                             SpaceChoice space) {
        StudyPortraitResponse.AiEntry ai = new StudyPortraitResponse.AiEntry();
        boolean hasRate = overview.getTaskCompletionRate() != null || overview.getReservationKeepRate() != null;
        if (tags.isEmpty() && !hasRate) {
            return ai;
        }
        StringBuilder question = new StringBuilder("请根据这些真实学习记录给下一步建议。");
        if (overview.getAvgFocusMinutes() != null) {
            question.append("近14天学习记录：有记录").append(overview.getStudiedDays())
                    .append("天，这些天平均").append(overview.getAvgFocusMinutes()).append("分钟。");
        }
        tags.stream().filter(item -> "TIME".equals(item.getDimension())).findFirst().ifPresent(tag ->
                question.append("近14天已关闭番茄钟：").append(tag.getLabel()).append("，").append(tag.getEvidence()).append("。"));
        if (overview.getUsualPeriod() != null) {
            question.append(overview.getUsualPeriodName()).append("为").append(overview.getUsualPeriod()).append("。");
        }
        if (overview.getTaskCompletionRate() != null) {
            question.append("任务完成").append(overview.getTaskDoneCount()).append("/")
                    .append(overview.getTaskTotalCount()).append("。");
        }
        if (overview.getReservationKeepRate() != null) {
            question.append("本人发起的预约履约").append(overview.getReservationKeptCount()).append("/")
                    .append(overview.getReservationSettledCount()).append("。");
        }
        if (space != null) {
            question.append(space.tag().getEvidence()).append("。");
        }
        question.append("请只根据这些事实给建议。");
        String text = question.toString();
        ai.setSuggestedQuestion(text.length() <= QUESTION_LIMIT ? text : text.substring(0, QUESTION_LIMIT));
        return ai;
    }

    private String emptyReason(List<StudyPortraitResponse.Tag> tags, StudyPortraitResponse.Overview overview) {
        if (!tags.isEmpty() || overview.getAvgFocusMinutes() != null || overview.getUsualPeriod() != null
                || overview.getTaskCompletionRate() != null || overview.getReservationKeepRate() != null) {
            return null;
        }
        return "正在积累学习记录";
    }

    private String title(List<StudyPortraitResponse.Tag> tags) {
        return tags.stream().filter(item -> "TIME".equals(item.getDimension())).findFirst()
                .map(tag -> switch (tag.getCode()) {
                    case "EVENING" -> "晚间型学习者";
                    case "MORNING" -> "晨间型学习者";
                    default -> "时段均衡型学习者";
                })
                .orElse(tags.isEmpty() ? null : "学习习惯形成中");
    }

    private String summaryOf(StudyPortraitResponse.Tag tag) {
        return switch (tag.getCode()) {
            case "EVENING" -> "近 14 天已关闭的番茄钟多开始于晚间。";
            case "MORNING" -> "近 14 天已关闭的番茄钟多开始于早晨。";
            case "BALANCED" -> "近 14 天已关闭的番茄钟没有集中在早晨或晚间。";
            case "STEADY" -> "近 14 天的学习记录显示多数日子都有学习。";
            case "SPRINT" -> "近 14 天的学习记录集中在少数几天，单日时长较高。";
            case "QUIET" -> "近 14 天的预约更常落在静音区域。";
            case "WINDOW" -> "近 14 天的预约更常选择靠窗座位。";
            case "POWER" -> "近 14 天的预约更常选择带电源的座位。";
            case "TASK_DRIVEN" -> "近 14 天新建的待办完成比例较高。";
            case "FLEXIBLE" -> "近 14 天新建的待办完成比例较低。";
            default -> "";
        };
    }

    private StudyPortraitResponse.Tag tag(String dimension, String code, String label, String evidence) {
        StudyPortraitResponse.Tag tag = new StudyPortraitResponse.Tag();
        tag.setDimension(dimension);
        tag.setCode(code);
        tag.setLabel(label);
        tag.setEvidence(evidence);
        return tag;
    }

    private BigDecimal rate(int numerator, int denominator) {
        if (denominator == 0) {
            return null;
        }
        return BigDecimal.valueOf(numerator).divide(BigDecimal.valueOf(denominator), 2, RoundingMode.HALF_UP);
    }

    private int roundMinutes(int sum, int days) {
        return BigDecimal.valueOf(sum).divide(BigDecimal.valueOf(days), 0, RoundingMode.HALF_UP).intValue();
    }

    private boolean atLeastPercent(int hit, int total, int percent) {
        return total > 0 && hit * 100L >= (long) total * percent;
    }

    private boolean belowPercent(int hit, int total, int percent) {
        return total > 0 && hit * 100L < (long) total * percent;
    }

    private boolean inWindow(LocalDate date, LocalDate start, LocalDate end) {
        return date != null && !date.isBefore(start) && !date.isAfter(end);
    }

    private boolean participates(Reservation reservation, String personId) {
        if (personId.equals(reservation.getPersonId())) {
            return true;
        }
        return reservation.getUserList() != null && reservation.getUserList().contains(personId);
    }

    private record SpaceOption(String code, String label, String insightCode, String place, int hit) {
    }

    private record SpaceChoice(StudyPortraitResponse.Tag tag, SpaceOption option, int sampleSize) {
    }

    private record SpaceVisit(Reservation reservation, Seat seat, StudyRoom room) {
    }
}
