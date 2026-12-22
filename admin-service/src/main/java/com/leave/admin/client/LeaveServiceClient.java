
package com.leave.admin.client;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import com.leave.admin.dto.HolidayRequest;
import com.leave.admin.dto.LeaveRecordResponse;

@Component
public class LeaveServiceClient {

    private final RestClient restClient;

    public LeaveServiceClient(
            RestClient.Builder restClientBuilder,
            @Value("${leave.service.url}") String leaveServiceUrl) {

        this.restClient = restClientBuilder
                .baseUrl(leaveServiceUrl)
                .build();
    }

    private <T> T executeRequest(java.util.function.Supplier<T> request) {
        try {
            return request.get();
        } catch (ResourceAccessException ex) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Leave Management Service is unavailable. Please try again later.",
                    ex);
        }
    }

    public List<LeaveRecordResponse> getApprovedLeaves(String authorizationHeader) {
        List<LeaveRecordResponse> leaves = executeRequest(() -> restClient.get()
                .uri("/api/internal/leaves/approved")
                .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                .retrieve()
                .body(new ParameterizedTypeReference<List<LeaveRecordResponse>>() {}));
        if (leaves == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Leave Management Service returned an empty response.");
        }
        boolean invalidRecord = leaves.stream().anyMatch(leave ->
                leave == null
                        || leave.getLeaveId() == null
                        || !"APPROVED".equalsIgnoreCase(leave.getStatus()));
        if (invalidRecord) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Leave Management Service returned an invalid approved-leave response.");
        }
        return leaves;
    }

    public List<HolidayRequest> getAllHolidays() {
        return executeRequest(() -> restClient.get()
                .uri("/api/holidays")
                .retrieve()
                .body(new ParameterizedTypeReference<List<HolidayRequest>>() {}));
    }

    public HolidayRequest addHoliday(HolidayRequest request) {
        return executeRequest(() -> restClient.post()
                .uri("/api/holidays")
                .body(request)
                .retrieve()
                .body(HolidayRequest.class));
    }

    public HolidayRequest updateHoliday(Long holidayId, HolidayRequest request) {
        return executeRequest(() -> restClient.put()
                .uri("/api/holidays/{holidayId}", holidayId)
                .body(request)
                .retrieve()
                .body(HolidayRequest.class));
    }

    public void deleteHoliday(Long holidayId) {
        executeRequest(() -> {
            restClient.delete()
                    .uri("/api/holidays/{holidayId}", holidayId)
                    .retrieve()
                    .toBodilessEntity();
            return null;
        });
    }
}
