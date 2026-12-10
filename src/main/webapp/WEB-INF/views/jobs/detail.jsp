<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>
        <c:choose>
            <c:when test="${not empty job}"><c:out value="${job.title}"/> — JobConnect</c:when>
            <c:otherwise>Job Details — JobConnect</c:otherwise>
        </c:choose>
    </title>
    <link rel="stylesheet" href="<c:url value='/assets/css/style.css'/>">
</head>
<body>
    <jsp:include page="/WEB-INF/views/fragments/navbar.jsp"/>

    <main class="container">
        <div style="margin-bottom: 1.2rem;">
            <a class="btn btn-secondary btn-sm" href="<c:url value='/jobs'/>">&larr; Back to All Jobs</a>
        </div>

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

        <c:if test="${not empty job}">
            <div class="grid-2">
                <article class="card">
                    <div class="job-card-company"><c:out value="${job.companyName}"/></div>
                    <h1 style="font-size: 1.9rem; margin: 0.35rem 0 0.7rem;"><c:out value="${job.title}"/></h1>

                    <div class="job-meta" style="margin-bottom: 1rem;">
                        <span class="meta-chip"><c:out value="${job.location}"/></span>
                        <span class="meta-chip"><c:out value="${job.employmentType.label}"/></span>
                        <span class="meta-chip"><c:out value="${job.formattedSalaryRange}"/></span>
                    </div>

                    <hr style="border:none; border-top:1px solid var(--border); margin: 1.25rem 0;">

                    <h2 style="font-size: 1.15rem; margin-bottom: 0.65rem;">Role Description</h2>
                    <p style="white-space: pre-line; color: var(--muted);"><c:out value="${job.description}"/></p>

                    <hr style="border:none; border-top:1px solid var(--border); margin: 1.5rem 0;">

                    <h2 style="font-size: 1.15rem; margin-bottom: 0.5rem;">About <c:out value="${job.companyName}"/></h2>
                    <c:if test="${not empty job.companyLocation}">
                        <p class="helper-text" style="margin-bottom: 0.5rem;">
                            Headquarters: <c:out value="${job.companyLocation}"/>
                        </p>
                    </c:if>
                    <p style="color: var(--muted);">
                        <c:choose>
                            <c:when test="${not empty job.companyDescription}">
                                <c:out value="${job.companyDescription}"/>
                            </c:when>
                            <c:otherwise>Verified employer on JobConnect.</c:otherwise>
                        </c:choose>
                    </p>
                </article>

                <aside class="card">
                    <h2 style="font-size: 1.25rem; margin-bottom: 0.8rem;">Application</h2>

                    <c:choose>
                        <c:when test="${empty sessionScope.currentUser}">
                            <p class="section-subtitle" style="margin-bottom: 1.1rem;">
                                Sign in as a Job Seeker to apply for this position and track your status.
                            </p>
                            <a class="btn btn-primary btn-block" href="<c:url value='/login'/>">Sign In to Apply</a>
                            <div class="auth-footer-links">
                                New here? <a href="<c:url value='/register'/>">Register as Job Seeker</a>
                            </div>
                        </c:when>

                        <c:when test="${sessionScope.currentUser.role != 'JOB_SEEKER'}">
                            <div class="status-box status-info" style="margin-bottom:0;">
                                Signed in as <c:out value="${sessionScope.currentUser.role}"/>.
                                Only Job Seekers can submit job applications.
                            </div>
                        </c:when>

                        <c:when test="${not empty existingApplication}">
                            <div class="status-box status-info">
                                You have already applied to this job.
                            </div>
                            <p style="margin-bottom: 0.7rem;">
                                Current Status:
                                <span class="status-pill status-<c:out value='${existingApplication.status}'/>">
                                    <c:out value="${existingApplication.status}"/>
                                </span>
                            </p>
                            <c:if test="${not empty existingApplication.resumeOriginalFilename}">
                                <p class="helper-text" style="margin-bottom: 1rem;">
                                    Attached Resume:
                                    <a href="<c:url value='/resume/download?id=${existingApplication.resumeFileId}'/>">
                                        <c:out value="${existingApplication.resumeOriginalFilename}"/>
                                    </a>
                                </p>
                            </c:if>
                            <a class="btn btn-secondary btn-block" href="<c:url value='/seeker/applications'/>">
                                View All My Applications
                            </a>
                        </c:when>

                        <c:otherwise>
                            <form method="post" action="<c:url value='/seeker/apply'/>">
                                <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                <input type="hidden" name="jobId" value="<c:out value='${job.id}'/>">

                                <div class="form-group">
                                    <label for="resumeFileId">Attach PDF Resume (Optional)</label>
                                    <select class="form-control" id="resumeFileId" name="resumeFileId">
                                        <option value="">-- No resume attached --</option>
                                        <c:forEach var="res" items="${resumes}">
                                            <option value="<c:out value='${res.id}'/>">
                                                <c:out value="${res.originalFilename}"/> (<c:out value="${res.formattedSize}"/>)
                                            </option>
                                        </c:forEach>
                                    </select>
                                    <c:if test="${empty resumes}">
                                        <span class="helper-text">
                                            No PDF resumes uploaded yet.
                                            <a href="<c:url value='/seeker/profile'/>">Upload one in your Profile</a>.
                                        </span>
                                    </c:if>
                                </div>

                                <div class="form-group">
                                    <label for="coverNote">Cover Note (Optional)</label>
                                    <textarea class="form-control" id="coverNote" name="coverNote"
                                              maxlength="2000"
                                              placeholder="Briefly share why you're a great fit for this role..."></textarea>
                                </div>

                                <button type="submit" class="btn btn-primary btn-block">Submit Application</button>
                                <span class="helper-text" style="text-align:center; margin-top:0.5rem;">
                                    You can apply to each job only once.
                                </span>
                            </form>
                        </c:otherwise>
                    </c:choose>
                </aside>
            </div>
        </c:if>
    </main>

    <footer class="footer">
        &copy; 2026 JobConnect &mdash; Core Java 17 &amp; Jakarta Servlet 6.0
    </footer>
</body>
</html>
