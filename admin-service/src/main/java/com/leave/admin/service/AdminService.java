
package com.leave.admin.service;

import java.util.List;

import com.leave.admin.dto.EmployeeResponse;
import com.leave.admin.dto.LeaveRecordResponse;

public interface AdminService {

    // Retrieve all employees
    List<EmployeeResponse> getAllEmployees();

    // Retrieve employee by ID
    EmployeeResponse getEmployeeById(Long employeeId);

    // Retrieve all leave requests
    List<LeaveRecordResponse> getAllLeaveRequests(String authorizationHeader);

    // Retrieve leave request by ID
    LeaveRecordResponse getLeaveRequestById(Long leaveId, String authorizationHeader);

    // Retrieve leave requests by status
    List<LeaveRecordResponse> getLeaveRequestsByStatus(
            String status, String authorizationHeader);

    // Retrieve leave requests by employee ID
    List<LeaveRecordResponse> getLeaveRequestsByEmployeeId(
            Long employeeId, String authorizationHeader);

    // Approve leave request and record audit log
    LeaveRecordResponse approveLeaveRequest(
            Long leaveId, Long adminUserId, String reason);

    // Reject leave request and record audit log
    LeaveRecordResponse rejectLeaveRequest(
            Long leaveId, Long adminUserId, String reason);
}
