package com.uniconnect.dto;

import java.util.List;

public record AvailableSlotsResponse(DepartmentDetails department, List<SlotView> slots) {
}
