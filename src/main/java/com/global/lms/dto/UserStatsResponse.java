package com.global.lms.dto;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
@JsonPropertyOrder({
        "totalUsers",
        "activeUsers",
        "inactiveUsers",
        "totalAdmins",
        "totalInstructors",
        "totalStudents"
})
public class UserStatsResponse {

    private long totalUsers;

    private long activeUsers;

    private long inactiveUsers;

    private long totalAdmins;

    private long totalInstructors;

    private long totalStudents;
}