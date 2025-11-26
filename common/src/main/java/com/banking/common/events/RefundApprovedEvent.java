// RefundApprovedEvent.java
package com.banking.common.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefundApprovedEvent {

    private String transferId;
    private Long accountId;
    private BigDecimal amount;
    private BigDecimal newBalance;
    private String correlationId;
}
