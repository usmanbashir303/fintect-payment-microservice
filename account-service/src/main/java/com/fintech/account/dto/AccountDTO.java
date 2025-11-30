package com.fintech.account.dto;

import com.fintech.account.model.Account;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountDTO {
    private Long id;
    private String accountNumber;
    private String accountHolderName;
    private BigDecimal balance;
    private Account.AccountStatus status;
    private Account.AccountType type;
    private String currency;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
