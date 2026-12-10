<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>My Applications — JobConnect</title>
    <link rel="stylesheet" href="<c:url value='/assets/css/style.css'/>">
</head>
<body>
    <jsp:include page="/WEB-INF/views/fragments/navbar.jsp"/>

    <section class="parallax-subhero">
        <div class="hero-inner" style="max-width: 1180px;">
            <span class="badge">Application Tracker</span>
            <h1 style="font-size: clamp(1.75rem, 3.2vw, 2.4rem); margin-bottom: 0.4rem;">My Job Applications</h1>
            <p style="margin-bottom: 0;">Track every application across PENDING, SHORTLISTED, ACCEPTED, and REJECTED stages.</p>
        </div>
    </section>

    <main class="container">
        <div class="stats-grid">
            <div class="stat-card">
                <div class="stat-label">Pending</div>
                <div class="stat-value"><c:out value="${pendingCount}"/></div>
            </div>
            <div class="stat-card">
                <div class="stat-label">Shortlisted</div>
                <div class="stat-value"><c:out value="${shortlistedCount}"/></div>
            </div>
            <div class="stat-card">
                <div class="stat-label">Accepted</div>
                <div class="stat-value"><c:out value="${acceptedCount}"/></div>
            </div>
            <div class="stat-card">
                <div class="stat-label">Rejected</div>
                <div class="stat-value"><c:out value="${rejectedCount}"/></div>
            </div>
        </div>

        <div class="card">
            <div class="section-header-row" style="margin-bottom:1rem;">
                <h2 style="font-size:1.3rem;">Submitted Applications</h2>
                <a class="btn btn-primary btn-sm" href="<c:url value='/jobs'/>">Find More Jobs</a>
            </div>

            <c:choose>
                <c:when test="${empty applications}">
                    <p class="section-subtitle">
                        You have not applied to any positions yet. Explore <a href="<c:url value='/jobs'/>">Browse Jobs</a> to apply!
                    </p>
                </c:when>
                <c:otherwise>
                    <div class="table-wrap">
                        <table class="detail-table">
                            <thead>
                                <tr>
                                    <th>Job Title</th>
                                    <th>Company</th>
                                    <th>Location</th>
                                    <th>Type</th>
                                    <th>Resume Attached</th>
                                    <th>Status</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="app" items="${applications}">
                                    <tr>
                                        <td>
                                            <a href="<c:url value='/jobs/view?id=${app.jobId}'/>"
                                               style="font-weight:700; color:var(--primary); text-decoration:none;">
                                                <c:out value="${app.jobTitle}"/>
                                            </a>
                                        </td>
                                        <td><c:out value="${app.companyName}"/></td>
                                        <td><c:out value="${app.jobLocation}"/></td>
                                        <td><c:out value="${app.employmentType.label}"/></td>
                                        <td>
                                            <c:choose>
                                                <c:when test="${not empty app.resumeFileId}">
                                                    <a href="<c:url value='/resume/download?id=${app.resumeFileId}'/>">
                                                        <c:out value="${app.resumeOriginalFilename}"/>
                                                    </a>
                                                </c:when>
                                                <c:otherwise><span class="helper-text" style="margin-top:0;">None</span></c:otherwise>
                                            </c:choose>
                                        </td>
                                        <td>
                                            <span class="status-pill status-<c:out value='${app.status}'/>">
                                                <c:out value="${app.status}"/>
                                            </span>
                                        </td>
                                    </tr>
                                </c:forEach>
                            </tbody>
                        </table>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
    </main>

    <footer class="footer">
        &copy; 2026 JobConnect &mdash; Core Java 17 &amp; Jakarta Servlet 6.0
    </footer>
</body>
</html>
