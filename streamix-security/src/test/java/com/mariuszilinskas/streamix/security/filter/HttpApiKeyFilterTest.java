package com.mariuszilinskas.streamix.security.filter;

import com.mariuszilinskas.streamix.security.properties.SecurityProperties;
import com.mariuszilinskas.streamix.security.service.InboundApiKeyServiceImpl;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Map;

import static com.mariuszilinskas.streamix.web.constant.Headers.API_KEY_HEADER;
import static com.mariuszilinskas.streamix.web.constant.Headers.SERVICE_NAME_HEADER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class HttpApiKeyFilterTest {

    private static final String SERVICE_NAME = "gateway";
    private static final String VALID_KEY = "secret-api-key";

    private final SecurityProperties properties = new SecurityProperties(null, Map.of(SERVICE_NAME, VALID_KEY), null);
    private final HttpApiKeyFilter filter = new HttpApiKeyFilter(new InboundApiKeyServiceImpl(properties));

    @Test
    void allowsRequestWithValidServiceNameAndKey() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(SERVICE_NAME_HEADER, SERVICE_NAME);
        request.addHeader(API_KEY_HEADER, VALID_KEY);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
    }

    @Test
    void rejectsRequestWithWrongKey() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(SERVICE_NAME_HEADER, SERVICE_NAME);
        request.addHeader(API_KEY_HEADER, "wrong-key");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
        verifyNoInteractions(chain);
    }

    @Test
    void rejectsRequestWithBlankKey() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(SERVICE_NAME_HEADER, SERVICE_NAME);
        request.addHeader(API_KEY_HEADER, "   ");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
        verifyNoInteractions(chain);
    }

    @Test
    void rejectsRequestWithMissingApiKeyHeader() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(SERVICE_NAME_HEADER, SERVICE_NAME);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
        verifyNoInteractions(chain);
    }

    @Test
    void rejectsRequestWithMissingServiceNameHeader() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(API_KEY_HEADER, VALID_KEY);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
        verifyNoInteractions(chain);
    }

    @Test
    void rejectsRequestWithBlankServiceName() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(SERVICE_NAME_HEADER, "   ");
        request.addHeader(API_KEY_HEADER, VALID_KEY);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
        verifyNoInteractions(chain);
    }

    @Test
    void rejectsRequestWhenNoInboundKeysConfigured() throws Exception {
        HttpApiKeyFilter noKeysFilter = new HttpApiKeyFilter(
                new InboundApiKeyServiceImpl(new SecurityProperties(null, null, null))
        );
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(SERVICE_NAME_HEADER, SERVICE_NAME);
        request.addHeader(API_KEY_HEADER, VALID_KEY);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        noKeysFilter.doFilter(request, response, chain);

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
        verifyNoInteractions(chain);
    }

}
