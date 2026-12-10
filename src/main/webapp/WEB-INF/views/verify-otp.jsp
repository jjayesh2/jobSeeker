<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Verify Email OTP — JobConnect</title>
    <link rel="stylesheet" href="<c:url value='/assets/css/style.css'/>">
</head>
<body>
    <header class="navbar">
        <div class="nav-container">
            <a class="brand" href="<c:url value='/'/>">Job<span>Connect</span></a>
            <nav class="nav-links">
                <a href="<c:url value='/'/>">Home</a>
                <a href="<c:url value='/register'/>">Register</a>
                <a href="<c:url value='/verify-otp'/>">Verify OTP</a>
                <a href="<c:url value='/db-test'/>">DB Connection Test</a>
            </nav>
        </div>
    </header>

    <main class="container">
        <div class="auth-wrapper">
            <div class="card">
                <div class="form-header">
                    <h1>Verify Your Email</h1>
                    <p>Enter the 6-digit verification code sent to your Gmail inbox.</p>
                </div>

                <c:if test="${not empty infoMessage}">
                    <div class="status-box status-info">
                        <c:out value="${infoMessage}"/>
                    </div>
                </c:if>

                <c:if test="${not empty errorMessage}">
                    <div class="status-box status-error">
                        <c:out value="${errorMessage}"/>
                    </div>
                </c:if>

                <c:if test="${not empty successMessage}">
                    <div class="status-box status-success">
                        <c:out value="${successMessage}"/>
                    </div>
                </c:if>

                <form method="post" action="<c:url value='/verify-otp'/>" novalidate>
                    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">

                    <div class="form-group">
                        <label for="email">Registered Email Address</label>
                        <input class="form-control"
                               type="email"
                               id="email"
                               name="email"
                               maxlength="255"
                               required
                               value="<c:out value='${email}'/>"
                               placeholder="you@example.com">
                    </div>

                    <div class="form-group">
                        <label for="otp">6-Digit OTP Code</label>
                        <input class="form-control otp-input"
                               type="text"
                               id="otp"
                               name="otp"
                               maxlength="6"
                               pattern="[0-9]{6}"
                               inputmode="numeric"
                               autocomplete="one-time-code"
                               required
                               placeholder="000000">
                        <span class="helper-text">Expires in 5 minutes. Maximum 5 wrong attempts.</span>
                    </div>

                    <button type="submit" class="btn btn-primary btn-block">Verify &amp; Activate Account</button>
                </form>

                <div class="resend-box">
                    <p>Didn't receive the code? Wait 60 seconds and request a fresh one.</p>
                    <form method="post" action="<c:url value='/resend-otp'/>">
                        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                        <input type="hidden" name="email" value="<c:out value='${email}'/>">
                        <button type="submit" class="btn btn-secondary">Resend OTP</button>
                    </form>
                </div>
            </div>
        </div>
    </main>

    <footer class="footer">
        &copy; 2026 JobConnect &mdash; Core Java 17 &amp; Jakarta Servlet 6.0
    </footer>
</body>
</html>
