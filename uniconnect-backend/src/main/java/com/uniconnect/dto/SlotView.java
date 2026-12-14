package com.uniconnect.dto;

import java.time.LocalDateTime;

/** An open time slot. slotId is the public id to send back when reserving, for example "SLOT0042". */
public record SlotView(String slotId, LocalDateTime startsAt, String date, String timeWindow) {
}
