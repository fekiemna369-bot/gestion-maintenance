<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%!
    private String escapeHtml(Object value) {
        if (value == null) return "";
        return value.toString().replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }
%>
<%
    String role = String.valueOf(session.getAttribute("role"));
    boolean responsable = "maintenance_manager".equalsIgnoreCase(role);
    Object nom = request.getAttribute("nom") != null ? request.getAttribute("nom") : session.getAttribute("nom");
    Object prenom = request.getAttribute("prenom") != null ? request.getAttribute("prenom") : session.getAttribute("prenom");
    Object email = request.getAttribute("email") != null ? request.getAttribute("email") : session.getAttribute("email");
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <script src="<%= request.getContextPath() %>/js/theme.js"></script>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css?v=coherent-2">
    <title>Modifier mon profil · GMAO</title>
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
            <h1>Modifier mon profil</h1>
            <p>Mettez à jour les informations associées à votre compte.</p>
        </div>
    </div>

    <section class="panneau profil-panneau" aria-labelledby="profil-modification-titre">
        <h2 id="profil-modification-titre">Informations du compte</h2>
        <% if (request.getAttribute("error") != null) { %>
            <p class="message message-erreur" role="alert"><%= escapeHtml(request.getAttribute("error")) %></p>
        <% } %>
        <form class="formulaire profil-formulaire" method="post" action="<%= request.getContextPath() %>/app/profil/modifier">
            <div class="champ">
                <label for="nom">Nom</label>
                <input id="nom" name="nom" type="text" maxlength="100" required value="<%= escapeHtml(nom) %>">
            </div>
            <div class="champ">
                <label for="prenom">Prénom</label>
                <input id="prenom" name="prenom" type="text" maxlength="100" required value="<%= escapeHtml(prenom) %>">
            </div>
            <div class="champ">
                <label for="email">Adresse e-mail</label>
                <input id="email" name="email" type="email" maxlength="255" required value="<%= escapeHtml(email) %>">
            </div>
            <div class="ligne">
                <button class="btn" type="submit">Enregistrer les modifications</button>
                <a class="btn btn-secondaire" href="<%= request.getContextPath() %>/app/profil">Annuler</a>
            </div>
        </form>
    </section>
</main>
</body>
</html>
