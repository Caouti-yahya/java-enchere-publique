# Création de l'utilisateur 'user'

## ✅ Utilisateur créé avec succès !

**Identifiants de connexion :**
- **Email :** `user@example.com`
- **Mot de passe :** `user123`

## Vérification

Pour vérifier que l'utilisateur existe, exécutez :

```bash
docker exec -it javafx-postgres psql -U postgres -d authdb -c "SELECT id, name, email FROM users WHERE email = 'user@example.com';"
```

## Connexion

Vous pouvez maintenant vous connecter à l'application JavaFX avec ces identifiants.

## Note

Le wallet sera créé automatiquement lors de la première connexion de l'utilisateur grâce à la méthode `getOrCreateWallet()` dans `WalletService`.

## Alternative : Créer via l'interface graphique

Si vous préférez créer l'utilisateur via l'interface :

1. Lancez l'application JavaFX
2. Cliquez sur "S'inscrire"
3. Remplissez :
   - **Nom :** user
   - **Email :** user@example.com
   - **Mot de passe :** user123
   - **Confirmation :** user123

