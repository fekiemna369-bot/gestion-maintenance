<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <script defer src="${pageContext.request.contextPath}/js/interface.js"></script>
    <title>Mon profil</title>
</head>
<body>
<%@ include file="navigation.jspf" %>
<main class="page-simple panneau">
    <div class="surtitre">Espace personnel</div>
    <h1>Mon profil</h1>

    <dl>
        <dt>Nom</dt>
        <dd><%= session.getAttribute("nom") %></dd>
        <dt>Prénom</dt>
        <dd><%= session.getAttribute("prenom") %></dd>
        <dt>Email</dt>
        <dd><%= session.getAttribute("email") %></dd>
        <dt>Rôle</dt>
        <dd><%= session.getAttribute("role") %></dd>
    </dl>

</main>
</body>
</html>
