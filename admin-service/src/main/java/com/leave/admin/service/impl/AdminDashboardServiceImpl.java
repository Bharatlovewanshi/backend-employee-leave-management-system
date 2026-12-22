package com.leave.admin.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;

import com.leave.admin.dto.AdminDashboardResponse;
import com.leave.admin.dto.LeaveRecordResponse;
import com.leave.admin.repository.ManagerRepository;
import com.leave.admin.service.AdminDashboardService;
import com.leave.admin.service.AdminService;

@Service
public class AdminDashboardServiceImpl implements AdminDashboardService {

    private final AdminService adminService;
    private final ManagerRepository managerRepository;

    public AdminDashboardServiceImpl(
            AdminService adminService,
            ManagerRepository managerRepository) {

        this.adminService = adminService;
        this.managerRepository = managerRepository;
    }

    @Override
    public AdminDashboardResponse getDashboardSummary(String authorizationHeader) {
        long totalEmployees = adminService.getAllEmployees().size();
        long totalManagers = managerRepository.count();

        List<LeaveRecordResponse> leaves =
                adminService.getAllLeaveRequests(authorizationHeader);

        long totalLeaveRequests = leaves.size();
        long approvedLeaves = leaves.stream()
                .filter(l -> "APPROVED".equalsIgnoreCase(l.getStatus()))
                .count();
        long pendingLeaves = leaves.stream()
                .filter(l -> "PENDING".equalsIgnoreCase(l.getStatus()))
                .count();
        long rejectedLeaves = leaves.stream()
                .filter(l -> "REJECTED".equalsIgnoreCase(l.getStatus()))
                .count();
        long cancelledLeaves = leaves.stream()
                .filter(l -> "CANCELLED".equalsIgnoreCase(l.getStatus()))
                .count();

        return new AdminDashboardResponse(
                totalEmployees,
                totalManagers,
                totalLeaveRequests,
                approvedLeaves,
                pendingLeaves,
                rejectedLeaves,
                cancelledLeaves
        );
    }
}
