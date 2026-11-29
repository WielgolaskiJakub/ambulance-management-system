package pl.jakub.ambulancemanagement.recovery.dto;

import pl.jakub.ambulancemanagement.shifts.model.Shift;

import java.time.LocalDateTime;

public record RecoveryShiftSummaryResponse(
        Long shiftId,
        String driverFullName,
        LocalDateTime startTime,
        LocalDateTime endTime
) {
    public static RecoveryShiftSummaryResponse fromEntity(Shift shift){
        var driver = shift.getDriver();

        return new RecoveryShiftSummaryResponse(
                shift.getId(),
                driver.getFirstName() + " " + driver.getLastName(),
                shift.getStartTime(),
                shift.getEndTime()
        );
    }
}
