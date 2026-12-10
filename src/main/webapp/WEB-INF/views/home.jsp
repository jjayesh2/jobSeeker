<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>JobConnect — Discover Your Next Career</title>
    <link rel="stylesheet" href="<c:url value='/assets/css/style.css'/>">
</head>
<body>
    <jsp:include page="/WEB-INF/views/fragments/navbar.jsp"/>

    <section class="parallax-hero">
        <div class="hero-inner">
            <span class="badge">Trusted Career Marketplace &bull; Built on Java 17 &amp; MySQL 8</span>
            <h1>Find Meaningful Work. Build Your Future.</h1>
            <p>
                Explore curated engineering, database, and design roles. Build a verified skills profile,
                upload your PDF resume securely, and track every application in real time.
            </p>
            <div class="actions">
                <a class="btn btn-primary" href="<c:url value='/jobs'/>">Browse Open Jobs</a>
                <c:choose>
                    <c:when test="${not empty sessionScope.currentUser}">
                        <a class="btn btn-outline" href="<c:url value='/dashboard'/>">Go to Dashboard</a>
                    </c:when>
                    <c:otherwise>
                        <a class="btn btn-outline" href="<c:url value='/register'/>">Create Free Account</a>
                    </c:otherwise>
                </c:choose>
            </div>

            <div class="hero-glass-stats">
                <div class="glass-stat">
                    <strong>Verified Roles</strong>
                    <span>Curated active job openings</span>
                </div>
                <div class="glass-stat">
                    <strong>PDF Vault</strong>
                    <span>Header-checked 2 MB storage</span>
                </div>
                <div class="glass-stat">
                    <strong>Live Status</strong>
                    <span>Pending to Accepted tracking</span>
                </div>
            </div>
        </div>
    </section>

    <main class="container">
        <div class="section-header-row">
            <div>
                <h2 class="section-title">Latest Published Opportunities</h2>
                <p class="section-subtitle">Fresh openings ready for applications right now.</p>
            </div>
            <a class="btn btn-secondary" href="<c:url value='/jobs'/>">View All Jobs &rarr;</a>
        </div>

        <c:choose>
            <c:when test="${empty featuredJobs}">
                <div class="card">
                    <p class="section-subtitle">No published jobs yet. Check back soon or explore the search page.</p>
                </div>
            </c:when>
            <c:otherwise>
                <div class="grid">
                    <c:forEach var="job" items="${featuredJobs}">
                        <article class="job-card">
                            <div>
                                <div class="job-card-company"><c:out value="${job.companyName}"/></div>
                                <a class="job-card-title" href="<c:url value='/jobs/view?id=${job.id}'/>">
                                    <c:out value="${job.title}"/>
                                </a>
                                <div class="job-meta">
                                    <span class="meta-chip"><c:out value="${job.location}"/></span>
                                    <span class="meta-chip"><c:out value="${job.employmentType.label}"/></span>
                                </div>
                                <p class="job-excerpt"><c:out value="${job.description}"/></p>
                            </div>
                            <div style="display:flex; justify-content:space-between; align-items:center; gap:0.5rem;">
                                <span class="salary-text"><c:out value="${job.formattedSalaryRange}"/></span>
                                <a class="btn btn-primary btn-sm" href="<c:url value='/jobs/view?id=${job.id}'/>">View Job</a>
                            </div>
                        </article>
                    </c:forEach>
                </div>
            </c:otherwise>
        </c:choose>
    </main>

    <section class="parallax-band">
        <div class="hero-inner">
            <h2>Everything You Need in One Job Seeker Workspace</h2>
            <p>
                Maintain normalized skills, upload PDF resumes outside the web root, apply once per opening,
                and follow your status from Pending through Accepted.
            </p>
            <div class="actions">
                <a class="btn btn-primary" href="<c:url value='/jobs'/>">Search &amp; Filter Jobs</a>
                <a class="btn btn-outline" href="<c:url value='/seeker/profile'/>">Manage My Profile</a>
            </div>
        </div>
    </section>

    <footer class="footer">
        &copy; 2026 JobConnect &mdash; Core Java 17, Jakarta Servlets, JSP &amp; MySQL 8
    </footer>
</body>
</html>
