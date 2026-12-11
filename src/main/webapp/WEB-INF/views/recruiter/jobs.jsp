<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Manage Jobs — JobConnect</title>
    <link rel="stylesheet" href="<c:url value='/assets/css/style.css'/>">
</head>
<body>
    <jsp:include page="/WEB-INF/views/fragments/navbar.jsp"/>

    <section class="parallax-subhero">
        <div class="hero-inner" style="max-width: 1180px;">
            <span class="badge">Job Management</span>
            <h1 style="font-size: clamp(1.75rem, 3.2vw, 2.4rem); margin-bottom: 0.4rem;">Your Job Postings</h1>
            <p style="margin-bottom: 1rem;">Create drafts, publish live roles, close filled positions, or inspect applicants.</p>
            <a class="btn btn-primary" href="<c:url value='/recruiter/jobs/new'/>">+ Post New Job</a>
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

        <div class="card">
            <c:choose>
                <c:when test="${empty jobs}">
                    <p class="section-subtitle">
                        You haven't created any job postings yet.
                        <a href="<c:url value='/recruiter/jobs/new'/>">Post your first job</a>.
                    </p>
                </c:when>
                <c:otherwise>
                    <div class="table-wrap">
                        <table class="detail-table">
                            <thead>
                                <tr>
                                    <th>Title</th>
                                    <th>Location &amp; Type</th>
                                    <th>Salary</th>
                                    <th>Status</th>
                                    <th>Applicants</th>
                                    <th>Actions</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="job" items="${jobs}">
                                    <tr>
                                        <td>
                                            <strong><c:out value="${job.title}"/></strong>
                                        </td>
                                        <td>
                                            <c:out value="${job.location}"/> &bull;
                                            <c:out value="${job.employmentType.label}"/>
                                        </td>
                                        <td><c:out value="${job.formattedSalaryRange}"/></td>
                                        <td>
                                            <span class="status-pill job-status-<c:out value='${job.status}'/>">
                                                <c:out value="${job.status}"/>
                                            </span>
                                        </td>
                                        <td>
                                            <a class="btn btn-secondary btn-sm"
                                               href="<c:url value='/recruiter/applicants?jobId=${job.id}'/>">
                                                <c:out value="${job.applicantCount}"/> Total
                                                <c:if test="${job.pendingCount > 0}">
                                                    (<c:out value="${job.pendingCount}"/> Pending)
                                                </c:if>
                                            </a>
                                        </td>
                                        <td>
                                            <div class="action-row">
                                                <a class="btn btn-secondary btn-sm"
                                                   href="<c:url value='/recruiter/jobs/edit?id=${job.id}'/>">Edit</a>

                                                <c:if test="${job.status != 'PUBLISHED'}">
                                                    <form method="post" action="<c:url value='/recruiter/jobs/status'/>">
                                                        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                                        <input type="hidden" name="jobId" value="<c:out value='${job.id}'/>">
                                                        <input type="hidden" name="status" value="PUBLISHED">
                                                        <button type="submit" class="btn btn-sm btn-accept">Publish</button>
                                                    </form>
                                                </c:if>

                                                <c:if test="${job.status == 'PUBLISHED'}">
                                                    <form method="post" action="<c:url value='/recruiter/jobs/status'/>">
                                                        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                                        <input type="hidden" name="jobId" value="<c:out value='${job.id}'/>">
                                                        <input type="hidden" name="status" value="CLOSED">
                                                        <button type="submit" class="btn btn-sm btn-shortlist">Close</button>
                                                    </form>
                                                </c:if>

                                                <form method="post" action="<c:url value='/recruiter/jobs/delete'/>"
                                                      onsubmit="return confirm('Delete this job and all of its applications?');">
                                                    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                                                    <input type="hidden" name="jobId" value="<c:out value='${job.id}'/>">
                                                    <button type="submit" class="btn btn-sm btn-reject">Delete</button>
                                                </form>
                                            </div>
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
