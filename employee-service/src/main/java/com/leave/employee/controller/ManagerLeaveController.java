package com.leave.employee.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.leave.employee.dto.response.PendingLeaveResponse;
import com.leave.employee.service.LeaveService;

@RestController
@RequestMapping("/api/manager/leaves")
public class ManagerLeaveController {

    private final LeaveService leaveService;

    public ManagerLeaveController(LeaveService leaveService) {
        this.leaveService = leaveService;
    }

    @GetMapping("/pending")
    public ResponseEntity<List<PendingLeaveResponse>> getPendingLeaves(
            Authentication authentication) {
        return ResponseEntity.ok(
                leaveService.getPendingLeavesForManager(authentication.getName()));
    }

    @PatchMapping("/{leaveId}/decision")
    public ResponseEntity<PendingLeaveResponse> decideLeave(
            @PathVariable Long leaveId,
            @RequestParam String decision,
            Authentication authentication) {
        return ResponseEntity.ok(
                leaveService.decideLeaveByManager(
                        leaveId, decision, authentication.getName()));
    }

    @GetMapping("/{leaveId}")
    public ResponseEntity<PendingLeaveResponse> getLeaveDetails(
            @PathVariable Long leaveId) {
        return ResponseEntity.ok(
                leaveService.getLeaveDetailsForManager(leaveId));
    }
}
