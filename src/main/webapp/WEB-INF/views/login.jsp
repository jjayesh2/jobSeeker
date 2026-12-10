<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Login — JobConnect</title>
    <link rel="stylesheet" href="<c:url value='/assets/css/style.css'/>">
</head>
<body>
    <jsp:include page="/WEB-INF/views/fragments/navbar.jsp"/>

    <main class="container">
        <div class="auth-wrapper">
            <div class="card">
                <div class="form-header">
                    <h1>Welcome Back</h1>
                    <p>Sign in with your verified JobConnect email and password.</p>
                </div>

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

                <form method="post" action="<c:url value='/login'/>" novalidate>
                    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">

                    <div class="form-group">
                        <label for="email">Email Address</label>
                        <input class="form-control"
                               type="email"
                               id="email"
                               name="email"
                               maxlength="255"
                               required
                               autocomplete="username"
                               value="<c:out value='${email}'/>"
                               placeholder="you@example.com">
                    </div>

                    <div class="form-group">
                        <label for="password">Password</label>
                        <input class="form-control"
                               type="password"
                               id="password"
                               name="password"
                               required
                               autocomplete="current-password">
                    </div>

                    <button type="submit" class="btn btn-primary btn-block">Sign In</button>
                </form>

                <div class="auth-footer-links">
                    New to JobConnect? <a href="<c:url value='/register'/>">Create an account</a>
                    &bull;
                    Need to verify email? <a href="<c:url value='/verify-otp'/>">Enter OTP</a>
                </div>
            </div>
        </div>
    </main>

    <footer class="footer">
        &copy; 2026 JobConnect &mdash; Core Java 17 &amp; Jakarta Servlet 6.0
    </footer>
</body>
</html>
