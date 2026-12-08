package com.beanstack.qure.notification.application;

import com.beanstack.qure.notification.provider.EmailProvider;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(properties = "app.notification.worker.enabled=false")
@ActiveProfiles({"test", "workflow-persistent"})
class NotificationHistorySearchWorkflowTest {

    @Autowired
    private NotificationHistoryService historyService;

    @MockitoBean
    private EmailProvider emailProvider;

    @Test
    void searchesWithoutRecipientFilter() {
        assertNotNull(historyService.search(
                null,
                null,
                null,
                null,
                null,
                PageRequest.of(0, 20)
        ));
    }

    @Test
    void searchesWithRecipientFilter() {
        assertNotNull(historyService.search(
                null,
                null,
                "example",
                null,
                null,
                PageRequest.of(0, 20)
        ));
    }
}
