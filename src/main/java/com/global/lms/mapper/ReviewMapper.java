package com.global.lms.mapper;

import com.global.lms.dto.ReviewResponse;
import com.global.lms.entity.Review;
import org.springframework.stereotype.Component;

@Component
public class ReviewMapper {

    public ReviewResponse toResponse(Review review) {
        ReviewResponse response = new ReviewResponse();
        response.setId(review.getId());
        response.setCourseId(review.getCourse().getId());
        response.setStudentId(review.getStudent().getId());
        response.setStudentName(review.getStudent().getFullName());
        response.setRating(review.getRating());
        response.setComment(review.getComment());
        response.setCreatedAt(review.getCreatedAt());
        response.setUpdatedAt(review.getUpdatedAt());
        return response;
    }
}