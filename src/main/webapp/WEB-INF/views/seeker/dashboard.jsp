<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Job Seeker Dashboard — JobConnect</title>
    <link rel="stylesheet" href="<c:url value='/assets/css/style.css'/>">
</head>
<body>
    <jsp:include page="/WEB-INF/views/fragments/navbar.jsp"/>

    <section class="parallax-subhero">
        <div class="hero-inner" style="max-width: 1180px;">
            <span class="badge">Job Seeker Workspace</span>
            <h1 style="font-size: clamp(1.75rem, 3.2vw, 2.4rem); margin-bottom: 0.4rem;">
                Welcome back, <c:out value="${sessionScope.currentUser.fullName}"/>
            </h1>
            <p style="margin-bottom: 1.2rem;">
                Manage your skills, upload PDF resumes, and track your job applications in one place.
            </p>
            <div style="display:flex; gap:0.75rem; flex-wrap:wrap;">
                <a class="btn btn-primary" href="<c:url value='/jobs'/>">Search Open Jobs</a>
                <a class="btn btn-outline" href="<c:url value='/seeker/profile'/>">Edit Profile &amp; Resume</a>
                <a class="btn btn-outline" href="<c:url value='/seeker/applications'/>">Track Applications</a>
            </div>
        </div>
    </section>

    <main class="container">
        <div class="stats-grid">
            <div class="stat-card">
                <div class="stat-label">Total Applied</div>
                <div class="stat-value"><c:out value="${totalApplications}"/></div>
            </div>
            <div class="stat-card">
                <div class="stat-label">Pending Review</div>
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
                <div class="stat-label">Uploaded Resumes</div>
                <div class="stat-value"><c:out value="${resumesCount}"/></div>
            </div>
        </div>

        <div class="grid-2">
            <section class="card">
                <div class="section-header-row" style="margin-bottom:1rem;">
                    <h2 style="font-size:1.25rem;">Recent Applications</h2>
                    <a class="btn btn-secondary btn-sm" href="<c:url value='/seeker/applications'/>">View All</a>
                </div>

                <c:choose>
                    <c:when test="${empty recentApplications}">
                        <p class="section-subtitle">
                            You haven't applied to any jobs yet.
                            <a href="<c:url value='/jobs'/>">Browse open roles</a> to submit your first application.
                        </p>
                    </c:when>
                    <c:otherwise>
                        <div class="table-wrap">
                            <table class="detail-table">
                                <thead>
                                    <tr>
                                        <th>Job Title</th>
                                        <th>Company</th>
                                        <th>Status</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <c:forEach var="app" items="${recentApplications}">
                                        <tr>
                                            <td>
                                                <a href="<c:url value='/jobs/view?id=${app.jobId}'/>" style="font-weight:600; color:var(--primary); text-decoration:none;">
                                                    <c:out value="${app.jobTitle}"/>
                                                </a>
                                            </td>
                                            <td><c:out value="${app.companyName}"/></td>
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
            </section>

            <aside class="card">
                <div class="section-header-row" style="margin-bottom:1rem;">
                    <h2 style="font-size:1.25rem;">Profile Snapshot</h2>
                    <a class="btn btn-secondary btn-sm" href="<c:url value='/seeker/profile'/>">Update</a>
                </div>
                <p style="margin-bottom:0.4rem;">
                    <strong>Location:</strong>
                    <c:choose>
                        <c:when test="${not empty profile.location}"><c:out value="${profile.location}"/></c:when>
                        <c:otherwise><span class="helper-text" style="display:inline;">Not set yet</span></c:otherwise>
                    </c:choose>
                </p>
                <p style="margin-bottom:0.4rem;">
                    <strong>Education:</strong>
                    <c:choose>
                        <c:when test="${not empty profile.education}"><c:out value="${profile.education}"/></c:when>
                        <c:otherwise><span class="helper-text" style="display:inline;">Not set yet</span></c:otherwise>
                    </c:choose>
                </p>
                <p style="margin-bottom:0.6rem;">
                    <strong>Experience:</strong>
                    <c:choose>
                        <c:when test="${not empty profile.experience}"><c:out value="${profile.experience}"/></c:when>
                        <c:otherwise><span class="helper-text" style="display:inline;">Not set yet</span></c:otherwise>
                    </c:choose>
                </p>
                <div>
                    <strong>Skills:</strong>
                    <c:choose>
                        <c:when test="${empty profile.skills}">
                            <p class="helper-text">No skills added yet.</p>
                        </c:when>
                        <c:otherwise>
                            <div class="skill-tags">
                                <c:forEach var="skill" items="${profile.skills}">
                                    <span class="skill-tag"><c:out value="${skill}"/></span>
                                </c:forEach>
                            </div>
                        </c:otherwise>
                    </c:choose>
                </div>
            </aside>
        </div>

        <section style="margin-top: 2.2rem;">
            <div class="section-header-row" style="margin-bottom: 1rem;">
                <h2 class="section-title" style="font-size:1.35rem;">Recommended Open Jobs</h2>
                <a class="btn btn-secondary btn-sm" href="<c:url value='/jobs'/>">Browse All &rarr;</a>
            </div>
            <div class="grid">
                <c:forEach var="job" items="${recentJobs}">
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
                        </div>
                        <div style="display:flex; justify-content:space-between; align-items:center;">
                            <span class="salary-text"><c:out value="${job.formattedSalaryRange}"/></span>
                            <a class="btn btn-primary btn-sm" href="<c:url value='/jobs/view?id=${job.id}'/>">Apply</a>
                        </div>
                    </article>
                </c:forEach>
            </div>
        </section>
    </main>

    <footer class="footer">
        &copy; 2026 JobConnect &mdash; Core Java 17 &amp; Jakarta Servlet 6.0
    </footer>
</body>
</html>
