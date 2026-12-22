package com.leave.admin.client;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import com.leave.admin.dto.EmployeeResponse;
import com.leave.admin.dto.LeaveRecordResponse;

@Component
public class EmployeeServiceClient {

    private final RestClient restClient;

    public EmployeeServiceClient(
            RestClient.Builder restClientBuilder,
            @Value("${employee.service.url}") String employeeServiceUrl) {

        this.restClient = restClientBuilder
                .baseUrl(employeeServiceUrl)
                .build();
    }

    private <T> T executeRequest(java.util.function.Supplier<T> request) {
        try {
            return request.get();
        } catch (ResourceAccessException ex) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Employee Service is unavailable. Please try again later.",
                    ex);
        }
    }

    public List<LeaveRecordResponse> getAllLeaves(String status) {
        List<RemoteLeaveResponse> leaves = executeRequest(() -> restClient.get()
                .uri(uriBuilder -> {
                    uriBuilder.path("/api/internal/leaves");
                    if (status != null && !status.isBlank()) {
                        uriBuilder.queryParam("status", status);
                    }
                    return uriBuilder.build();
                })
                .retrieve()
                .body(new ParameterizedTypeReference<List<RemoteLeaveResponse>>() {}));

        if (leaves == null) {
            return Collections.emptyList();
        }
        return leaves.stream().map(this::toLeaveRecordResponse).toList();
    }

    public List<LeaveRecordResponse> getLeavesByEmployeeId(Long employeeId) {
        List<RemoteLeaveResponse> leaves = executeRequest(() -> restClient.get()
                .uri("/api/internal/leaves/employee/{employeeId}", employeeId)
                .retrieve()
                .body(new ParameterizedTypeReference<List<RemoteLeaveResponse>>() {}));

        if (leaves == null) {
            return Collections.emptyList();
        }
        return leaves.stream().map(this::toLeaveRecordResponse).toList();
    }

    public LeaveRecordResponse getLeaveById(Long leaveId) {
        RemoteLeaveResponse leave = executeRequest(() -> restClient.get()
                .uri("/api/internal/leaves/{leaveId}", leaveId)
                .retrieve()
                .body(RemoteLeaveResponse.class));

        return leave != null ? toLeaveRecordResponse(leave) : null;
    }

    public LeaveRecordResponse approveLeave(Long leaveId) {
        RemoteLeaveResponse leave = executeRequest(() -> restClient.put()
                .uri("/api/internal/leaves/{leaveId}/approve", leaveId)
                .retrieve()
                .body(RemoteLeaveResponse.class));

        return leave != null ? toLeaveRecordResponse(leave) : null;
    }

    public LeaveRecordResponse rejectLeave(Long leaveId) {
        RemoteLeaveResponse leave = executeRequest(() -> restClient.put()
                .uri("/api/internal/leaves/{leaveId}/reject", leaveId)
                .retrieve()
                .body(RemoteLeaveResponse.class));

        return leave != null ? toLeaveRecordResponse(leave) : null;
    }

    public List<EmployeeResponse> getAllEmployees() {
        List<RemoteEmployeeResponse> employees = executeRequest(() -> restClient.get()
                .uri("/api/internal/employees")
                .retrieve()
                .body(new ParameterizedTypeReference<List<RemoteEmployeeResponse>>() {}));

        if (employees == null) {
            return Collections.emptyList();
        }
        return employees.stream().map(this::toEmployeeResponse).toList();
    }

    public void assignManager(String employeeEmail, String managerEmail) {
        try {
            restClient.put()
                    .uri("/api/internal/employees/assign-manager")
                    .body(Map.of(
                            "employeeEmail", employeeEmail,
                            "managerEmail", managerEmail))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ignored) {
            // Do not fail admin_db assignment if employee-service is offline or employee not yet registered
        }
    }

    private LeaveRecordResponse toLeaveRecordResponse(RemoteLeaveResponse src) {
        return new LeaveRecordResponse(
                src.getLeaveRequestId(),
                src.getEmployeeId(),
                src.getEmployeeName(),
                src.getLeaveType(),
                src.getStartDate(),
                src.getEndDate(),
                src.getReason(),
                src.getStatus()
        );
    }

    private EmployeeResponse toEmployeeResponse(RemoteEmployeeResponse src) {
        String fullName = ((src.getFirstName() != null ? src.getFirstName() : "") + " "
                + (src.getLastName() != null ? src.getLastName() : "")).trim();
        return new EmployeeResponse(
                src.getEmployeeId(),
                fullName.isEmpty() ? src.getEmail() : fullName,
                src.getEmail(),
                src.getDesignation(),
                null
        );
    }

    private static class RemoteLeaveResponse {
        private Long leaveRequestId;
        private Long employeeId;
        private String employeeName;
        private String leaveType;
        private LocalDate startDate;
        private LocalDate endDate;
        private String reason;
        private String status;

        public Long getLeaveRequestId() {
            return leaveRequestId;
        }

        public Long getEmployeeId() {
            return employeeId;
        }

        public String getEmployeeName() {
            return employeeName;
        }

        public String getLeaveType() {
            return leaveType;
        }

        public LocalDate getStartDate() {
            return startDate;
        }

        public LocalDate getEndDate() {
            return endDate;
        }

        public String getReason() {
            return reason;
        }

        public String getStatus() {
            return status;
        }
    }

    private static class RemoteEmployeeResponse {
        private Long employeeId;
        private String email;
        private String firstName;
        private String lastName;
        private String designation;

        public Long getEmployeeId() {
            return employeeId;
        }

        public String getEmail() {
            return email;
        }

        public String getFirstName() {
            return firstName;
        }

        public String getLastName() {
            return lastName;
        }

        public String getDesignation() {
            return designation;
        }
    }
}
