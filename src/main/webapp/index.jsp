<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>JobConnect — Modern Career Portal</title>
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

    <section class="parallax-hero">
        <div class="hero-inner">
            <span class="badge">Java 17 &bull; Servlets &bull; JSP &bull; HikariCP &bull; MySQL 8</span>
            <h1>Connecting Talent with Opportunity, Securely.</h1>
            <p>
                A clean, fast, MVC-powered career portal built from the ground up with
                Core Java, JDBC PreparedStatements, and Tomcat 10.1.
            </p>
            <div class="actions">
                <a class="btn btn-primary" href="<c:url value='/db-test'/>">Run MySQL &amp; HikariCP Test</a>
                <a class="btn btn-outline" href="#features">Explore Architecture</a>
            </div>
        </div>
    </section>

    <main id="features" class="container">
        <h2 class="section-title">Platform Highlights</h2>
        <p class="section-subtitle">Built step by step with industry-standard security and clean MVC layering.</p>

        <div class="grid">
            <article class="card">
                <h3>Job Seekers</h3>
                <p>Build a normalized skill profile, upload PDF resumes safely, search jobs with filters, and track application status.</p>
            </article>
            <article class="card">
                <h3>Recruiters</h3>
                <p>Manage your company profile, publish and close job openings, review applicants, and update hiring decisions.</p>
            </article>
            <article class="card">
                <h3>Security First</h3>
                <p>BCrypt passwords, HMAC-hashed email OTPs, CSRF tokens, strict role filters, and environment-based secrets.</p>
            </article>
        </div>
    </main>

    <section class="parallax-band">
        <div class="hero-inner" style="margin: 0 auto;">
            <h2>Step 2 Ready: Server &amp; Database Connected</h2>
            <p>Use the database health check page to verify your Tomcat 10.1 deployment and HikariCP MySQL pool.</p>
            <a class="btn btn-primary" href="<c:url value='/db-test'/>">Check Connection Status</a>
        </div>
    </section>

    <footer class="footer">
        &copy; 2026 JobConnect &mdash; Core Java 17 &amp; Jakarta Servlet 6.0
    </footer>
</body>
</html>
