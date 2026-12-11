<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>
        <c:choose>
            <c:when test="${editMode}">Edit Job — JobConnect</c:when>
            <c:otherwise>Post New Job — JobConnect</c:otherwise>
        </c:choose>
    </title>
    <link rel="stylesheet" href="<c:url value='/assets/css/style.css'/>">
</head>
<body>
    <jsp:include page="/WEB-INF/views/fragments/navbar.jsp"/>

    <section class="parallax-subhero">
        <div class="hero-inner" style="max-width: 1180px;">
            <span class="badge">Job Editor</span>
            <h1 style="font-size: clamp(1.75rem, 3.2vw, 2.4rem); margin-bottom: 0.4rem;">
                <c:choose>
                    <c:when test="${editMode}">Edit Job Posting</c:when>
                    <c:otherwise>Create a New Job Posting</c:otherwise>
                </c:choose>
            </h1>
            <p style="margin-bottom: 0;">Save as DRAFT to preview later, or set to PUBLISHED to make it live immediately.</p>
        </div>
    </section>

    <main class="container">
        <div class="auth-wrapper" style="max-width: 760px;">
            <div class="card">
                <c:if test="${not empty errorMessage}">
                    <div class="status-box status-error">
                        <c:out value="${errorMessage}"/>
                    </div>
                </c:if>

                <c:set var="formAction" value="${editMode ? '/recruiter/jobs/edit' : '/recruiter/jobs/new'}"/>
                <form method="post" action="<c:url value='${formAction}'/>">
                    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                    <c:if test="${editMode}">
                        <input type="hidden" name="jobId" value="<c:out value='${jobId}'/>">
                    </c:if>

                    <div class="form-group">
                        <label for="title">Job Title</label>
                        <input class="form-control" type="text" id="title" name="title"
                               maxlength="150" required value="<c:out value='${title}'/>"
                               placeholder="e.g. Senior Java Backend Engineer">
                    </div>

                    <div class="filter-grid" style="grid-template-columns: 1fr 1fr; margin-bottom: 1.05rem;">
                        <div class="form-group" style="margin-bottom:0;">
                            <label for="location">Job Location</label>
                            <input class="form-control" type="text" id="location" name="location"
                                   maxlength="120" required value="<c:out value='${location}'/>"
                                   placeholder="e.g. Bengaluru, India or Remote">
                        </div>

                        <div class="form-group" style="margin-bottom:0;">
                            <label for="employmentType">Employment Type</label>
                            <select class="form-control" id="employmentType" name="employmentType">
                                <c:forEach var="t" items="${employmentTypes}">
                                    <option value="<c:out value='${t.name()}'/>"
                                            <c:if test="${selectedType == t.name()}">selected</c:if>>
                                        <c:out value="${t.label}"/>
                                    </option>
                                </c:forEach>
                            </select>
                        </div>
                    </div>

                    <div class="filter-grid" style="grid-template-columns: 1fr 1fr 1fr; margin-bottom: 1.05rem;">
                        <div class="form-group" style="margin-bottom:0;">
                            <label for="salaryMin">Min Annual Salary (₹)</label>
                            <input class="form-control" type="number" id="salaryMin" name="salaryMin"
                                   min="0" step="10000" value="<c:out value='${salaryMin}'/>"
                                   placeholder="e.g. 600000">
                        </div>

                        <div class="form-group" style="margin-bottom:0;">
                            <label for="salaryMax">Max Annual Salary (₹)</label>
                            <input class="form-control" type="number" id="salaryMax" name="salaryMax"
                                   min="0" step="10000" value="<c:out value='${salaryMax}'/>"
                                   placeholder="e.g. 1200000">
                        </div>

                        <div class="form-group" style="margin-bottom:0;">
                            <label for="status">Listing Status</label>
                            <select class="form-control" id="status" name="status">
                                <c:forEach var="st" items="${jobStatuses}">
                                    <option value="<c:out value='${st.name()}'/>"
                                            <c:if test="${selectedStatus == st.name()}">selected</c:if>>
                                        <c:out value="${st.name()}"/>
                                    </option>
                                </c:forEach>
                            </select>
                        </div>
                    </div>

                    <div class="form-group">
                        <label for="description">Role Description &amp; Requirements</label>
                        <textarea class="form-control" id="description" name="description"
                                  style="min-height: 170px;" required
                                  placeholder="Describe responsibilities, tech stack, and qualifications..."><c:out value="${description}"/></textarea>
                    </div>

                    <div class="action-row">
                        <button type="submit" class="btn btn-primary">
                            <c:choose>
                                <c:when test="${editMode}">Save Changes</c:when>
                                <c:otherwise>Create Job Posting</c:otherwise>
                            </c:choose>
                        </button>
                        <a class="btn btn-secondary" href="<c:url value='/recruiter/jobs'/>">Cancel</a>
                    </div>
                </form>
            </div>
        </div>
    </main>

    <footer class="footer">
        &copy; 2026 JobConnect &mdash; Core Java 17 &amp; Jakarta Servlet 6.0
    </footer>
</body>
</html>
