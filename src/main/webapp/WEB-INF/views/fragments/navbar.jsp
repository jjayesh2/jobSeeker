<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<header class="navbar">
    <div class="nav-container">
        <a class="brand" href="<c:url value='/'/>">Job<span>Connect</span></a>
        <nav class="nav-links">
            <a href="<c:url value='/jobs'/>">Browse Jobs</a>
            <c:choose>
                <c:when test="${not empty sessionScope.currentUser}">
                    <a href="<c:url value='/dashboard'/>">Dashboard</a>
                    <c:if test="${sessionScope.currentUser.role == 'JOB_SEEKER'}">
                        <a href="<c:url value='/seeker/profile'/>">Profile &amp; Resume</a>
                        <a href="<c:url value='/seeker/applications'/>">My Applications</a>
                    </c:if>
                    <c:if test="${sessionScope.currentUser.role == 'RECRUITER'}">
                        <a href="<c:url value='/recruiter/jobs/new'/>">Post Job</a>
                        <a href="<c:url value='/recruiter/jobs'/>">My Jobs</a>
                        <a href="<c:url value='/recruiter/applicants'/>">Applicants</a>
                        <a href="<c:url value='/recruiter/company'/>">Company</a>
                    </c:if>
                    <span class="role-pill"><c:out value="${sessionScope.currentUser.role}"/></span>
                    <span class="nav-user-name"><c:out value="${sessionScope.currentUser.fullName}"/></span>
                    <form class="nav-logout-form" method="post" action="<c:url value='/logout'/>">
                        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                        <button type="submit" class="btn-nav-logout">Logout</button>
                    </form>
                </c:when>
                <c:otherwise>
                    <a href="<c:url value='/login'/>">Login</a>
                    <a href="<c:url value='/register'/>">Register</a>
                </c:otherwise>
            </c:choose>
        </nav>
    </div>
</header>
