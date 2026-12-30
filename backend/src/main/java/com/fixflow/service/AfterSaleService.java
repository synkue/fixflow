package com.fixflow.service;

import com.fixflow.common.PageResult;
import com.fixflow.dto.ComplaintDTO;
import com.fixflow.dto.ComplaintHandleDTO;
import com.fixflow.dto.FollowUpDTO;
import com.fixflow.dto.ReviewDTO;
import com.fixflow.entity.AftComplaint;
import com.fixflow.entity.AftFollowUp;
import com.fixflow.entity.AftReview;

import java.util.Map;

public interface AfterSaleService {
    PageResult<Map<String, Object>> reviews(long current, long size, Long technicianId, Integer minRating, Long orderId);

    Map<String, Object> reviewStats();

    AftReview createReview(ReviewDTO dto);

    PageResult<AftComplaint> complaints(long current, long size, String status, String keyword);

    AftComplaint createComplaint(ComplaintDTO dto);

    void handleComplaint(Long id, ComplaintHandleDTO dto);

    PageResult<AftFollowUp> followUps(long current, long size, Long orderId);

    AftFollowUp createFollowUp(FollowUpDTO dto);
}
