<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html>
<head>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
    <meta charset="UTF-8">
    <title>Mon profil</title>
</head>
<body>
<main>
    <h1>Mon profil</h1>
    <nav class="ligne">
      <a class="btn" href="<%= request.getContextPath() %>/demandes.html">Demandes</a>
      <% if ("MAINTENANCE_MANAGER".equalsIgnoreCase(String.valueOf(session.getAttribute("role")))) { %>
      <a class="btn btn-secondaire" href="<%= request.getContextPath() %>/app/admin/equipements.html">Équipements</a>
      <a class="btn btn-secondaire" href="<%= request.getContextPath() %>/app/admin/techniciens.html">Techniciens</a>
      <a class="btn btn-secondaire" href="<%= request.getContextPath() %>/app/admin/optimisation.html">Optimisation</a>
      <a class="btn btn-secondaire" href="<%= request.getContextPath() %>/app/admin/planning.html">Planning</a>
      <a class="btn btn-secondaire" href="<%= request.getContextPath() %>/app/admin/dashboard.html">Statistiques</a>
      <a class="btn btn-secondaire" href="<%= request.getContextPath() %>/app/admin/journal.html">Journal</a>
      <a class="btn btn-secondaire" href="<%= request.getContextPath() %>/app/admin/utilisateurs">Utilisateurs</a>
      <% } %>
    </nav>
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
    <form method="post" action="<%= request.getContextPath() %>/logout">
        <button type="submit">Se déconnecter</button>
    </form>
</main>
</body>
</html>
