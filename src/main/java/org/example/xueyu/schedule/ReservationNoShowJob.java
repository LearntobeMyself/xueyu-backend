package org.example.xueyu.schedule;

import lombok.extern.slf4j.Slf4j;
import org.example.xueyu.service.impl.ReservationNoShowService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Slf4j
@Component
public class ReservationNoShowJob {

    private final ReservationNoShowService reservationNoShowService;

    public ReservationNoShowJob(ReservationNoShowService reservationNoShowService) {
        this.reservationNoShowService = reservationNoShowService;
    }

    @Scheduled(fixedDelayString = "${xueyu.appointment.no-show-scan-ms:60000}")
    public void scanExpiredNoShows() {
        for (Long reserveId : reservationNoShowService.findDueReservationIds(LocalDateTime.now())) {
            try {
                reservationNoShowService.markExpired(reserveId);
            } catch (RuntimeException exception) {
                log.warn("自动标记爽约失败 - ReservationId: {}, 原因: {}", reserveId, exception.getMessage());
            }
        }
    }
}
