package com.civicvote.election.dto;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class DashboardStats {
    private long upcomingCount;
    private long activeCount;
    private long closedCount;
    private long voterCount;
}
