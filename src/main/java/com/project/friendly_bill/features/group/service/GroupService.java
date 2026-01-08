package com.project.friendly_bill.features.group.service;

import com.project.friendly_bill.features.group.dto.CreateGroupRequest;
import com.project.friendly_bill.features.group.dto.GroupBalancesResponse;
import com.project.friendly_bill.features.group.dto.GroupResponse;
import com.project.friendly_bill.features.group.dto.GroupSummaryResponse;
import com.project.friendly_bill.features.group.dto.UpdateGroupRequest;

import java.util.List;
import java.util.UUID;

public interface GroupService {
    GroupResponse createGroup(String userEmail, CreateGroupRequest request);

    List<GroupResponse> getGroups(String userEmail);

    GroupResponse getGroup(String userEmail, UUID groupId);

    GroupResponse updateGroup(String userEmail, UUID groupId, UpdateGroupRequest request);

    void deleteGroup(String userEmail, UUID groupId);

    GroupSummaryResponse getGroupSummary(String userEmail, UUID groupId);

    GroupBalancesResponse getGroupBalances(String userEmail, UUID groupId);
}
