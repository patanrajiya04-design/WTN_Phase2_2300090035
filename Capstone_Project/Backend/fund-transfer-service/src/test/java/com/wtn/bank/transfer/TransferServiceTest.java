package com.wtn.bank.transfer;

import com.wtn.bank.common.ApiException;
import feign.FeignException;
import feign.Request;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock TransferRepository transfers;
    @Mock AccountClient accounts;

    private static final BigDecimal AMOUNT = new BigDecimal("5000.00");

    private TransferService service() {
        return new TransferService(transfers, accounts, "key");
    }

    private void savingWorks() {
        when(transfers.findByCustomerIdAndRequestId(1L, "r1")).thenReturn(Optional.empty());
        when(transfers.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    private static FeignException error(int status, String body) {
        Request request = Request.create(Request.HttpMethod.POST, "/x", Map.of(), null, StandardCharsets.UTF_8, null);
        return FeignException.errorStatus("t", feign.Response.builder().status(status).request(request)
                .headers(Map.of()).body(body, StandardCharsets.UTF_8).build());
    }

    @Test
    void successfulTransferGetsAReferenceNumber() {
        savingWorks();
        Transfer t = service().transfer(1L, "r1", "100000000001", "100000000002", AMOUNT, "rent");
        assertTrue(t.getReference().matches("TXN\\d{8}[0-9A-F]{10}"), t.getReference());
        assertEquals(Transfer.Status.SUCCESS, t.getStatus());
    }

    @Test
    void rejectionIsRecordedWithItsReason() {
        savingWorks();
        doThrow(error(400, "{\"message\":\"Insufficient balance\"}")).when(accounts).transfer(anyString(), any());
        ApiException e = assertThrows(ApiException.class,
                () -> service().transfer(1L, "r1", "100000000001", "100000000002", AMOUNT, null));
        assertEquals("Insufficient balance", e.getMessage());
        verify(transfers, times(2)).save(argThat(t -> t.getCustomerId() == 1L));
    }

    @Test
    void noAnswerKeepsTheTransferPending() {
        savingWorks();
        doThrow(error(503, "")).when(accounts).transfer(anyString(), any());
        assertThrows(ApiException.class,
                () -> service().transfer(1L, "r1", "100000000001", "100000000002", AMOUNT, null));
        verify(transfers, times(1)).save(argThat(t -> t.getStatus() == Transfer.Status.PENDING));
    }

    @Test
    void repeatedRequestDoesNotPayAgain() {
        Transfer done = new Transfer("TXNOLD", 1L, "r1", "100000000001", "100000000002", AMOUNT, null);
        done.succeed();
        when(transfers.findByCustomerIdAndRequestId(1L, "r1")).thenReturn(Optional.of(done));
        assertEquals("TXNOLD", service().transfer(1L, "r1", "100000000001", "100000000002", AMOUNT, null).getReference());
        verifyNoInteractions(accounts);
    }

    @Test
    void sameAccountIsRejected() {
        assertThrows(ApiException.class,
                () -> service().transfer(1L, "r1", "100000000001", "100000000001", AMOUNT, null));
        verifyNoInteractions(accounts, transfers);
    }
}
