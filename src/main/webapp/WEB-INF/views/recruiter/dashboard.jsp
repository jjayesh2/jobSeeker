<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Recruiter Dashboard — JobConnect</title>
    <link rel="stylesheet" href="<c:url value='/assets/css/style.css'/>">
</head>
<body>
    <jsp:include page="/WEB-INF/views/fragments/navbar.jsp"/>

    <section class="parallax-subhero">
        <div class="hero-inner" style="max-width: 1180px;">
            <span class="badge">Recruiter Command Center</span>
            <h1 style="font-size: clamp(1.8rem, 3.2vw, 2.5rem); margin-bottom: 0.4rem;">
                <c:out value="${company.companyName}"/> &mdash; Hiring Hub
            </h1>
            <p style="margin-bottom: 1.25rem;">
                Signed in as <c:out value="${sessionScope.currentUser.fullName}"/>.
                Post roles, review resumes, and shortlist or hire top candidates in one click.
            </p>
            <div style="display:flex; gap:0.75rem; flex-wrap:wrap;">
                <a class="btn btn-primary" href="<c:url value='/recruiter/jobs/new'/>">+ Post New Job</a>
                <a class="btn btn-outline" href="<c:url value='/recruiter/applicants'/>">Review All Applicants</a>
                <a class="btn btn-outline" href="<c:url value='/recruiter/jobs'/>">Manage Jobs</a>
                <a class="btn btn-outline" href="<c:url value='/recruiter/company'/>">Company Profile</a>
            </div>
        </div>
    </section>

    <main class="container">
        <c:if test="${not empty successMessage}">
            <div class="status-box status-success">
                <c:out value="${successMessage}"/>
            </div>
        </c:if>

        <c:if test="${not empty errorMessage}">
            <div class="status-box status-error">
                <c:out value="${errorMessage}"/>
            </div>
        </c:if>

        <div class="stats-grid">
            <div class="stat-card">
                <div class="stat-label">Total Jobs</div>
                <div class="stat-value"><c:out value="${totalJobs}"/></div>
                <span class="helper-text">
                    <c:out value="${publishedJobsCount}"/> Live &bull; <c:out value="${draftJobsCount}"/> Draft &bull; <c:out value="${closedJobsCount}"/> Closed
                </span>
            </div>
            <div class="stat-card">
                <div class="stat-label">Total Applicants</div>
                <div class="stat-value"><c:out value="${totalApplicants}"/></div>
            </div>
            <div class="stat-card">
                <div class="stat-label">Pending Review</div>
                <div class="stat-value" style="color: var(--warning-ink);"><c:out value="${pendingCount}"/></div>
            </div>
            <div class="stat-card">
                <div class="stat-label">Shortlisted</div>
                <div class="stat-value" style="color: var(--info-ink);"><c:out value="${shortlistedCount}"/></div>
            </div>
            <div class="stat-card">
                <div class="stat-label">Accepted</div>
                <div class="stat-value" style="color: var(--success-ink);"><c:out value="${acceptedCount}"/></div>
            </div>
        </div>

        <div class="grid-2">
            <section class="card">
                <div class="section-header-row" style="margin-bottom:1rem;">
                    <div>
                        <h2 style="font-size:1.3rem;">Recent Applicants &amp; Quick Actions</h2>
                        <p class="helper-text" style="margin-top:0.15rem;">Review profiles, download PDFs, and update hiring status right here.</p>
                    </div>
                    <a class="btn btn-secondary btn-sm" href="<c:url value='/recruiter/applicants'/>">All Applicants &rarr;</a>
                </div>

                <c:choose>
                    <c:when test="${empty recentApplicants}">
                        <p class="section-subtitle">
                            No candidates have applied to your jobs yet. Ensure your job postings are set to <strong>PUBLISHED</strong>!
                        </p>
                    </c:when>
                    <c:otherwise>
                        <c:forEach var="app" items="${recentApplicants}">
                            <div class="applicant-card" style="padding: 1.1rem; margin-bottom: 0.9rem;">
                                <div class="applicant-header" style="margin-bottom: 0.45rem;">
                                    <div>
                                        <strong style="font-size:1.05rem;"><c:out value="${app.candidateName}"/></strong>
                                        <div class="helper-text" style="margin-top:0;">
                                            Applied for <strong><c:out value="${app.jobTitle}"/></strong>
                                            &bull; <c:out value="${app.candidateEmail}"/>
                                        </div>
                                    </div>
                                    <span class="status-pill status-<c:out value='${app.status}'/>">
                                        <c:out value="${app.status}"/>
                                    </span>
                                </div>

                                <c:if test="${not empty app.candidateSkills}">
                                    <div class="skill-tags" style="margin-bottom:0.7rem;">
                                        <c:forEach var="skill" items="${app.candidateSkills}">
                                            <span class="skill-tag"><c:out value="${skill}"/></span>
                                        </c:forEach>
                                    </div>
                                </c:if>

                                <div class="action-row">
                                    <c:if test="${not empty app.resumeFileId}">
                                        <a class="btn btn-secondary btn-sm"
                                           href="<c:url value='/resume/download?id=${app.resumeFileId}'/>">
                                            Download PDF
                                        </a>
                                    </c:if>

                                    <c:if test="${app.status != 'SHORTLISTED'}">
                                        <form method="post" action="<c:url value='/recruiter/applications/status'/>">
                                            <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                            <input type="hidden" name="applicationId" value="<c:out value='${app.applicationId}'/>">
                                            <input type="hidden" name="status" value="SHORTLISTED">
                                            <input type="hidden" name="returnTo" value="/recruiter/dashboard">
                                            <button type="submit" class="btn btn-sm btn-shortlist">Shortlist</button>
                                        </form>
                                    </c:if>

                                    <c:if test="${app.status != 'ACCEPTED'}">
                                        <form method="post" action="<c:url value='/recruiter/applications/status'/>">
                                            <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                            <input type="hidden" name="applicationId" value="<c:out value='${app.applicationId}'/>">
                                            <input type="hidden" name="status" value="ACCEPTED">
                                            <input type="hidden" name="returnTo" value="/recruiter/dashboard">
                                            <button type="submit" class="btn btn-sm btn-accept">Accept</button>
                                        </form>
                                    </c:if>

                                    <c:if test="${app.status != 'REJECTED'}">
                                        <form method="post" action="<c:url value='/recruiter/applications/status'/>">
                                            <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                            <input type="hidden" name="applicationId" value="<c:out value='${app.applicationId}'/>">
                                            <input type="hidden" name="status" value="REJECTED">
                                            <input type="hidden" name="returnTo" value="/recruiter/dashboard">
                                            <button type="submit" class="btn btn-sm btn-reject">Reject</button>
                                        </form>
                                    </c:if>
                                </div>
                            </div>
                        </c:forEach>
                    </c:otherwise>
                </c:choose>
            </section>

            <aside>
                <div class="card" style="margin-bottom: 1.4rem;">
                    <div class="section-header-row" style="margin-bottom:0.85rem;">
                        <h2 style="font-size:1.2rem;">Company Snapshot</h2>
                        <a class="btn btn-secondary btn-sm" href="<c:url value='/recruiter/company'/>">Edit</a>
                    </div>
                    <p style="margin-bottom:0.4rem;"><strong>Company:</strong> <c:out value="${company.companyName}"/></p>
                    <p style="margin-bottom:0.4rem;">
                        <strong>Location:</strong>
                        <c:choose>
                            <c:when test="${not empty company.companyLocation}"><c:out value="${company.companyLocation}"/></c:when>
                            <c:otherwise><span class="helper-text" style="display:inline;">Not set</span></c:otherwise>
                        </c:choose>
                    </p>
                    <p style="margin-bottom:0.4rem;">
                        <strong>Website:</strong>
                        <c:choose>
                            <c:when test="${not empty company.companyWebsite}"><c:out value="${company.companyWebsite}"/></c:when>
                            <c:otherwise><span class="helper-text" style="display:inline;">Not set</span></c:otherwise>
                        </c:choose>
                    </p>
                </div>

                <div class="card">
                    <div class="section-header-row" style="margin-bottom:0.85rem;">
                        <h2 style="font-size:1.2rem;">Your Job Postings</h2>
                        <a class="btn btn-primary btn-sm" href="<c:url value='/recruiter/jobs/new'/>">+ New</a>
                    </div>
                    <c:choose>
                        <c:when test="${empty jobs}">
                            <p class="helper-text">No jobs posted yet.</p>
                        </c:when>
                        <c:otherwise>
                            <c:forEach var="job" items="${jobs}">
                                <div class="resume-item" style="flex-direction:column; align-items:stretch;">
                                    <div style="display:flex; justify-content:space-between; align-items:center; gap:0.5rem;">
                                        <strong style="font-size:0.95rem;"><c:out value="${job.title}"/></strong>
                                        <span class="status-pill job-status-<c:out value='${job.status}'/>">
                                            <c:out value="${job.status}"/>
                                        </span>
                                    </div>
                                    <div style="display:flex; justify-content:space-between; align-items:center; gap:0.5rem;">
                                        <span class="helper-text" style="margin-top:0;">
                                            <c:out value="${job.applicantCount}"/> applicant(s)
                                            <c:if test="${job.pendingCount > 0}">
                                                &bull; <strong><c:out value="${job.pendingCount}"/> pending</strong>
                                            </c:if>
                                        </span>
                                        <div class="action-row">
                                            <a class="btn btn-secondary btn-sm"
                                               href="<c:url value='/recruiter/applicants?jobId=${job.id}'/>">Applicants</a>
                                            <a class="btn btn-secondary btn-sm"
                                               href="<c:url value='/recruiter/jobs/edit?id=${job.id}'/>">Edit</a>
                                        </div>
                                    </div>
                                </div>
                            </c:forEach>
                        </c:otherwise>
                    </c:choose>
                </div>
            </aside>
        </div>
    </main>

    <footer class="footer">
        &copy; 2026 JobConnect &mdash; Core Java 17 &amp; Jakarta Servlet 6.0
    </footer>
</body>
</html>
