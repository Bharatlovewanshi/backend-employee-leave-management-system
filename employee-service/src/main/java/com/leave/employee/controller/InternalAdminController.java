package com.leave.employee.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.leave.employee.dto.response.EmployeeResponse;
import com.leave.employee.dto.response.LeaveResponse;
import com.leave.employee.enums.LeaveStatus;
import com.leave.employee.service.EmployeeService;
import com.leave.employee.service.LeaveService;

@RestController
@RequestMapping("/api/internal")
public class InternalAdminController {

    private final LeaveService leaveService;
    private final EmployeeService employeeService;

    public InternalAdminController(
            LeaveService leaveService,
            EmployeeService employeeService) {
        this.leaveService = leaveService;
        this.employeeService = employeeService;
    }

    @GetMapping("/leaves")
    public ResponseEntity<List<LeaveResponse>> getAllLeaves(
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(leaveService.getAllLeaves(status));
    }

    @GetMapping("/leaves/employee/{employeeId}")
    public ResponseEntity<List<LeaveResponse>> getLeavesByEmployee(
            @PathVariable Long employeeId) {
        return ResponseEntity.ok(leaveService.getLeavesByEmployeeId(employeeId));
    }

    @GetMapping("/leaves/{leaveId}")
    public ResponseEntity<LeaveResponse> getLeaveById(
            @PathVariable Long leaveId) {
        return ResponseEntity.ok(leaveService.getLeaveByIdInternal(leaveId));
    }

    @PutMapping("/leaves/{leaveId}/approve")
    public ResponseEntity<LeaveResponse> approveLeave(
            @PathVariable Long leaveId) {
        return ResponseEntity.ok(
                leaveService.updateLeaveStatusByAdmin(leaveId, LeaveStatus.APPROVED));
    }

    @PutMapping("/leaves/{leaveId}/reject")
    public ResponseEntity<LeaveResponse> rejectLeave(
            @PathVariable Long leaveId) {
        return ResponseEntity.ok(
                leaveService.updateLeaveStatusByAdmin(leaveId, LeaveStatus.REJECTED));
    }

    @GetMapping("/employees")
    public ResponseEntity<List<EmployeeResponse>> getAllEmployees() {
        return ResponseEntity.ok(employeeService.getAllEmployees());
    }

    @GetMapping("/employees/{id}")
    public ResponseEntity<EmployeeResponse> getEmployeeById(
            @PathVariable Long id) {
        return ResponseEntity.ok(employeeService.getEmployeeResponseById(id));
    }

    @PutMapping("/employees/assign-manager")
    public ResponseEntity<Void> assignManager(
            @RequestBody Map<String, String> payload) {
        leaveService.assignManagerToEmployee(
                payload.get("employeeEmail"),
                payload.get("managerEmail"));
        return ResponseEntity.noContent().build();
    }
}
