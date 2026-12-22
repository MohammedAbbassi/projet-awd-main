package com.startup.builder;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "eureka.client.register-with-eureka=false",
        "eureka.client.fetch-registry=false",
        "spring.rabbitmq.listener.simple.auto-startup=false"
})
class StartupBuilderServiceApplicationTests {

	@Test
	void contextLoads() {
	}

}
