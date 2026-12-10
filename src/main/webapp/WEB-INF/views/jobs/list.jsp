<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Browse Jobs — JobConnect</title>
    <link rel="stylesheet" href="<c:url value='/assets/css/style.css'/>">
</head>
<body>
    <jsp:include page="/WEB-INF/views/fragments/navbar.jsp"/>

    <section class="parallax-subhero">
        <div class="hero-inner" style="max-width: 1180px;">
            <span class="badge">Live Job Board</span>
            <h1 style="font-size: clamp(1.75rem, 3.4vw, 2.5rem); margin-bottom: 0.45rem;">Explore Open Positions</h1>
            <p style="margin-bottom: 0;">Filter by title, company, location, employment type, and salary range.</p>
        </div>
    </section>

    <main class="container">
        <form class="filter-card" method="get" action="<c:url value='/jobs'/>">
            <div class="filter-grid">
                <div class="form-group" style="margin-bottom:0;">
                    <label for="title">Job Title</label>
                    <input class="form-control" type="text" id="title" name="title"
                           value="<c:out value='${title}'/>" placeholder="e.g. Java Developer">
                </div>
                <div class="form-group" style="margin-bottom:0;">
                    <label for="company">Company</label>
                    <input class="form-control" type="text" id="company" name="company"
                           value="<c:out value='${company}'/>" placeholder="e.g. TechCorp">
                </div>
                <div class="form-group" style="margin-bottom:0;">
                    <label for="location">Location</label>
                    <input class="form-control" type="text" id="location" name="location"
                           value="<c:out value='${location}'/>" placeholder="e.g. Bengaluru or Remote">
                </div>
                <div class="form-group" style="margin-bottom:0;">
                    <label for="employmentType">Type</label>
                    <select class="form-control" id="employmentType" name="employmentType">
                        <option value="">All Types</option>
                        <c:forEach var="t" items="${employmentTypes}">
                            <option value="<c:out value='${t.name()}'/>"
                                    <c:if test="${selectedType == t.name()}">selected</c:if>>
                                <c:out value="${t.label}"/>
                            </option>
                        </c:forEach>
                    </select>
                </div>
                <div class="form-group" style="margin-bottom:0;">
                    <label for="salaryMin">Min Salary (₹)</label>
                    <input class="form-control" type="number" id="salaryMin" name="salaryMin" min="0" step="10000"
                           value="<c:out value='${salaryMin}'/>" placeholder="e.g. 300000">
                </div>
                <div class="form-group" style="margin-bottom:0;">
                    <label for="salaryMax">Max Salary (₹)</label>
                    <input class="form-control" type="number" id="salaryMax" name="salaryMax" min="0" step="10000"
                           value="<c:out value='${salaryMax}'/>" placeholder="e.g. 1200000">
                </div>
                <div style="display:flex; gap:0.5rem;">
                    <button type="submit" class="btn btn-primary" style="flex:1;">Search</button>
                    <a class="btn btn-secondary" href="<c:url value='/jobs'/>">Reset</a>
                </div>
            </div>
        </form>

        <c:if test="${not empty errorMessage}">
            <div class="status-box status-error">
                <c:out value="${errorMessage}"/>
            </div>
        </c:if>

        <div class="section-header-row" style="margin-bottom: 1.2rem;">
            <p class="section-subtitle">
                Showing <strong><c:out value="${result.items.size()}"/></strong> of
                <strong><c:out value="${result.totalItems}"/></strong> matching job(s)
                (Page <c:out value="${result.page}"/> of <c:out value="${result.totalPages}"/>)
            </p>
        </div>

        <c:choose>
            <c:when test="${empty result.items}">
                <div class="card" style="text-align:center; padding: 2.5rem;">
                    <h3>No matching jobs found</h3>
                    <p class="section-subtitle" style="margin-top:0.4rem;">
                        Try clearing one of your filters or widening your salary range.
                    </p>
                </div>
            </c:when>
            <c:otherwise>
                <div class="grid">
                    <c:forEach var="job" items="${result.items}">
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
                                <a class="btn btn-primary btn-sm" href="<c:url value='/jobs/view?id=${job.id}'/>">View Details</a>
                            </div>
                        </article>
                    </c:forEach>
                </div>

                <c:if test="${result.totalPages > 1}">
                    <nav class="pagination" aria-label="Job search pagination">
                        <c:url var="prevUrl" value="/jobs">
                            <c:param name="title" value="${title}"/>
                            <c:param name="company" value="${company}"/>
                            <c:param name="location" value="${location}"/>
                            <c:param name="salaryMin" value="${salaryMin}"/>
                            <c:param name="salaryMax" value="${salaryMax}"/>
                            <c:param name="employmentType" value="${selectedType}"/>
                            <c:param name="page" value="${result.page - 1}"/>
                        </c:url>
                        <a class="page-link <c:if test='${!result.hasPrevious}'>disabled</c:if>"
                           href="<c:out value='${prevUrl}'/>">&laquo; Prev</a>

                        <c:forEach var="p" begin="1" end="${result.totalPages}">
                            <c:url var="pageUrl" value="/jobs">
                                <c:param name="title" value="${title}"/>
                                <c:param name="company" value="${company}"/>
                                <c:param name="location" value="${location}"/>
                                <c:param name="salaryMin" value="${salaryMin}"/>
                                <c:param name="salaryMax" value="${salaryMax}"/>
                                <c:param name="employmentType" value="${selectedType}"/>
                                <c:param name="page" value="${p}"/>
                            </c:url>
                            <a class="page-link <c:if test='${p == result.page}'>active</c:if>"
                               href="<c:out value='${pageUrl}'/>"><c:out value="${p}"/></a>
                        </c:forEach>

                        <c:url var="nextUrl" value="/jobs">
                            <c:param name="title" value="${title}"/>
                            <c:param name="company" value="${company}"/>
                            <c:param name="location" value="${location}"/>
                            <c:param name="salaryMin" value="${salaryMin}"/>
                            <c:param name="salaryMax" value="${salaryMax}"/>
                            <c:param name="employmentType" value="${selectedType}"/>
                            <c:param name="page" value="${result.page + 1}"/>
                        </c:url>
                        <a class="page-link <c:if test='${!result.hasNext}'>disabled</c:if>"
                           href="<c:out value='${nextUrl}'/>">Next &raquo;</a>
                    </nav>
                </c:if>
            </c:otherwise>
        </c:choose>
    </main>

    <footer class="footer">
        &copy; 2026 JobConnect &mdash; Core Java 17 &amp; Jakarta Servlet 6.0
    </footer>
</body>
</html>
