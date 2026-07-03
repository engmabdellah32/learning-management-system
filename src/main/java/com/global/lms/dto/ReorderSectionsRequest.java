package com.global.lms.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class ReorderSectionsRequest {

    @NotEmpty(message = "Section IDs list must not be empty")
    private List<@NotNull(message = "Section id must not be null") Long> sectionIds;
}