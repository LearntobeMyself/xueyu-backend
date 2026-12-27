package org.example.xueyu;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.web.socket.server.standard.ServerEndpointExporter;

@SpringBootTest
class XueyuApplicationTests {

	// Mock WebSocket bean to avoid initialization in tests
	@MockBean
	private ServerEndpointExporter serverEndpointExporter;

	@Test
	void contextLoads() {
	}

}
