<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Job Seeker Dashboard — JobConnect</title>
    <link rel="stylesheet" href="<c:url value='/assets/css/style.css'/>">
</head>
<body>
    <jsp:include page="/WEB-INF/views/fragments/navbar.jsp"/>

    <main class="container">
        <div class="card">
            <span class="role-pill">JOB_SEEKER</span>
            <h1 style="margin-top: 0.75rem;">Welcome, <c:out value="${sessionScope.currentUser.fullName}"/></h1>
            <p class="section-subtitle" style="margin-top: 0.4rem;">
                Signed in as <c:out value="${sessionScope.currentUser.email}"/>.
                Job search, profile editing, applications, and PDF resume upload will be added in upcoming steps.
            </p>
        </div>
    </main>
</body>
</html>
