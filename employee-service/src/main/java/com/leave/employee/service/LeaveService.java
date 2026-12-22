
package com.leave.employee.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.leave.employee.dto.request.LeaveApplicationRequest;
import com.leave.employee.dto.response.LeaveResponse;
import com.leave.employee.dto.response.LeaveSummaryResponse;
import com.leave.employee.dto.response.PendingLeaveResponse;
import com.leave.employee.entity.Employee;
import com.leave.employee.entity.LeaveApplication;
import com.leave.employee.enums.LeaveStatus;
import com.leave.employee.repository.EmployeeRepository;
import com.leave.employee.repository.LeaveRepository;

@Service
@Transactional
public class LeaveService {

    private final LeaveRepository leaveRepository;
    private final EmployeeRepository employeeRepository;

    public LeaveService(LeaveRepository leaveRepository,
            EmployeeRepository employeeRepository) {
        this.leaveRepository = leaveRepository;
        this.employeeRepository = employeeRepository;
    }

    private Employee getAuthenticatedEmployee(String email) {
        return employeeRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Employee profile not found"));
    }

    public LeaveResponse applyLeave(String email,
            LeaveApplicationRequest request) {

        Employee employee = getAuthenticatedEmployee(email);

        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "End date cannot be before start date");
        }

        LeaveApplication leave = new LeaveApplication();
        leave.setEmployee(employee);
        leave.setLeaveType(request.getLeaveType());
        leave.setStartDate(request.getStartDate());
        leave.setEndDate(request.getEndDate());
        leave.setReason(request.getReason());
        leave.setStatus(LeaveStatus.PENDING);

        LeaveApplication savedLeave = leaveRepository.save(leave);

        return convertToResponse(savedLeave);
    }

    @Transactional(readOnly = true)
    public List<LeaveResponse> getMyLeaveHistory(String email) {

        Employee employee = getAuthenticatedEmployee(email);

        return leaveRepository
                .findByEmployee_IdOrderByAppliedAtDesc(employee.getId())
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public LeaveResponse getLeaveDetails(String email, Long leaveId) {

        Employee employee = getAuthenticatedEmployee(email);

        LeaveApplication leave = leaveRepository
                .findByIdAndEmployee_Id(leaveId, employee.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Leave application not found"));

        return convertToResponse(leave);
    }

    public LeaveResponse cancelLeave(String email, Long leaveId) {

        Employee employee = getAuthenticatedEmployee(email);

        LeaveApplication leave = leaveRepository
                .findByIdAndEmployee_Id(leaveId, employee.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Leave application not found"));

        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only pending leave applications can be cancelled");
        }

        leave.setStatus(LeaveStatus.CANCELLED);

        LeaveApplication updatedLeave = leaveRepository.save(leave);

        return convertToResponse(updatedLeave);
    }

    @Transactional(readOnly = true)
    public LeaveSummaryResponse getLeaveSummary(String email) {

        Employee employee = getAuthenticatedEmployee(email);
        Long employeeId = employee.getId();

        long total = leaveRepository.countByEmployee_Id(employeeId);
        long pending = leaveRepository.countByEmployee_IdAndStatus(
                employeeId, LeaveStatus.PENDING);
        long approved = leaveRepository.countByEmployee_IdAndStatus(
                employeeId, LeaveStatus.APPROVED);
        long rejected = leaveRepository.countByEmployee_IdAndStatus(
                employeeId, LeaveStatus.REJECTED);
        long cancelled = leaveRepository.countByEmployee_IdAndStatus(
                employeeId, LeaveStatus.CANCELLED);

        return new LeaveSummaryResponse(
                total, pending, approved, rejected, cancelled);
    }

    @Transactional(readOnly = true)
    public List<LeaveResponse> getAllLeaves(String status) {
        List<LeaveApplication> leaves;
        if (status != null && !status.isBlank()) {
            LeaveStatus parsedStatus;
            try {
                parsedStatus = LeaveStatus.valueOf(status.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Invalid leave status: " + status);
            }
            leaves = leaveRepository.findByStatusOrderByAppliedAtDesc(parsedStatus);
        } else {
            leaves = leaveRepository.findAllByOrderByAppliedAtDesc();
        }
        return leaves.stream().map(this::convertToResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveResponse> getLeavesByEmployeeId(Long employeeId) {
        return leaveRepository.findByEmployee_IdOrderByAppliedAtDesc(employeeId)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public LeaveResponse getLeaveByIdInternal(Long leaveId) {
        LeaveApplication leave = leaveRepository.findById(leaveId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Leave application not found"));
        return convertToResponse(leave);
    }

    public LeaveResponse updateLeaveStatusByAdmin(Long leaveId, LeaveStatus newStatus) {
        LeaveApplication leave = leaveRepository.findById(leaveId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Leave application not found"));
        leave.setStatus(newStatus);
        LeaveApplication saved = leaveRepository.save(leave);
        return convertToResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<PendingLeaveResponse> getPendingLeavesForManager(String managerEmail) {
        return leaveRepository
                .findByStatusAndEmployee_ManagerEmailIgnoreCaseOrderByAppliedAtDesc(
                        LeaveStatus.PENDING, managerEmail)
                .stream()
                .map(this::convertToPendingResponse)
                .toList();
    }

    public PendingLeaveResponse decideLeaveByManager(
            Long leaveId, String decision, String managerEmail) {
        LeaveApplication leave = leaveRepository.findById(leaveId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Leave application not found"));

        String assignedManager = leave.getEmployee().getManagerEmail();
        if (assignedManager != null && !assignedManager.isBlank()
                && !assignedManager.equalsIgnoreCase(managerEmail)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "You are not the assigned manager for this employee");
        }

        if (leave.getStatus() != LeaveStatus.PENDING) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only PENDING leave requests can be decided");
        }

        LeaveStatus newStatus;
        try {
            newStatus = LeaveStatus.valueOf(decision.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid decision: " + decision);
        }

        if (newStatus != LeaveStatus.APPROVED && newStatus != LeaveStatus.REJECTED) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Decision must be APPROVED or REJECTED");
        }

        leave.setStatus(newStatus);
        LeaveApplication saved = leaveRepository.save(leave);
        return convertToPendingResponse(saved);
    }

    @Transactional(readOnly = true)
    public PendingLeaveResponse getLeaveDetailsForManager(Long leaveId) {
        LeaveApplication leave = leaveRepository.findById(leaveId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Leave application not found"));
        return convertToPendingResponse(leave);
    }

    public void assignManagerToEmployee(String employeeEmail, String managerEmail) {
        Employee employee = employeeRepository.findByEmail(employeeEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Employee not found in employee_db with email: " + employeeEmail));
        employee.setManagerEmail(managerEmail);
        employeeRepository.save(employee);
    }

    private PendingLeaveResponse convertToPendingResponse(LeaveApplication leave) {
        PendingLeaveResponse res = new PendingLeaveResponse();
        Employee emp = leave.getEmployee();
        res.setLeaveRequestId(leave.getId());
        res.setEmployeeId(emp.getId());
        res.setEmployeeName(emp.getFirstName() + " " + emp.getLastName());
        res.setEmployeeEmail(emp.getEmail());
        res.setLeaveType(leave.getLeaveType().name());
        res.setStartDate(leave.getStartDate());
        res.setEndDate(leave.getEndDate());
        res.setReason(leave.getReason());
        res.setStatus(leave.getStatus().name());
        return res;
    }

    private LeaveResponse convertToResponse(LeaveApplication leave) {

        LeaveResponse response = new LeaveResponse();

        Employee employee = leave.getEmployee();

        response.setLeaveRequestId(leave.getId());
        response.setEmployeeId(employee.getId());
        response.setEmployeeName(
                employee.getFirstName() + " " + employee.getLastName());
        response.setLeaveType(leave.getLeaveType());
        response.setStartDate(leave.getStartDate());
        response.setEndDate(leave.getEndDate());
        response.setReason(leave.getReason());
        response.setStatus(leave.getStatus());
        response.setAppliedAt(leave.getAppliedAt());

        return response;
    }
}
