package com.project.friendly_bill.features.group.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class GroupBalancesResponse {
    private List<BalanceResponse> balances;
    private List<DebtEdgeResponse> debts;
}
