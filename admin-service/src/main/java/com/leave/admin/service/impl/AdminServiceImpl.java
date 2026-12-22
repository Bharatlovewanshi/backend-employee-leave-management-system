package com.leave.admin.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.leave.admin.client.EmployeeServiceClient;
import com.leave.admin.dto.EmployeeResponse;
import com.leave.admin.dto.LeaveRecordResponse;
import com.leave.admin.entity.AuditLog;
import com.leave.admin.enums.AuditAction;
import com.leave.admin.exception.AdminOperationException;
import com.leave.admin.repository.EmployeeRepository;
import com.leave.admin.service.AdminService;
import com.leave.admin.service.AuditLogService;

@Service
public class AdminServiceImpl implements AdminService {

    private final EmployeeRepository employeeRepository;
    private final EmployeeServiceClient employeeServiceClient;
    private final AuditLogService auditLogService;

    public AdminServiceImpl(
            EmployeeRepository employeeRepository,
            EmployeeServiceClient employeeServiceClient,
            AuditLogService auditLogService) {
        this.employeeRepository = employeeRepository;
        this.employeeServiceClient = employeeServiceClient;
        this.auditLogService = auditLogService;
    }

    // Retrieve all employees from admin_db and/or Employee Service
    @Override
    @Transactional(readOnly = true)
    public List<EmployeeResponse> getAllEmployees() {
        List<EmployeeResponse> localEmployees = employeeRepository.findAll()
                .stream()
                .map(employee -> new EmployeeResponse(
                        employee.getEmployeeId(),
                        employee.getEmployeeName(),
                        employee.getEmail(),
                        employee.getDesignation(),
                        employee.getManagerId()
                ))
                .toList();

        if (!localEmployees.isEmpty()) {
            return localEmployees;
        }

        try {
            List<EmployeeResponse> remoteEmployees = employeeServiceClient.getAllEmployees();
            if (remoteEmployees != null) {
                return remoteEmployees;
            }
        } catch (Exception ignored) {
            // Fallback to empty list if Employee Service is not running
        }

        return localEmployees;
    }

    // Retrieve employee by ID from database
    @Override
    @Transactional(readOnly = true)
    public EmployeeResponse getEmployeeById(Long employeeId) {
        return getAllEmployees().stream()
                .filter(emp -> employeeId.equals(emp.getEmployeeId()))
                .findFirst()
                .orElseThrow(() -> new AdminOperationException(
                        "Employee not found with ID: " + employeeId
                ));
    }

    // Retrieve all real leave requests from Employee Service
    @Override
    public List<LeaveRecordResponse> getAllLeaveRequests(
            String authorizationHeader) {
        try {
            return employeeServiceClient.getAllLeaves(null);
        } catch (Exception ex) {
            return List.of();
        }
    }

    // Retrieve leave requests by status
    @Override
    public List<LeaveRecordResponse> getLeaveRequestsByStatus(
            String status, String authorizationHeader) {

        if (status == null || status.isBlank()) {
            throw new AdminOperationException(
                    "Leave status is required");
        }

        return employeeServiceClient.getAllLeaves(status);
    }

    // Retrieve leave requests by employee ID
    @Override
    public List<LeaveRecordResponse> getLeaveRequestsByEmployeeId(
            Long employeeId, String authorizationHeader) {

        if (employeeId == null) {
            throw new AdminOperationException(
                    "Employee ID is required");
        }

        return employeeServiceClient.getLeavesByEmployeeId(employeeId);
    }

    // Retrieve a leave request by ID
    @Override
    public LeaveRecordResponse getLeaveRequestById(
            Long leaveId, String authorizationHeader) {
        LeaveRecordResponse leave = employeeServiceClient.getLeaveById(leaveId);
        if (leave == null) {
            throw new AdminOperationException(
                    "Leave request not found with ID: " + leaveId);
        }
        return leave;
    }

    // Approve leave request and record audit log
    @Override
    public LeaveRecordResponse approveLeaveRequest(
            Long leaveId, Long adminUserId, String reason) {
        LeaveRecordResponse existing = employeeServiceClient.getLeaveById(leaveId);
        String oldStatus = existing != null ? existing.getStatus() : "UNKNOWN";

        LeaveRecordResponse updated = employeeServiceClient.approveLeave(leaveId);

        AuditLog log = new AuditLog();
        log.setAdminUserId(adminUserId);
        log.setAction(AuditAction.UPDATE);
        log.setEntityType("LEAVE_REQUEST");
        log.setEntityReference(leaveId);
        log.setOldValue(oldStatus);
        log.setNewValue("APPROVED");
        log.setReason(reason);
        auditLogService.createAuditLog(log);

        return updated;
    }

    // Reject leave request and record audit log
    @Override
    public LeaveRecordResponse rejectLeaveRequest(
            Long leaveId, Long adminUserId, String reason) {
        LeaveRecordResponse existing = employeeServiceClient.getLeaveById(leaveId);
        String oldStatus = existing != null ? existing.getStatus() : "UNKNOWN";

        LeaveRecordResponse updated = employeeServiceClient.rejectLeave(leaveId);

        AuditLog log = new AuditLog();
        log.setAdminUserId(adminUserId);
        log.setAction(AuditAction.UPDATE);
        log.setEntityType("LEAVE_REQUEST");
        log.setEntityReference(leaveId);
        log.setOldValue(oldStatus);
        log.setNewValue("REJECTED");
        log.setReason(reason);
        auditLogService.createAuditLog(log);

        return updated;
    }
}
