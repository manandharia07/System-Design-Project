package com.banking.account.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SignupRequest {
    private String ownerName;
    private String email;
    private String password;
    private BigDecimal initialDeposit;
}
