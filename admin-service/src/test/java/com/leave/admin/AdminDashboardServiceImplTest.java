package com.leave.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.leave.admin.dto.AdminDashboardResponse;
import com.leave.admin.dto.EmployeeResponse;
import com.leave.admin.dto.LeaveRecordResponse;
import com.leave.admin.repository.ManagerRepository;
import com.leave.admin.service.AdminService;
import com.leave.admin.service.impl.AdminDashboardServiceImpl;

@ExtendWith(MockitoExtension.class)
class AdminDashboardServiceImplTest {

    private static final String AUTHORIZATION = "Bearer admin-token";

    @Mock
    private AdminService adminService;

    @Mock
    private ManagerRepository managerRepository;

    @InjectMocks
    private AdminDashboardServiceImpl dashboardService;

    @BeforeEach
    void setUp() {
        when(adminService.getAllEmployees()).thenReturn(List.of(
                new EmployeeResponse(1001L, "Anjali", "anjali@gmail.com", "Developer", null),
                new EmployeeResponse(1002L, "Rahul", "rahul@gmail.com", "Tester", null)));
        when(adminService.getAllLeaveRequests(AUTHORIZATION)).thenReturn(List.of(
                new LeaveRecordResponse(
                        501L, 1001L, "Anjali", "CASUAL",
                        null, null, "Personal work", "APPROVED")));
        when(managerRepository.count()).thenReturn(1L);
    }

    @Test
    void testDashboardSummaryUsesLiveApprovedLeaveCount() {
        AdminDashboardResponse response =
                dashboardService.getDashboardSummary(AUTHORIZATION);

        assertNotNull(response);
        assertEquals(2, response.getTotalEmployees());
        assertEquals(1, response.getTotalManagers());
        assertEquals(1, response.getApprovedLeaves());
    }
}
