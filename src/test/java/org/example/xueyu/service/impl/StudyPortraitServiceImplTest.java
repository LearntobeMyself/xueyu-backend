package org.example.xueyu.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.lang.reflect.Field;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudyPortraitServiceImplTest {

    private static final String ME = "2024091204005";
    private static final String OTHER = "2024091204999";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 10, 11, 18, 0);

    @Mock
    private StudyRecordMapper studyRecordMapper;
    @Mock
    private PomodoroMapper pomodoroMapper;
    @Mock
    private TodoMapper todoMapper;
    @Mock
    private ReservationMapper reservationMapper;
    @Mock
    private SeatMapper seatMapper;
    @Mock
    private StudyRoomMapper studyRoomMapper;
    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private StudyPortraitServiceImpl service;

    @BeforeEach
    void setUp() {
        initTables();
        service.setClock(Clock.fixed(NOW.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault()));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(ME, null, List.of()));
        User user = new User();
        user.setPersonId(ME);
        user.setConsecutiveDays(10);
        lenient().when(userMapper.selectByPersonId(ME)).thenReturn(user);
        lenient().when(studyRecordMapper.selectList(any())).thenReturn(List.of());
        lenient().when(pomodoroMapper.selectList(any())).thenReturn(List.of());
        lenient().when(todoMapper.selectList(any())).thenReturn(List.of());
        lenient().when(reservationMapper.selectList(any())).thenReturn(List.of());
        lenient().when(seatMapper.selectList(any())).thenReturn(List.of());
        lenient().when(studyRoomMapper.selectList(any())).thenReturn(List.of());
    }

    @AfterEach
    void clearSecurity() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void emptyPortraitDoesNotInventDemoNumbers() {
        StudyPortraitResponse response = service.getPortrait();

        assertEquals("正在积累学习记录", response.getEmptyReason());
        assertNull(response.getProfile().getTitle());
        assertNull(response.getOverview().getAvgFocusMinutes());
        assertNull(response.getOverview().getTaskCompletionRate());
        assertNull(response.getOverview().getReservationKeepRate());
        assertNull(response.getAi().getSuggestedQuestion());
        assertEquals(7, response.getRhythm().size());
        assertEquals(LocalDate.of(2026, 10, 5), response.getRhythm().get(0).getDate());
        assertEquals(LocalDate.of(2026, 10, 11), response.getRhythm().get(6).getDate());
        String text = response.toString();
        assertFalse(text.contains("108"));
        assertFalse(text.contains("76"));
        assertFalse(text.contains("92"));
    }

    @Test
    void twoStudyDaysKeepAverageAndRhythm() {
        when(studyRecordMapper.selectList(any())).thenReturn(List.of(
                record(ME, LocalDate.of(2026, 10, 10), 80),
                record(ME, LocalDate.of(2026, 10, 11), 100),
                record(OTHER, LocalDate.of(2026, 10, 11), 500)));

        StudyPortraitResponse response = service.getPortrait();

        assertNull(response.getEmptyReason());
        assertEquals(2, response.getOverview().getStudiedDays());
        assertEquals(90, response.getOverview().getAvgFocusMinutes());
        assertTrue(response.getProfile().getTags().stream().noneMatch(tag -> "HABIT".equals(tag.getDimension())));
        assertEquals(80, minutesOn(response, LocalDate.of(2026, 10, 10)));
        assertEquals(100, minutesOn(response, LocalDate.of(2026, 10, 11)));
        assertNull(response.getAi().getSuggestedQuestion());
    }

    @Test
    void zeroCompletionIsFlexibleAndTwoThirdsHasNoTaskTag() {
        when(todoMapper.selectList(any())).thenReturn(List.of(
                todo(1L, "IN_PROGRESS"), todo(2L, "IN_PROGRESS"), todo(3L, "IN_PROGRESS"),
                todo(4L, "IN_PROGRESS"), todo(5L, "IN_PROGRESS"), todo(6L, "IN_PROGRESS")));

        StudyPortraitResponse noneDone = service.getPortrait();
        assertEquals("0.00", noneDone.getOverview().getTaskCompletionRate().toPlainString());
        assertEquals("FLEXIBLE", tagCode(noneDone, "TASK"));

        when(todoMapper.selectList(any())).thenReturn(List.of(
                todo(1L, "DONE"), todo(2L, "DONE"), todo(3L, "IN_PROGRESS")));
        StudyPortraitResponse twoThirds = service.getPortrait();
        assertEquals("0.67", twoThirds.getOverview().getTaskCompletionRate().toPlainString());
        assertNull(tagCode(twoThirds, "TASK"));

        when(todoMapper.selectList(any())).thenReturn(List.of(todo(1L, "DONE")));
        StudyPortraitResponse single = service.getPortrait();
        assertEquals("1.00", single.getOverview().getTaskCompletionRate().toPlainString());
        assertNull(tagCode(single, "TASK"));
    }

    @Test
    void eveningPeriodUsesTwoHourBucketInsideEvening() {
        when(pomodoroMapper.selectList(any())).thenReturn(List.of(
                pomodoro(1, 19), pomodoro(2, 19), pomodoro(3, 19), pomodoro(4, 19), pomodoro(5, 19),
                pomodoro(6, 21), pomodoro(7, 21), pomodoro(8, 21),
                pomodoro(9, 10), pomodoro(10, 10), pomodoro(11, 10), pomodoro(12, 10)));

        StudyPortraitResponse response = service.getPortrait();

        assertEquals("EVENING", tagCode(response, "TIME"));
        assertEquals("晚间型学习者", response.getProfile().getTitle());
        assertEquals("18:00-20:00", response.getOverview().getUsualPeriod());
        assertEquals("晚间最常开始时段", response.getOverview().getUsualPeriodName());
        String insight = response.getInsights().get(0).getText();
        assertTrue(insight.contains("18:00–24:00 这 8 次"));
        assertTrue(insight.contains("18:00-20:00"));
        assertFalse(insight.contains("19:00-21:00"));
        assertFalse(response.toString().contains("19:00-21:00"));
    }

    @Test
    void hourEighteenBelongsToEveningBucket() {
        when(pomodoroMapper.selectList(any())).thenReturn(List.of(
                pomodoro(1, 18), pomodoro(2, 18), pomodoro(3, 18), pomodoro(4, 18), pomodoro(5, 18),
                pomodoro(6, 10), pomodoro(7, 10), pomodoro(8, 10), pomodoro(9, 10)));

        StudyPortraitResponse response = service.getPortrait();

        assertEquals("EVENING", tagCode(response, "TIME"));
        assertEquals("18:00-20:00", response.getOverview().getUsualPeriod());
        assertFalse(response.getInsights().get(0).getText().contains("16:00-18:00"));
    }

    @Test
    void globalAfternoonModeDoesNotRenameEveningPeriod() {
        when(pomodoroMapper.selectList(any())).thenReturn(List.of(
                pomodoro(1, 16), pomodoro(2, 16), pomodoro(3, 16),
                pomodoro(4, 16), pomodoro(5, 16), pomodoro(6, 16),
                pomodoro(7, 18), pomodoro(8, 18), pomodoro(9, 18), pomodoro(10, 18),
                pomodoro(11, 22), pomodoro(12, 22)));

        StudyPortraitResponse response = service.getPortrait();

        assertEquals("EVENING", tagCode(response, "TIME"));
        assertEquals("18:00-20:00", response.getOverview().getUsualPeriod());
        assertEquals("晚间最常开始时段", response.getOverview().getUsualPeriodName());
    }

    @Test
    void earlyMorningStaysInItsOwnBucket() {
        when(pomodoroMapper.selectList(any())).thenReturn(List.of(
                pomodoro(1, 2), pomodoro(2, 2), pomodoro(3, 2)));

        StudyPortraitResponse response = service.getPortrait();

        assertEquals("02:00-04:00", response.getOverview().getUsualPeriod());
        assertEquals("最常学习时段", response.getOverview().getUsualPeriodName());
        assertNull(tagCode(response, "TIME"));
    }

    @Test
    void fulfillmentCountsReachedEndWithoutWaitingForNoShowStatus() {
        when(reservationMapper.selectList(any())).thenReturn(List.of(
                reservation(1L, ME, LocalTime.of(18, 0), "未开始", null),
                reservation(2L, ME, LocalTime.of(17, 0), "未开始", null),
                reservation(3L, ME, LocalTime.of(12, 0), "已取消", null),
                reservation(4L, ME, LocalTime.of(9, 0), "已结束", NOW.minusHours(2))));

        StudyPortraitResponse response = service.getPortrait();

        assertEquals(3, response.getOverview().getReservationSettledCount());
        assertEquals(1, response.getOverview().getReservationKeptCount());
        assertEquals("0.33", response.getOverview().getReservationKeepRate().toPlainString());
    }

    @Test
    void staleConsecutiveDaysDoNotCreateSteadyTag() {
        when(studyRecordMapper.selectList(any())).thenReturn(List.of(
                record(ME, LocalDate.of(2026, 10, 1), 30),
                record(ME, LocalDate.of(2026, 10, 3), 30),
                record(ME, LocalDate.of(2026, 10, 5), 30)));

        StudyPortraitResponse response = service.getPortrait();

        assertNull(tagCode(response, "HABIT"));
    }

    @Test
    void futureSilentReservationsCreateSpaceTagWithoutKeepRate() {
        when(reservationMapper.selectList(any())).thenReturn(List.of(
                reservation(1L, ME, LocalTime.of(20, 0), "未开始", null),
                reservation(2L, ME, LocalTime.of(20, 0), "未开始", null),
                reservation(3L, ME, LocalTime.of(20, 0), "未开始", null),
                reservation(4L, ME, LocalTime.of(20, 0), "未开始", null),
                reservation(5L, ME, LocalTime.of(20, 0), "未开始", null)));
        when(seatMapper.selectList(any())).thenReturn(List.of(
                seat(1, 1), seat(2, 1), seat(3, 1), seat(4, 1), seat(5, 1)));
        when(studyRoomMapper.selectList(any())).thenReturn(List.of(room(1, "SILENT")));

        StudyPortraitResponse response = service.getPortrait();

        assertNull(response.getEmptyReason());
        assertEquals("QUIET", tagCode(response, "SPACE"));
        assertNull(response.getOverview().getReservationKeepRate());
        assertEquals(0, response.getOverview().getReservationSettledCount());
    }

    @Test
    void companionReservationCountsForSpaceButNotFulfillment() {
        Reservation companion = reservation(5L, OTHER, LocalTime.of(20, 0), "未开始", null);
        companion.setUserList("[\"" + ME + "\"]");
        when(reservationMapper.selectList(any())).thenReturn(List.of(
                reservation(1L, ME, LocalTime.of(20, 0), "未开始", null),
                reservation(2L, ME, LocalTime.of(20, 0), "未开始", null),
                reservation(3L, ME, LocalTime.of(20, 0), "未开始", null),
                reservation(4L, ME, LocalTime.of(20, 0), "未开始", null),
                companion,
                reservation(6L, OTHER, LocalTime.of(9, 0), "已爽约", null)));
        when(seatMapper.selectList(any())).thenReturn(List.of(
                seat(1, 1), seat(2, 1), seat(3, 1), seat(4, 1), seat(5, 1), seat(6, 1)));
        when(studyRoomMapper.selectList(any())).thenReturn(List.of(room(1, "SILENT")));

        StudyPortraitResponse response = service.getPortrait();

        assertEquals("QUIET", tagCode(response, "SPACE"));
        assertEquals(0, response.getOverview().getReservationSettledCount());
        assertTrue(response.getProfile().getTags().stream()
                .filter(tag -> "SPACE".equals(tag.getDimension()))
                .anyMatch(tag -> tag.getEvidence().contains("5")));
    }

    @Test
    void missingSeatsAreDroppedBeforeTakingTenAndShortSamplesUseActualSize() {
        List<Reservation> reservations = new java.util.ArrayList<>();
        List<Seat> seats = new java.util.ArrayList<>();
        for (int id = 1; id <= 12; id++) {
            Reservation reservation = reservation(id, ME, LocalTime.of(20, 0), "未开始", null);
            reservation.setReserveDate(LocalDate.of(2026, 10, 11));
            reservations.add(reservation);
            if (id <= 10) {
                seats.add(seat(id, id <= 7 ? 1 : 2));
            }
        }
        when(reservationMapper.selectList(any())).thenReturn(reservations);
        when(seatMapper.selectList(any())).thenReturn(seats);
        when(studyRoomMapper.selectList(any())).thenReturn(List.of(room(1, "SILENT"), room(2, "COMPUTER")));

        StudyPortraitResponse ten = service.getPortrait();
        assertEquals("QUIET", tagCode(ten, "SPACE"));
        assertTrue(ten.getInsights().get(0).getText().contains("7"));
        assertTrue(ten.getInsights().get(0).getText().contains("10"));

        when(reservationMapper.selectList(any())).thenReturn(List.of(
                reservation(1L, ME, LocalTime.of(20, 0), "未开始", null),
                reservation(2L, ME, LocalTime.of(20, 0), "未开始", null),
                reservation(3L, ME, LocalTime.of(20, 0), "未开始", null),
                reservation(4L, ME, LocalTime.of(20, 0), "未开始", null),
                reservation(5L, ME, LocalTime.of(20, 0), "未开始", null),
                reservation(6L, ME, LocalTime.of(19, 0), "未开始", null),
                reservation(7L, ME, LocalTime.of(19, 0), "未开始", null)));
        when(seatMapper.selectList(any())).thenReturn(List.of(
                seat(1, 1), seat(2, 1), seat(3, 1), seat(4, 1), seat(5, 1), seat(6, 2), seat(7, 2)));
        StudyPortraitResponse seven = service.getPortrait();
        assertEquals("QUIET", tagCode(seven, "SPACE"));
        assertTrue(seven.getProfile().getTags().stream()
                .filter(tag -> "QUIET".equals(tag.getCode()))
                .anyMatch(tag -> tag.getEvidence().contains("5") && tag.getEvidence().contains("7")));
        assertFalse(seven.getInsights().get(0).getEvidence().equals("5/10"));
    }

    @Test
    void portraitServiceDoesNotDependOnKafka() {
        for (Field field : StudyPortraitServiceImpl.class.getDeclaredFields()) {
            assertFalse(field.getType().getName().toLowerCase().contains("kafka"));
        }
    }

    private int minutesOn(StudyPortraitResponse response, LocalDate date) {
        return response.getRhythm().stream()
                .filter(point -> date.equals(point.getDate()))
                .findFirst()
                .orElseThrow()
                .getFocusMinutes();
    }

    private String tagCode(StudyPortraitResponse response, String dimension) {
        return response.getProfile().getTags().stream()
                .filter(tag -> dimension.equals(tag.getDimension()))
                .map(StudyPortraitResponse.Tag::getCode)
                .findFirst()
                .orElse(null);
    }

    private StudyRecord record(String personId, LocalDate date, int minutes) {
        StudyRecord record = new StudyRecord();
        record.setPersonId(personId);
        record.setStudyDate(date);
        record.setDuration(minutes);
        return record;
    }

    private Pomodoro pomodoro(long id, int hour) {
        Pomodoro pomodoro = new Pomodoro();
        pomodoro.setId(id);
        pomodoro.setPersonId(ME);
        pomodoro.setStartTime(LocalDateTime.of(2026, 10, 11, hour, 0));
        pomodoro.setCloseTime(LocalDateTime.of(2026, 10, 11, hour, 25));
        return pomodoro;
    }

    private Todo todo(long id, String status) {
        Todo todo = new Todo();
        todo.setId(id);
        todo.setPersonId(ME);
        todo.setStatus(status);
        todo.setCreateTime(NOW.minusDays(1));
        return todo;
    }

    private Reservation reservation(long id, String personId, LocalTime end, String status, LocalDateTime checkIn) {
        Reservation reservation = new Reservation();
        reservation.setId(id);
        reservation.setPersonId(personId);
        reservation.setSeatId((int) id);
        reservation.setReserveDate(LocalDate.of(2026, 10, 11));
        reservation.setStartTime(LocalTime.of(8, 0));
        reservation.setEndTime(end);
        reservation.setStatus(status);
        reservation.setCheckInTime(checkIn);
        reservation.setUserList("[\"" + personId + "\"]");
        return reservation;
    }

    private Seat seat(int id, int roomId) {
        Seat seat = new Seat();
        seat.setId(id);
        seat.setRoomId(roomId);
        seat.setHasWindow(0);
        seat.setHasPower(0);
        return seat;
    }

    private StudyRoom room(int id, String roomType) {
        StudyRoom room = new StudyRoom();
        room.setId(id);
        room.setRoomType(roomType);
        return room;
    }

    private void initTables() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, StudyRecord.class);
        TableInfoHelper.initTableInfo(assistant, Pomodoro.class);
        TableInfoHelper.initTableInfo(assistant, Todo.class);
        TableInfoHelper.initTableInfo(assistant, Reservation.class);
        TableInfoHelper.initTableInfo(assistant, Seat.class);
        TableInfoHelper.initTableInfo(assistant, StudyRoom.class);
    }
}
