<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Database Connection Test — JobConnect</title>
    <link rel="stylesheet" href="<c:url value='/assets/css/style.css'/>">
</head>
<body>
    <header class="navbar">
        <div class="nav-container">
            <a class="brand" href="<c:url value='/'/>">Job<span>Connect</span></a>
            <nav class="nav-links">
                <a href="<c:url value='/'/>">Home</a>
                <a href="<c:url value='/register'/>">Register</a>
                <a href="<c:url value='/verify-otp'/>">Verify OTP</a>
                <a href="<c:url value='/db-test'/>">DB Connection Test</a>
            </nav>
        </div>
    </header>

    <main class="container">
        <div class="card">
            <h1 style="margin-bottom: 1rem;">HikariCP &amp; MySQL 8 Connection Test</h1>

            <c:choose>
                <c:when test="${connected}">
                    <div class="status-box status-success">
                        Success! Connected to MySQL 8 via HikariCP using JDBC PreparedStatement.
                    </div>

                    <table class="detail-table">
                        <tr>
                            <th>Pool Name</th>
                            <td><c:out value="${poolName}"/></td>
                        </tr>
                        <tr>
                            <th>Active Database</th>
                            <td><c:out value="${databaseName}"/></td>
                        </tr>
                        <tr>
                            <th>MySQL Server Version</th>
                            <td><c:out value="${mysqlVersion}"/></td>
                        </tr>
                        <tr>
                            <th>Seeded Jobs Count</th>
                            <td><c:out value="${totalJobs}"/></td>
                        </tr>
                    </table>
                </c:when>
                <c:otherwise>
                    <div class="status-box status-error">
                        <c:out value="${errorMessage}"/>
                    </div>
                </c:otherwise>
            </c:choose>

            <div style="margin-top: 1.5rem;">
                <a class="btn btn-primary" href="<c:url value='/'/>">Back to Home</a>
            </div>
        </div>
    </main>
</body>
</html>
