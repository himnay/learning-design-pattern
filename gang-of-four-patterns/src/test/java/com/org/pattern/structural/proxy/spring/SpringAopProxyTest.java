package com.org.pattern.structural.proxy.spring;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import static org.assertj.core.api.Assertions.assertThat;

/** The annotations on {@link OrderServiceImpl} only work because Spring injects a proxy that acts on them. */
@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
class SpringAopProxyTest {

    @Autowired
    private OrderService orderService;

    @Test
    @DisplayName("Spring injects a proxy, not the class we wrote")
    void injectsAProxy() {
        assertThat(AopUtils.isAopProxy(orderService)).isTrue();
        assertThat(AopUtils.getTargetClass(orderService)).isEqualTo(OrderServiceImpl.class);
    }

    @Test
    @DisplayName("@Cacheable: the second call never reaches the method")
    void cachesTheSecondCall(CapturedOutput output) {
        orderService.findOrder("ORD-CACHE");
        orderService.findOrder("ORD-CACHE");

        assertThat(output.getOut()).containsOnlyOnce("Cache MISS — hitting database for: ORD-CACHE");
    }

    @Test
    @DisplayName("@Async: the method runs on another thread")
    void runsAsyncMethodOnAnotherThread(CapturedOutput output) {
        assertThat(orderService.processAsync("ORD-ASYNC").join()).isEqualTo("PROCESSED:ORD-ASYNC");

        assertThat(output.getOut())
                .contains("Processing ORD-ASYNC on ")
                .doesNotContain("Processing ORD-ASYNC on " + Thread.currentThread().getName());
    }
}
