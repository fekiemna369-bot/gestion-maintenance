<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ page import="maintenance.utilisateur.model.User" %>
<%!
    private String escapeHtml(Object value) {
        if (value == null) return "";
        return value.toString().replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    private String roleLabel(String role) {
        if ("maintenance_manager".equalsIgnoreCase(role)) return "Responsable";
        if ("requester".equalsIgnoreCase(role)) return "Demandeur";
        if ("technician".equalsIgnoreCase(role)) return "Technicien";
        return role;
    }
%>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <script src="<%= request.getContextPath() %>/js/theme.js"></script>
    <link rel="stylesheet" href="<%= request.getContextPath() %>/css/style.css?v=coherent-2">
    <title>Gestion des utilisateurs · GMAO</title>
</head>
<body>
<header class="barre">
    <div class="barre-contenu">
        <a class="logo" href="<%= request.getContextPath() %>/demandes.html">GMAO<span>.</span></a>
        <nav class="nav" aria-label="Navigation principale">
            <a href="<%= request.getContextPath() %>/demandes.html">Demandes</a>
            <a href="<%= request.getContextPath() %>/app/admin/equipements.html">Équipements</a>
            <a href="<%= request.getContextPath() %>/app/admin/techniciens.html">Techniciens</a>
            <a href="<%= request.getContextPath() %>/app/admin/planning.html">Planning</a>
            <a href="<%= request.getContextPath() %>/app/admin/dashboard.html">Statistiques</a>
            <a href="<%= request.getContextPath() %>/app/admin/optimisation.html">Optimisation</a>
            <a href="<%= request.getContextPath() %>/app/admin/journal.html">Journal</a>
            <a class="actif" aria-current="page" href="<%= request.getContextPath() %>/app/admin/utilisateurs">Utilisateurs</a>
            <a href="<%= request.getContextPath() %>/app/profil">Mon profil</a>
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
            <div class="surtitre">Administration</div>
            <h1>Gestion des utilisateurs</h1>
            <p>Créez des comptes et consultez les rôles de l’application.</p>
        </div>
    </div>

    <section class="panneau" aria-labelledby="creation-utilisateur-titre">
        <h2 id="creation-utilisateur-titre">Créer un utilisateur</h2>
        <% if (request.getAttribute("error") != null) { %>
            <p class="message message-erreur" role="alert"><%= escapeHtml(request.getAttribute("error")) %></p>
        <% } %>
        <form class="formulaire" method="post" action="<%= response.encodeURL(request.getContextPath() + "/app/admin/utilisateurs") %>">
            <div class="champs">
                <div class="champ"><label for="nom">Nom</label><input id="nom" name="nom" maxlength="100" required></div>
                <div class="champ"><label for="prenom">Prénom</label><input id="prenom" name="prenom" maxlength="100" required></div>
                <div class="champ"><label for="email">Adresse e-mail</label><input id="email" name="email" type="email" maxlength="255" required></div>
                <div class="champ"><label for="password">Mot de passe</label><input id="password" name="password" type="password" minlength="10" required autocomplete="new-password"></div>
                <div class="champ"><label for="role">Rôle</label><select id="role" name="role" required>
                    <option value="requester">Demandeur</option>
                    <option value="technician">Technicien</option>
                    <option value="maintenance_manager">Responsable maintenance</option>
                </select></div>
            </div>
            <button class="btn" type="submit">Créer l’utilisateur</button>
        </form>
    </section>

    <section aria-labelledby="utilisateurs-existants-titre">
        <h2 id="utilisateurs-existants-titre">Utilisateurs existants</h2>
        <div class="tableau-conteneur">
            <table>
                <thead><tr><th>Nom</th><th>Prénom</th><th>Email</th><th>Rôle</th><th>Actif</th></tr></thead>
                <tbody>
                <% for (User user : (java.util.List<User>) request.getAttribute("users")) { %>
                    <tr>
                        <td><%= escapeHtml(user.getNom()) %></td>
                        <td><%= escapeHtml(user.getPrenom()) %></td>
                        <td><%= escapeHtml(user.getEmail()) %></td>
                        <td><%= escapeHtml(roleLabel(user.getRole())) %></td>
                        <td><%= user.isActif() ? "Oui" : "Non" %></td>
                    </tr>
                <% } %>
                </tbody>
            </table>
        </div>
    </section>
</main>
</body>
</html>
