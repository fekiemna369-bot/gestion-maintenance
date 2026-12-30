<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%
    String role = String.valueOf(session.getAttribute("role"));
    boolean responsable = "maintenance_manager".equalsIgnoreCase(role)
            || "MAINTENANCE_MANAGER".equalsIgnoreCase(role);
    String roleLabel = "Utilisateur";
    if ("maintenance_manager".equalsIgnoreCase(role)) roleLabel = "Responsable";
    else if ("requester".equalsIgnoreCase(role)) roleLabel = "Demandeur";
    else if ("technician".equalsIgnoreCase(role)) roleLabel = "Technicien";
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <script src="<%= request.getContextPath() %>/js/theme.js"></script>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css?v=coherent-2">
    <title>Mon profil · GMAO</title>
</head>
<body>
<header class="barre">
    <div class="barre-contenu">
        <a class="logo" href="<%= request.getContextPath() %>/demandes.html">GMAO<span>.</span></a>
        <nav class="nav" aria-label="Navigation principale">
            <a href="<%= request.getContextPath() %>/demandes.html">Demandes</a>
            <% if (responsable) { %>
                <a href="<%= request.getContextPath() %>/app/admin/equipements.html">Équipements</a>
                <a href="<%= request.getContextPath() %>/app/admin/techniciens.html">Techniciens</a>
                <a href="<%= request.getContextPath() %>/app/admin/planning.html">Planning</a>
                <a href="<%= request.getContextPath() %>/app/admin/dashboard.html">Statistiques</a>
                <a href="<%= request.getContextPath() %>/app/admin/optimisation.html">Optimisation</a>
                <a href="<%= request.getContextPath() %>/app/admin/journal.html">Journal</a>
                <a href="<%= request.getContextPath() %>/app/admin/utilisateurs">Utilisateurs</a>
            <% } %>
            <a class="actif" aria-current="page" href="<%= request.getContextPath() %>/app/profil">Mon profil</a>
        </nav>
        <button class="btn btn-secondaire theme-toggle" type="button" data-theme-toggle>Mode clair</button>
        <form method="post" action="<%= request.getContextPath() %>/logout">
            <button class="btn btn-secondaire deconnexion" type="submit">Déconnexion</button>
        </form>
    </div>
</header>

<main class="page">
    <div class="entete-page">
        <div>
            <div class="surtitre">Espace personnel</div>
            <h1>Mon profil</h1>
            <p>Consultez les informations associées à votre compte.</p>
        </div>
    </div>

    <section class="panneau profil-panneau" aria-labelledby="profil-informations-titre">
        <% if ("1".equals(request.getParameter("updated"))) { %>
            <p class="message message-succes" role="status">Votre profil a été modifié.</p>
        <% } %>
        <h2 id="profil-informations-titre">Informations du compte</h2>
        <dl class="profil-informations">
            <dt>Nom</dt>
            <dd><%= session.getAttribute("nom") %></dd>
            <dt>Prénom</dt>
            <dd><%= session.getAttribute("prenom") %></dd>
            <dt>Email</dt>
            <dd><%= session.getAttribute("email") %></dd>
            <dt>Rôle</dt>
            <dd><span class="etiquette"><%= roleLabel %></span></dd>
        </dl>
        <a class="btn profil-modifier" href="<%= request.getContextPath() %>/app/profil/modifier">Modifier mon profil</a>
    </section>
</main>
</body>
</html>
