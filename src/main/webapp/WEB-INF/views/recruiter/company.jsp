<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Company Profile — JobConnect</title>
    <link rel="stylesheet" href="<c:url value='/assets/css/style.css'/>">
</head>
<body>
    <jsp:include page="/WEB-INF/views/fragments/navbar.jsp"/>

    <section class="parallax-subhero">
        <div class="hero-inner" style="max-width: 1180px;">
            <span class="badge">Employer Branding</span>
            <h1 style="font-size: clamp(1.75rem, 3.2vw, 2.4rem); margin-bottom: 0.4rem;">Company Profile</h1>
            <p style="margin-bottom: 0;">Candidates see these details on every job opening you publish.</p>
        </div>
    </section>

    <main class="container">
        <div class="auth-wrapper" style="max-width: 720px;">
            <div class="card">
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

                <form method="post" action="<c:url value='/recruiter/company'/>">
                    <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">

                    <div class="form-group">
                        <label for="fullName">Recruiter Full Name</label>
                        <input class="form-control" type="text" id="fullName" name="fullName"
                               maxlength="120" required value="<c:out value='${profile.fullName}'/>">
                    </div>

                    <div class="form-group">
                        <label for="companyName">Company Name</label>
                        <input class="form-control" type="text" id="companyName" name="companyName"
                               maxlength="150" required value="<c:out value='${profile.companyName}'/>"
                               placeholder="e.g. TechCorp Solutions">
                    </div>

                    <div class="form-group">
                        <label for="companyWebsite">Company Website</label>
                        <input class="form-control" type="url" id="companyWebsite" name="companyWebsite"
                               maxlength="255" value="<c:out value='${profile.companyWebsite}'/>"
                               placeholder="https://yourcompany.com">
                    </div>

                    <div class="form-group">
                        <label for="companyLocation">Headquarters / Location</label>
                        <input class="form-control" type="text" id="companyLocation" name="companyLocation"
                               maxlength="120" value="<c:out value='${profile.companyLocation}'/>"
                               placeholder="e.g. Bengaluru, India">
                    </div>

                    <div class="form-group">
                        <label for="companyDescription">About Company</label>
                        <textarea class="form-control" id="companyDescription" name="companyDescription"
                                  maxlength="4000"
                                  placeholder="Share your mission, engineering culture, and products..."><c:out value="${profile.companyDescription}"/></textarea>
                    </div>

                    <div class="action-row">
                        <button type="submit" class="btn btn-primary">Save Company Profile</button>
                        <a class="btn btn-secondary" href="<c:url value='/recruiter/dashboard'/>">Back to Dashboard</a>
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
