package bio.terra.common.logging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;

/**
 * A test to verify that the human-readable-logging Spring Profile will disable the configuration of
 * Google-formatted JSON layout. This test is configured in a very similar manner to the main
 * LoggingTest, except for the @ActiveProfiles annotation.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT, classes = LoggingTestApplication.class)
@AutoConfigureRestTestClient
@ContextConfiguration(initializers = LoggingInitializer.class)
@ActiveProfiles("human-readable-logging")
@Tag("unit")
@ExtendWith(OutputCaptureExtension.class)
class HumanReadableLoggingTest {

  @Autowired private RestTestClient restTestClient;
  // Spy bean to allow us to mock out the RequestIdFilter ID generator.
  @MockitoSpyBean private RequestIdFilter requestIdFilter;

  @BeforeEach
  void setUp() {
    // Ensure the request ID is always set to a known value.
    when(requestIdFilter.generateRequestId()).thenReturn("12345");
  }

  @Test
  void testRequestLogging(CapturedOutput capturedOutput) {
    EntityExchangeResult<String> response =
        restTestClient.get().uri("/testRequestLogging").exchange().returnResult(String.class);
    assertThat(response.getStatus().value()).isEqualTo(200);

    String allOutput = capturedOutput.getAll();

    // Normal log messages are getting passed to the logger.
    assertThat(allOutput).contains("This is an INFO log");
    assertThat(allOutput).contains("GET /testRequestLogging 200");
    // requestId is getting included via MDC and the "LOG_LEVEL_PATTERN" property specified
    // in the main logback.xml
    assertThat(allOutput).contains("12345");
    // Poor-man's check for lack of JSON
    assertThat(allOutput).doesNotContain("{\"timestampSeconds\":");
  }
}
