<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<header class="navbar">
    <div class="nav-container">
        <a class="brand" href="<c:url value='/'/>">Job<span>Connect</span></a>
        <nav class="nav-links">
            <a href="<c:url value='/'/>">Home</a>
            <c:choose>
                <c:when test="${not empty sessionScope.currentUser}">
                    <a href="<c:url value='/dashboard'/>">Dashboard</a>
                    <span class="role-pill"><c:out value="${sessionScope.currentUser.role}"/></span>
                    <span><c:out value="${sessionScope.currentUser.fullName}"/></span>
                    <form class="nav-logout-form" method="post" action="<c:url value='/logout'/>">
                        <input type="hidden" name="_csrf" value="<c:out value='${csrfToken}'/>">
                        <button type="submit" class="btn-nav-logout">Logout</button>
                    </form>
                </c:when>
                <c:otherwise>
                    <a href="<c:url value='/login'/>">Login</a>
                    <a href="<c:url value='/register'/>">Register</a>
                    <a href="<c:url value='/verify-otp'/>">Verify OTP</a>
                </c:otherwise>
            </c:choose>
            <a href="<c:url value='/db-test'/>">DB Test</a>
        </nav>
    </div>
</header>
