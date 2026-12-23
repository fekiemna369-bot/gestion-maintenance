<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <script defer src="${pageContext.request.contextPath}/js/interface.js"></script>
    <title>Connexion</title>
</head>
<body class="ecran-simple">
<main class="panneau">
    <div class="surtitre">Gestion de maintenance</div>
    <h1>Connexion</h1>
    <p class="aide">Accédez à votre espace de maintenance.</p>
    <% if (request.getAttribute("error") != null) { %>
        <p class="message message-erreur" role="alert"><%= request.getAttribute("error") %></p>
    <% } %>
    <form class="formulaire" method="post" action="<%= request.getContextPath() %>/login">
        <label for="email">Email</label>
        <input id="email" name="email" type="email" required autocomplete="username">

        <label for="password">Mot de passe</label>
        <input id="password" name="password" type="password" required autocomplete="current-password">

        <button class="btn" type="submit">Se connecter</button>
    </form>
</main>
</body>
</html>