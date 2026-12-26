package org.snipsnap.container;

import org.junit.jupiter.api.Test;
import org.aopalliance.intercept.MethodInterceptor;
import org.snipsnap.interceptor.Aspects;
import org.snipsnap.interceptor.custom.MissingInterceptor;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

public class SpringContainerTest {

  public interface Service {
    String call(String argument) throws Exception;
  }

  @Test
  public void testInterceptorsAreCalledInOrder() throws Exception {
    final List<String> calls = new ArrayList<>();
    MethodInterceptor first = invocation -> {
      calls.add("first");
      return invocation.proceed();
    };
    MethodInterceptor second = invocation -> {
      calls.add("second");
      return invocation.proceed();
    };
    Service service = (Service) Aspects.wrap((Service) argument -> argument + "!", first, second);
    assertEquals("a!", service.call("a"));
    assertEquals(List.of("first", "second"), calls);
  }

  @Test
  public void testExceptionsAreNotWrapped() {
    Service service = (Service) Aspects.wrap((Service) argument -> {
      throw new IOException(argument);
    }, new MissingInterceptor());
    try {
      service.call("broken");
      fail("exception expected");
    } catch (Exception e) {
      assertEquals(IOException.class, e.getClass());
    }
  }
}
