package com.wtn.bank.notification;

import com.wtn.bank.common.EventJson;
import com.wtn.bank.common.MoneyEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class NotificationListenerTest {

    @Test
    void bothSidesOfATransferAreToldWithMaskedAccountNumbers() {
        NotificationRepository repository = mock(NotificationRepository.class);
        new NotificationListener(repository).onMoney(EventJson.write(new MoneyEvent("TXN7", MoneyEvent.Type.TRANSFER,
                new BigDecimal("5000"), null, Instant.now(), "100000000001", 1L, BigDecimal.ZERO,
                "100000000002", 2L, BigDecimal.TEN)));

        ArgumentCaptor<Notification> saved = ArgumentCaptor.forClass(Notification.class);
        verify(repository, times(2)).save(saved.capture());
        String sent = saved.getAllValues().get(0).getMessage();
        assertTrue(sent.contains("₹5000.00 sent from XXXX0001 to XXXX0002") && sent.contains("TXN7"), sent);
        verify(repository, times(2)).existsByEventKeyAndCustomerIdAndMessage(any(), any(), any());
    }
}
