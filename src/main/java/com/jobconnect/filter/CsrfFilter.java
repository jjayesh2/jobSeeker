package com.jobconnect.filter;

import com.jobconnect.util.CsrfUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Ensures a CSRF token exists in the session and validates _csrf on state-changing POST requests.
 */
@WebFilter(filterName = "CsrfFilter", urlPatterns = {"/*"})
public class CsrfFilter implements Filter {

    private static final Logger LOGGER = Logger.getLogger(CsrfFilter.class.getName());

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpReq = (HttpServletRequest) request;
        HttpServletResponse httpRes = (HttpServletResponse) response;

        String contextPath = httpReq.getContextPath();
        String path = httpReq.getRequestURI().substring(contextPath.length());

        // Skip static CSS/image resources
        if (path.startsWith("/assets/")) {
            chain.doFilter(request, response);
            return;
        }

        String method = httpReq.getMethod();
        String contentType = httpReq.getContentType();
        boolean isMultipart = contentType != null
                && contentType.toLowerCase().startsWith("multipart/form-data");

        if ("POST".equalsIgnoreCase(method)
                || "PUT".equalsIgnoreCase(method)
                || "DELETE".equalsIgnoreCase(method)) {
            if (!isMultipart && !CsrfUtil.isValid(httpReq)) {
                LOGGER.log(Level.WARNING, "Blocked request due to missing or invalid CSRF token on path: {0}", path);
                httpRes.sendError(HttpServletResponse.SC_FORBIDDEN,
                        "Invalid or expired security token. Please reload the page and try again.");
                return;
            }
        }

        HttpSession session = httpReq.getSession(true);
        String token = CsrfUtil.getOrCreateToken(session);
        httpReq.setAttribute(CsrfUtil.SESSION_ATTR, token);

        chain.doFilter(request, response);
    }
}
