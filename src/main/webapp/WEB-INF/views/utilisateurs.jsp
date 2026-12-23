<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<%@ page import="maintenance.utilisateur.model.User" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <script defer src="${pageContext.request.contextPath}/js/interface.js"></script>
    <title>Gestion des utilisateurs</title>
</head>
<body>
<% request.setAttribute("gmaoPage", "utilisateurs"); %>
<%@ include file="navigation.jspf" %>
<main class="page-simple">
    <div class="surtitre">Gestion de maintenance</div>
    <h1>Gestion des utilisateurs</h1>
    <% if (request.getAttribute("error") != null) { %>
        <p class="message message-erreur" role="alert"><%= request.getAttribute("error") %></p>
    <% } %>
    <form class="formulaire panneau" method="post" action="<%= response.encodeURL(request.getContextPath() + "/app/admin/utilisateurs") %>">
        <label for="nom">Nom</label>
        <input id="nom" name="nom" required>
        <label for="prenom">Prénom</label>
        <input id="prenom" name="prenom" required>
        <label for="email">Email</label>
        <input id="email" name="email" type="email" required>
        <label for="password">Mot de passe</label>
        <input id="password" name="password" type="password" minlength="10" required>
        <label for="role">Rôle</label>
        <select id="role" name="role" required>
            <option value="requester">Demandeur</option>
            <option value="technician">Technicien</option>
            <option value="maintenance_manager">Responsable maintenance</option>
        </select>
        <button class="btn" type="submit">Créer l'utilisateur</button>
    </form>

    <h2>Utilisateurs existants</h2>
    <div class="tableau-conteneur"><table>
        <thead>
            <tr><th>Nom</th><th>Prénom</th><th>Email</th><th>Rôle</th><th>Actif</th></tr>
        </thead>
        <tbody>
        <% for (User user : (java.util.List<User>) request.getAttribute("users")) { %>
            <tr>
                <td><%= user.getNom() %></td>
                <td><%= user.getPrenom() %></td>
                <td><%= user.getEmail() %></td>
                <td><%= user.getRole() %></td>
                <td><%= user.isActif() ? "Oui" : "Non" %></td>
            </tr>
        <% } %>
        </tbody>
    </table></div>
</main>
</body>
</html>