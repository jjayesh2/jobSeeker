<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Review Applicants — JobConnect</title>
    <link rel="stylesheet" href="<c:url value='/assets/css/style.css'/>">
</head>
<body>
    <jsp:include page="/WEB-INF/views/fragments/navbar.jsp"/>

    <section class="parallax-subhero">
        <div class="hero-inner" style="max-width: 1180px;">
            <span class="badge">Candidate Pipeline</span>
            <h1 style="font-size: clamp(1.75rem, 3.2vw, 2.4rem); margin-bottom: 0.4rem;">Applicant Review &amp; Actions</h1>
            <p style="margin-bottom: 0;">Inspect candidate skills, download PDF resumes, and Shortlist, Accept, or Reject applicants.</p>
        </div>
    </section>

    <main class="container">
        <div class="stats-grid">
            <div class="stat-card">
                <div class="stat-label">Pending</div>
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
            <div class="stat-card">
                <div class="stat-label">Rejected</div>
                <div class="stat-value" style="color: var(--error-ink);"><c:out value="${rejectedCount}"/></div>
            </div>
        </div>

        <form class="filter-card" method="get" action="<c:url value='/recruiter/applicants'/>">
            <div class="filter-grid">
                <div class="form-group" style="margin-bottom:0;">
                    <label for="jobId">Filter by Job</label>
                    <select class="form-control" id="jobId" name="jobId">
                        <option value="">All My Jobs</option>
                        <c:forEach var="j" items="${recruiterJobs}">
                            <option value="<c:out value='${j.id}'/>"
                                    <c:if test="${selectedJobId == j.id}">selected</c:if>>
                                <c:out value="${j.title}"/> (<c:out value="${j.status}"/>)
                            </option>
                        </c:forEach>
                    </select>
                </div>

                <div class="form-group" style="margin-bottom:0;">
                    <label for="status">Filter by Application Status</label>
                    <select class="form-control" id="status" name="status">
                        <option value="">All Statuses</option>
                        <c:forEach var="st" items="${statuses}">
                            <option value="<c:out value='${st.name()}'/>"
                                    <c:if test="${selectedStatus == st.name()}">selected</c:if>>
                                <c:out value="${st.name()}"/>
                            </option>
                        </c:forEach>
                    </select>
                </div>

                <div style="display:flex; gap:0.5rem;">
                    <button type="submit" class="btn btn-primary" style="flex:1;">Apply Filter</button>
                    <a class="btn btn-secondary" href="<c:url value='/recruiter/applicants'/>">Reset</a>
                </div>
            </div>
        </form>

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

        <c:choose>
            <c:when test="${empty applicants}">
                <div class="card" style="text-align:center; padding: 2.5rem;">
                    <h3>No applicants match this filter</h3>
                    <p class="section-subtitle" style="margin-top:0.4rem;">
                        Try clearing filters or publishing a job posting so candidates can apply.
                    </p>
                </div>
            </c:when>
            <c:otherwise>
                <c:forEach var="app" items="${applicants}">
                    <article class="applicant-card">
                        <div class="applicant-header">
                            <div>
                                <div class="job-card-company">Applied for: <c:out value="${app.jobTitle}"/></div>
                                <h2 style="font-size:1.25rem; margin:0.2rem 0;"><c:out value="${app.candidateName}"/></h2>
                                <p class="helper-text" style="margin-top:0;">
                                    <c:out value="${app.candidateEmail}"/>
                                    <c:if test="${not empty app.candidateLocation}">
                                        &bull; <c:out value="${app.candidateLocation}"/>
                                    </c:if>
                                </p>
                            </div>
                            <span class="status-pill status-<c:out value='${app.status}'/>">
                                <c:out value="${app.status}"/>
                            </span>
                        </div>

                        <div class="job-meta" style="margin-bottom:0.6rem;">
                            <c:if test="${not empty app.candidateEducation}">
                                <span class="meta-chip">Education: <c:out value="${app.candidateEducation}"/></span>
                            </c:if>
                            <c:if test="${not empty app.candidateExperience}">
                                <span class="meta-chip">Experience: <c:out value="${app.candidateExperience}"/></span>
                            </c:if>
                        </div>

                        <c:if test="${not empty app.candidateSkills}">
                            <div class="skill-tags" style="margin-bottom:0.85rem;">
                                <c:forEach var="skill" items="${app.candidateSkills}">
                                    <span class="skill-tag"><c:out value="${skill}"/></span>
                                </c:forEach>
                            </div>
                        </c:if>

                        <c:if test="${not empty app.coverNote}">
                            <div class="cover-note-box">
                                <strong>Cover Note:</strong> <c:out value="${app.coverNote}"/>
                            </div>
                        </c:if>

                        <div class="action-row" style="margin-top:0.9rem; padding-top:0.9rem; border-top:1px solid var(--border); justify-content:space-between;">
                            <div>
                                <c:choose>
                                    <c:when test="${not empty app.resumeFileId}">
                                        <a class="btn btn-secondary btn-sm"
                                           href="<c:url value='/resume/download?id=${app.resumeFileId}'/>">
                                            Download PDF (<c:out value="${app.resumeOriginalFilename}"/>)
                                        </a>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="helper-text" style="margin-top:0;">No PDF resume attached</span>
                                    </c:otherwise>
                                </c:choose>
                            </div>

                            <div class="action-row">
                                <c:if test="${app.status != 'SHORTLISTED'}">
                                    <form method="post" action="<c:url value='/recruiter/applications/status'/>">
                                        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                        <input type="hidden" name="applicationId" value="<c:out value='${app.applicationId}'/>">
                                        <input type="hidden" name="status" value="SHORTLISTED">
                                        <input type="hidden" name="filterJobId" value="<c:out value='${selectedJobId}'/>">
                                        <input type="hidden" name="filterStatus" value="<c:out value='${selectedStatus}'/>">
                                        <button type="submit" class="btn btn-sm btn-shortlist">Shortlist</button>
                                    </form>
                                </c:if>

                                <c:if test="${app.status != 'ACCEPTED'}">
                                    <form method="post" action="<c:url value='/recruiter/applications/status'/>">
                                        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                        <input type="hidden" name="applicationId" value="<c:out value='${app.applicationId}'/>">
                                        <input type="hidden" name="status" value="ACCEPTED">
                                        <input type="hidden" name="filterJobId" value="<c:out value='${selectedJobId}'/>">
                                        <input type="hidden" name="filterStatus" value="<c:out value='${selectedStatus}'/>">
                                        <button type="submit" class="btn btn-sm btn-accept">Accept</button>
                                    </form>
                                </c:if>

                                <c:if test="${app.status != 'REJECTED'}">
                                    <form method="post" action="<c:url value='/recruiter/applications/status'/>">
                                        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                        <input type="hidden" name="applicationId" value="<c:out value='${app.applicationId}'/>">
                                        <input type="hidden" name="status" value="REJECTED">
                                        <input type="hidden" name="filterJobId" value="<c:out value='${selectedJobId}'/>">
                                        <input type="hidden" name="filterStatus" value="<c:out value='${selectedStatus}'/>">
                                        <button type="submit" class="btn btn-sm btn-reject">Reject</button>
                                    </form>
                                </c:if>

                                <c:if test="${app.status != 'PENDING'}">
                                    <form method="post" action="<c:url value='/recruiter/applications/status'/>">
                                        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                        <input type="hidden" name="applicationId" value="<c:out value='${app.applicationId}'/>">
                                        <input type="hidden" name="status" value="PENDING">
                                        <input type="hidden" name="filterJobId" value="<c:out value='${selectedJobId}'/>">
                                        <input type="hidden" name="filterStatus" value="<c:out value='${selectedStatus}'/>">
                                        <button type="submit" class="btn btn-sm btn-secondary">Reset Pending</button>
                                    </form>
                                </c:if>
                            </div>
                        </div>
                    </article>
                </c:forEach>
            </c:otherwise>
        </c:choose>
    </main>

    <footer class="footer">
        &copy; 2026 JobConnect &mdash; Core Java 17 &amp; Jakarta Servlet 6.0
    </footer>
</body>
</html>
