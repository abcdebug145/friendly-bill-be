package com.project.friendly_bill.features.settlement.service;

import com.project.friendly_bill.features.settlement.dto.CreateSettlementRequest;
import com.project.friendly_bill.features.settlement.dto.SettlementResponse;

import java.util.List;
import java.util.UUID;

public interface SettlementService {
    SettlementResponse create(String userEmail, UUID groupId, CreateSettlementRequest request);

    List<SettlementResponse> list(String userEmail, UUID groupId);

    SettlementResponse markCompleted(String userEmail, UUID groupId, UUID settlementId);

    SettlementResponse cancel(String userEmail, UUID groupId, UUID settlementId);
}
