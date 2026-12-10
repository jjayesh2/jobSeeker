<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Create Account — JobConnect</title>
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
                    <h1>Create Your Account</h1>
                    <p>Join JobConnect as a Job Seeker or Recruiter.</p>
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

                <form method="post" action="<c:url value='/register'/>" novalidate>
                    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">

                    <div class="form-group">
                        <label for="fullName">Full Name</label>
                        <input class="form-control"
                               type="text"
                               id="fullName"
                               name="fullName"
                               maxlength="120"
                               required
                               value="<c:out value='${fullName}'/>"
                               placeholder="e.g. Priya Sharma">
                    </div>

                    <div class="form-group">
                        <label for="email">Email Address</label>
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
                        <label>I am registering as</label>
                        <div class="role-grid">
                            <label class="role-option">
                                <input type="radio"
                                       name="role"
                                       value="JOB_SEEKER"
                                       <c:if test="${empty selectedRole or selectedRole == 'JOB_SEEKER'}">checked</c:if>>
                                <span>
                                    <span class="role-title">Job Seeker</span>
                                    <span class="role-desc">Search jobs &amp; upload resume</span>
                                </span>
                            </label>
                            <label class="role-option">
                                <input type="radio"
                                       name="role"
                                       value="RECRUITER"
                                       <c:if test="${selectedRole == 'RECRUITER'}">checked</c:if>>
                                <span>
                                    <span class="role-title">Recruiter</span>
                                    <span class="role-desc">Post jobs &amp; review applicants</span>
                                </span>
                            </label>
                        </div>
                    </div>

                    <div class="form-group">
                        <label for="password">Password</label>
                        <input class="form-control"
                               type="password"
                               id="password"
                               name="password"
                               minlength="8"
                               maxlength="72"
                               required
                               autocomplete="new-password">
                        <span class="helper-text">At least 8 characters, including 1 letter and 1 number.</span>
                    </div>

                    <div class="form-group">
                        <label for="confirmPassword">Confirm Password</label>
                        <input class="form-control"
                               type="password"
                               id="confirmPassword"
                               name="confirmPassword"
                               minlength="8"
                               maxlength="72"
                               required
                               autocomplete="new-password">
                    </div>

                    <button type="submit" class="btn btn-primary btn-block">Create Account</button>
                </form>
            </div>
        </div>
    </main>

    <footer class="footer">
        &copy; 2026 JobConnect &mdash; Core Java 17 &amp; Jakarta Servlet 6.0
    </footer>
</body>
</html>
