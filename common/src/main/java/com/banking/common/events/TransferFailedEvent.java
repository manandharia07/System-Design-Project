// TransferFailedEvent.java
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
public class TransferFailedEvent {

    private String transferId;
    private Long fromAccountId;
    private Long toAccountId;
    private BigDecimal amount;
    private String reason;
    private String correlationId;
}
