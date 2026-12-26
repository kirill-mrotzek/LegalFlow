package de.kirillmrotzek.legalflow.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ApprovalDecisionRequest {

    @Size(max = 2000, message = "Comment cannot exceed 2000 characters")
    private String comment;
}

