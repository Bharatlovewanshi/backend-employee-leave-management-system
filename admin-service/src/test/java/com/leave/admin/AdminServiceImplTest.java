package com.leave.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.leave.admin.client.LeaveServiceClient;
import com.leave.admin.dto.EmployeeResponse;
import com.leave.admin.dto.LeaveRecordResponse;
import com.leave.admin.entity.Employee;
import com.leave.admin.exception.AdminOperationException;
import com.leave.admin.repository.EmployeeRepository;
import com.leave.admin.service.impl.AdminServiceImpl;

@ExtendWith(MockitoExtension.class)
class AdminServiceImplTest {

    private static final String AUTHORIZATION = "Bearer admin-token";

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private LeaveServiceClient leaveServiceClient;

    @InjectMocks
    private AdminServiceImpl adminService;

    private Employee employee;
    private LeaveRecordResponse approvedLeave;

    @BeforeEach
    void setUp() {
        employee = new Employee();
        employee.setEmployeeId(1001L);
        employee.setEmployeeName("Anjali");
        employee.setEmail("anjali@gmail.com");
        employee.setDesignation("Developer");
        employee.setManagerId(null);

        approvedLeave = new LeaveRecordResponse(
                501L, 1001L, "Anjali", "CASUAL",
                null, null, "Personal work", "APPROVED");
    }

    @Test
    void testGetAllEmployees() {
        when(employeeRepository.findAll()).thenReturn(List.of(employee));

        List<EmployeeResponse> employees = adminService.getAllEmployees();

        assertEquals(1, employees.size());
        assertEquals("Anjali", employees.get(0).getEmployeeName());
    }

    @Test
    void testGetEmployeeById() {
        when(employeeRepository.findById(1001L)).thenReturn(Optional.of(employee));

        EmployeeResponse response = adminService.getEmployeeById(1001L);

        assertNotNull(response);
        assertEquals("Anjali", response.getEmployeeName());
        assertEquals(1001L, response.getEmployeeId());
    }

    @Test
    void testGetEmployeeByInvalidId() {
        when(employeeRepository.findById(9999L)).thenReturn(Optional.empty());

        assertThrows(AdminOperationException.class,
                () -> adminService.getEmployeeById(9999L));
    }

    @Test
    void testGetApprovedLeavesForwardsAuthorization() {
        when(leaveServiceClient.getApprovedLeaves(AUTHORIZATION))
                .thenReturn(List.of(approvedLeave));

        List<LeaveRecordResponse> leaves =
                adminService.getAllLeaveRequests(AUTHORIZATION);

        assertEquals(List.of(approvedLeave), leaves);
        verify(leaveServiceClient).getApprovedLeaves(AUTHORIZATION);
    }

    @Test
    void testFiltersApprovedLeavesByStatus() {
        when(leaveServiceClient.getApprovedLeaves(AUTHORIZATION))
                .thenReturn(List.of(approvedLeave));

        List<LeaveRecordResponse> leaves =
                adminService.getLeaveRequestsByStatus("APPROVED", AUTHORIZATION);

        assertEquals(List.of(approvedLeave), leaves);
    }

    @Test
    void testFiltersApprovedLeavesByEmployee() {
        when(leaveServiceClient.getApprovedLeaves(AUTHORIZATION))
                .thenReturn(List.of(approvedLeave));

        List<LeaveRecordResponse> leaves =
                adminService.getLeaveRequestsByEmployeeId(1001L, AUTHORIZATION);

        assertEquals(List.of(approvedLeave), leaves);
    }

    @Test
    void testFindsApprovedLeaveById() {
        when(leaveServiceClient.getApprovedLeaves(AUTHORIZATION))
                .thenReturn(List.of(approvedLeave));

        LeaveRecordResponse response =
                adminService.getLeaveRequestById(501L, AUTHORIZATION);

        assertEquals(501L, response.getLeaveId());
    }

    @Test
    void testMissingApprovedLeaveById() {
        when(leaveServiceClient.getApprovedLeaves(AUTHORIZATION))
                .thenReturn(List.of(approvedLeave));

        assertThrows(AdminOperationException.class,
                () -> adminService.getLeaveRequestById(999L, AUTHORIZATION));
    }
}
