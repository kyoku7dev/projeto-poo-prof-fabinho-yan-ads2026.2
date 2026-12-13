package com.competicoes.http;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;

@RestController
public class ApiController {
    private final ApiHandler apiHandler;

    public ApiController(ApiHandler apiHandler) {
        this.apiHandler = apiHandler;
    }

    @RequestMapping("/api/**")
    public void dispatch(HttpServletRequest request, HttpServletResponse response) throws IOException {
        apiHandler.handle(new ServletHttpExchange(request, response));
    }

    private static final class ServletHttpExchange extends HttpExchange {
        private final HttpServletRequest request;
        private final HttpServletResponse response;
        private final Headers requestHeaders = new Headers();
        private final Headers responseHeaders = new Headers();
        private final Map<String, Object> attributes = new HashMap<>();
        private int responseCode = -1;

        private ServletHttpExchange(HttpServletRequest request, HttpServletResponse response) {
            this.request = request;
            this.response = response;
            request.getHeaderNames().asIterator().forEachRemaining(name ->
                    requestHeaders.put(name, java.util.Collections.list(request.getHeaders(name))));
        }

        @Override public Headers getRequestHeaders() { return requestHeaders; }
        @Override public Headers getResponseHeaders() { return responseHeaders; }
        @Override public URI getRequestURI() { return URI.create(request.getRequestURI() +
                (request.getQueryString() == null ? "" : "?" + request.getQueryString())); }
        @Override public String getRequestMethod() { return request.getMethod(); }
        @Override public com.sun.net.httpserver.HttpContext getHttpContext() { return null; }
        @Override public void close() { }
        @Override public InputStream getRequestBody() { try { return request.getInputStream(); } catch (IOException e) { throw new IllegalStateException(e); } }
        @Override public OutputStream getResponseBody() { try { return response.getOutputStream(); } catch (IOException e) { throw new IllegalStateException(e); } }

        @Override
        public void sendResponseHeaders(int status, long responseLength) throws IOException {
            responseCode = status;
            response.setStatus(status);
            responseHeaders.forEach((name, values) -> values.forEach(value -> response.addHeader(name, value)));
        }

        @Override public InetSocketAddress getRemoteAddress() {
            return new InetSocketAddress(request.getRemoteAddr(), request.getRemotePort());
        }
        @Override public int getResponseCode() { return responseCode; }
        @Override public InetSocketAddress getLocalAddress() {
            return new InetSocketAddress(request.getLocalAddr(), request.getLocalPort());
        }
        @Override public String getProtocol() { return request.getProtocol(); }
        @Override public Object getAttribute(String name) { return attributes.get(name); }
        @Override public void setAttribute(String name, Object value) { attributes.put(name, value); }
        @Override public void setStreams(InputStream input, OutputStream output) { }
        @Override public HttpPrincipal getPrincipal() { return null; }
    }
}
