package de.kirillmrotzek.legalflow.dto;

import de.kirillmrotzek.legalflow.enums.ContractType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class UpdateContractRequest {

    @NotBlank
    private String title;

    @NotBlank
    private String contractNumber;

    @NotBlank
    private String counterparty;

    @NotNull
    private ContractType contractType;

    @NotNull
    private LocalDate startDate;

    @NotNull
    private LocalDate endDate;

    private String governingLaw;

    @NotNull
    @Positive
    private BigDecimal contractValue;

    @NotNull
    private Boolean autoRenewal;

    private Boolean unlimitedLiability;

    @NotBlank
    private String comment;
}
