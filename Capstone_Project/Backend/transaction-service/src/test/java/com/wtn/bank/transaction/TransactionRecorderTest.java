package com.wtn.bank.transaction;

import com.wtn.bank.common.EventJson;
import com.wtn.bank.common.MoneyEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class TransactionRecorderTest {

    @Autowired TransactionRecorder recorder;
    @Autowired TransactionRepository transactions;

    @Test
    void oneTransferGivesTwoStatementLinesEvenIfDeliveredTwice() {
        String json = EventJson.write(new MoneyEvent("TXN9", MoneyEvent.Type.TRANSFER, new BigDecimal("5000.00"),
                "rent", Instant.now(), "100000000001", 1L, new BigDecimal("3000.00"),
                "100000000002", 2L, new BigDecimal("5000.00")));
        recorder.onEvent(json);
        recorder.onEvent(json);

        assertEquals(2, transactions.count());
        assertEquals(TransactionEntry.Type.TRANSFER_OUT,
                transactions.findByCustomerIdOrderByTimeDescIdDesc(1L).get(0).getType());
        assertEquals(TransactionEntry.Type.TRANSFER_IN,
                transactions.findByCustomerIdOrderByTimeDescIdDesc(2L).get(0).getType());
    }
}
