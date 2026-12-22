package com.leave.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import com.leave.admin.client.LeaveServiceClient;
import com.leave.admin.dto.LeaveRecordResponse;

class LeaveServiceClientTest {

    private static final String AUTHORIZATION = "Bearer admin-token";
    private static final String SERVICE_URL = "http://leave.test";

    @Test
    void forwardsAdminTokenAndMapsApprovedRecords() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(SERVICE_URL + "/api/internal/leaves/approved"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, AUTHORIZATION))
                .andRespond(withSuccess("""
                        [{
                          "leaveId": 501,
                          "employeeId": 1001,
                          "employeeName": "Anjali",
                          "leaveType": "CASUAL",
                          "startDate": "2026-11-10",
                          "endDate": "2026-11-11",
                          "reason": "Personal work",
                          "status": "APPROVED"
                        }]
                        """, MediaType.APPLICATION_JSON));
        LeaveServiceClient client = new LeaveServiceClient(builder, SERVICE_URL);

        List<LeaveRecordResponse> leaves = client.getApprovedLeaves(AUTHORIZATION);

        assertEquals(1, leaves.size());
        assertEquals(501L, leaves.get(0).getLeaveId());
        assertEquals("APPROVED", leaves.get(0).getStatus());
        server.verify();
    }

    @Test
    void rejectsNonApprovedRecordsFromApprovedEndpoint() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(SERVICE_URL + "/api/internal/leaves/approved"))
                .andExpect(header(HttpHeaders.AUTHORIZATION, AUTHORIZATION))
                .andRespond(withSuccess("""
                        [{
                          "leaveId": 501,
                          "status": "PENDING"
                        }]
                        """, MediaType.APPLICATION_JSON));
        LeaveServiceClient client = new LeaveServiceClient(builder, SERVICE_URL);

        assertThrows(ResponseStatusException.class,
                () -> client.getApprovedLeaves(AUTHORIZATION));
        server.verify();
    }
}
