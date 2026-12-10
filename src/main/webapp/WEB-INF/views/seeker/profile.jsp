<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Profile &amp; PDF Resume — JobConnect</title>
    <link rel="stylesheet" href="<c:url value='/assets/css/style.css'/>">
</head>
<body>
    <jsp:include page="/WEB-INF/views/fragments/navbar.jsp"/>

    <section class="parallax-subhero">
        <div class="hero-inner" style="max-width: 1180px;">
            <span class="badge">Candidate Profile</span>
            <h1 style="font-size: clamp(1.75rem, 3.2vw, 2.4rem); margin-bottom: 0.4rem;">
                Profile, Skills &amp; Resume Vault
            </h1>
            <p style="margin-bottom: 0;">Keep your education, skills, location, and PDF resume up to date.</p>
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

        <div class="grid-2">
            <section class="card">
                <div class="form-header">
                    <h2 style="font-size:1.35rem;">Personal Details &amp; Skills</h2>
                    <p>Skills are stored in normalized tables so recruiters can match you accurately.</p>
                </div>

                <form method="post" action="<c:url value='/seeker/profile'/>">
                    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">

                    <div class="form-group">
                        <label for="fullName">Full Name</label>
                        <input class="form-control" type="text" id="fullName" name="fullName"
                               maxlength="120" required value="<c:out value='${profile.fullName}'/>">
                    </div>

                    <div class="form-group">
                        <label for="education">Education</label>
                        <input class="form-control" type="text" id="education" name="education"
                               maxlength="255" value="<c:out value='${profile.education}'/>"
                               placeholder="e.g. B.Tech in Computer Science (2025)">
                    </div>

                    <div class="form-group">
                        <label for="experience">Experience</label>
                        <input class="form-control" type="text" id="experience" name="experience"
                               maxlength="255" value="<c:out value='${profile.experience}'/>"
                               placeholder="e.g. 1 Year Java Backend Intern / Fresher">
                    </div>

                    <div class="form-group">
                        <label for="location">Location</label>
                        <input class="form-control" type="text" id="location" name="location"
                               maxlength="120" value="<c:out value='${profile.location}'/>"
                               placeholder="e.g. Bengaluru, India">
                    </div>

                    <div class="form-group">
                        <label for="skills">Skills (comma-separated)</label>
                        <c:set var="skillsValue" value="${not empty skillsCsvOverride ? skillsCsvOverride : profile.skillsCsv}"/>
                        <input class="form-control" type="text" id="skills" name="skills"
                               value="<c:out value='${skillsValue}'/>"
                               placeholder="e.g. Java, Servlets &amp; JSP, MySQL, HTML5, CSS3">
                        <span class="helper-text">
                            Popular skills:
                            <c:forEach var="s" items="${skillSuggestions}" varStatus="loop">
                                <c:out value="${s}"/><c:if test="${!loop.last}">, </c:if>
                            </c:forEach>
                        </span>
                    </div>

                    <div class="form-group">
                        <label for="summary">Professional Summary</label>
                        <textarea class="form-control" id="summary" name="summary" maxlength="3000"
                                  placeholder="Highlight your projects, strengths, and career goals..."><c:out value="${profile.summary}"/></textarea>
                    </div>

                    <button type="submit" class="btn btn-primary">Save Profile &amp; Skills</button>
                </form>
            </section>

            <aside>
                <div class="card">
                    <div class="form-header">
                        <h2 style="font-size:1.35rem;">PDF Resume Upload</h2>
                        <p>Max 2 MB. Verified by PDF magic bytes and stored outside the web folder.</p>
                    </div>

                    <form method="post" action="<c:url value='/seeker/resume/upload'/>" enctype="multipart/form-data">
                        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">

                        <div class="form-group">
                            <label for="resumeFile">Choose PDF Document</label>
                            <input class="form-control" type="file" id="resumeFile" name="resumeFile"
                                   accept="application/pdf,.pdf" required>
                            <span class="helper-text">Only genuine .pdf files up to 2 MB are accepted.</span>
                        </div>

                        <button type="submit" class="btn btn-primary btn-block">Upload PDF Resume</button>
                    </form>

                    <hr style="border:none; border-top:1px solid var(--border); margin: 1.4rem 0;">

                    <h3 style="font-size:1.05rem; margin-bottom:0.8rem;">Your Uploaded Resumes</h3>
                    <c:choose>
                        <c:when test="${empty resumes}">
                            <p class="helper-text">No resumes uploaded yet.</p>
                        </c:when>
                        <c:otherwise>
                            <c:forEach var="res" items="${resumes}">
                                <div class="resume-item">
                                    <div>
                                        <div style="font-weight:600; font-size:0.93rem;">
                                            <c:out value="${res.originalFilename}"/>
                                        </div>
                                        <div class="helper-text" style="margin-top:0;">
                                            <c:out value="${res.formattedSize}"/>
                                        </div>
                                    </div>
                                    <a class="btn btn-secondary btn-sm"
                                       href="<c:url value='/resume/download?id=${res.id}'/>">Download</a>
                                </div>
                            </c:forEach>
                        </c:otherwise>
                    </c:choose>
                </div>

                <div class="danger-zone">
                    <h3 style="font-size:1.05rem; color: var(--error-ink); margin-bottom:0.4rem;">Account Deletion</h3>
                    <p class="helper-text" style="margin-bottom:0.9rem; color:#7f1d1d;">
                        Requesting deletion will mark your account as DELETION_REQUESTED and log you out immediately.
                    </p>
                    <form method="post" action="<c:url value='/seeker/account-delete'/>"
                          onsubmit="return confirm('Are you sure you want to request account deletion?');">
                        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                        <button type="submit" class="btn btn-danger btn-sm">Request Account Deletion</button>
                    </form>
                </div>
            </aside>
        </div>
    </main>

    <footer class="footer">
        &copy; 2026 JobConnect &mdash; Core Java 17 &amp; Jakarta Servlet 6.0
    </footer>
</body>
</html>
