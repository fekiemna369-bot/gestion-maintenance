<%@ page language="java" contentType="text/html; charset=UTF-8"
    pageEncoding="UTF-8"%>
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <script src="<%= request.getContextPath() %>/js/theme.js"></script>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css?v=coherent-2">
    <title>Connexion</title>
</head>
<body>
<header class="barre">
    <div class="barre-contenu">
        <a class="logo" href="<%= request.getContextPath() %>/login" aria-label="GMAO, page de connexion">GMAO<span>.</span></a>
        <button class="btn btn-secondaire theme-toggle" type="button" data-theme-toggle>Mode clair</button>
    </div>
</header>
<main>
    <h1>Connexion</h1>
    <form method="post" action="<%= request.getContextPath() %>/login">
        <label class="login-label" for="email">Adresse e-mail</label>
        <input class="login-saisie-centree" id="email" name="email" type="email" required autocomplete="username">
        <p class="login-role" id="login-role" aria-live="polite" hidden></p>

        <label class="login-label" for="password">Mot de passe</label>
        <input class="login-saisie-centree" id="password" name="password" type="password" required autocomplete="current-password">
        <% if (request.getAttribute("error") != null) { %>
            <p class="login-erreur" role="alert"><%= request.getAttribute("error") %></p>
        <% } %>

        <button class="login-bouton-centre" type="submit">Se connecter</button>
    </form>
</main>
<script>
    (() => {
        const emailInput = document.getElementById('email');
        const roleOutput = document.getElementById('login-role');
        const lookupUrl = '<%= request.getContextPath() %>/login/role';
        let timer;
        let controller;

        emailInput.addEventListener('input', () => {
            clearTimeout(timer);
            if (controller) controller.abort();
            roleOutput.hidden = true;
            roleOutput.textContent = '';

            if (!emailInput.value.trim() || !emailInput.checkValidity()) return;
            timer = setTimeout(async () => {
                controller = new AbortController();
                try {
                    const response = await fetch(lookupUrl, {
                        method: 'POST',
                        headers: { 'Content-Type': 'application/x-www-form-urlencoded;charset=UTF-8' },
                        body: new URLSearchParams({ email: emailInput.value.trim() }),
                        signal: controller.signal
                    });
                    if (!response.ok || response.status === 204) return;
                    const role = (await response.text()).trim();
                    if (role) {
                        roleOutput.textContent = 'Rôle : ' + role;
                        roleOutput.hidden = false;
                    }
                } catch (error) {
                    if (error.name !== 'AbortError') console.error('Role lookup failed', error);
                }
            }, 300);
        });
    })();
</script>
</body>
</html>
