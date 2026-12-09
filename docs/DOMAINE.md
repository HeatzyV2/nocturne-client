# Brancher nocturneclient.fr sur le site GitHub Pages

Le site est publié sur https://heatzyv2.github.io/nocturne-client/ à chaque push qui modifie `website/`.
Ce guide le met sur **https://nocturneclient.fr**, avec **www.nocturneclient.fr** qui redirige.

Ton domaine est chez **IONOS** : ses serveurs DNS sont `ns1107.ui-dns.org`, `ns1024.ui-dns.biz`, etc.
Pour l'instant, `nocturneclient.fr` pointe vers la page de parking d'IONOS (`217.160.0.46`) et
`www` n'existe pas.

Compte 10 minutes de manipulation, puis entre 10 minutes et quelques heures de propagation DNS.

---

## Étape 1 : vérifier le domaine sur GitHub (recommandé)

Cette étape empêche quelqu'un d'autre d'utiliser ton domaine sur son propre site GitHub Pages.

1. Sur GitHub, ouvre ta photo de profil → **Settings** → **Pages** (menu de gauche, section *Code, planning, and automation*).
   Lien direct : https://github.com/settings/pages
2. Clique **Add a domain**, tape `nocturneclient.fr`, puis **Add domain**.
3. GitHub affiche un enregistrement **TXT** à créer, du genre :
   - Nom : `_github-pages-challenge-HeatzyV2`
   - Valeur : une suite de caractères, par exemple `a1b2c3d4e5…`

   Laisse cette page ouverte : la valeur te servira à l'étape 2.

## Étape 2 : modifier le DNS chez IONOS

1. Connecte-toi sur https://my.ionos.fr → **Domaines & SSL**.
2. Sur la ligne `nocturneclient.fr`, clique l'engrenage ⚙ → **DNS**.

### 2a. Supprimer ce qui pointe vers le parking IONOS

Supprime (icône corbeille) uniquement ces deux enregistrements :

| Type | Nom d'hôte | Valeur actuelle |
|---|---|---|
| A | `@` | `217.160.0.46` |
| AAAA | `@` | `2001:8d8:100f:f000::200` |

> Si IONOS refuse de les supprimer parce que le domaine est relié à un produit (page de parking, site IONOS) :
> **Domaines & SSL** → ⚙ → **Modifier la destination** → choisis **Aucune destination / Utilisation personnalisée**,
> puis reviens à l'écran DNS.

**Ne touche pas** aux enregistrements **MX** ni au **TXT** `v=spf1 include:_spf-eu.ionos.com ~all` : ils servent aux e-mails.

### 2b. Ajouter les enregistrements GitHub Pages

Clique **Ajouter un enregistrement** pour chaque ligne ci-dessous. Garde le TTL par défaut (1 heure).

| Type | Nom d'hôte | Pointe vers / Valeur |
|---|---|---|
| A | `@` | `185.199.108.153` |
| A | `@` | `185.199.109.153` |
| A | `@` | `185.199.110.153` |
| A | `@` | `185.199.111.153` |
| AAAA | `@` | `2606:50c0:8000::153` |
| AAAA | `@` | `2606:50c0:8001::153` |
| AAAA | `@` | `2606:50c0:8002::153` |
| AAAA | `@` | `2606:50c0:8003::153` |
| CNAME | `www` | `heatzyv2.github.io` |
| TXT | `_github-pages-challenge-HeatzyV2` | *la valeur donnée par GitHub à l'étape 1* |

Points d'attention :

- Pour le CNAME, écris bien `heatzyv2.github.io`, **sans** `/nocturne-client` et sans `https://`.
- Si IONOS ajoute tout seul `.nocturneclient.fr` au nom d'hôte, tape seulement `www` ou
  `_github-pages-challenge-HeatzyV2`, pas le nom complet.
- Si IONOS propose d'activer une **redirection** ou une **page de parking** pour `www`, refuse.

## Étape 3 : vérifier que le DNS est à jour

Attends 10 à 30 minutes, puis lance dans PowerShell :

```powershell
Resolve-DnsName nocturneclient.fr -Type A -Server 1.1.1.1
```

```powershell
Resolve-DnsName www.nocturneclient.fr -Server 1.1.1.1
```

Résultat attendu :

- La première commande renvoie les quatre adresses `185.199.10x.153`, et plus `217.160.0.46`.
- La deuxième montre `www.nocturneclient.fr` → `heatzyv2.github.io`.

Tu peux ensuite retourner sur https://github.com/settings/pages et cliquer **Verify** à côté de `nocturneclient.fr`.

## Étape 4 : brancher le domaine sur le site

1. Ouvre https://github.com/HeatzyV2/nocturne-client/settings/pages
2. Dans **Custom domain**, tape `nocturneclient.fr`, puis **Save**.
3. GitHub lance un **DNS check**. Attends le message vert *DNS check successful*.
4. GitHub demande ensuite un certificat HTTPS gratuit (Let's Encrypt). Cela prend entre 15 minutes et 1 heure.
   Dès que la case est cliquable, coche **Enforce HTTPS**.

Une fois terminé :

- https://nocturneclient.fr affiche le site.
- https://www.nocturneclient.fr redirige vers `nocturneclient.fr`.
- L'ancienne adresse `heatzyv2.github.io/nocturne-client` redirige aussi.

## En cas de problème

| Symptôme | Cause et solution |
|---|---|
| La page de parking IONOS s'affiche toujours | L'ancien A `217.160.0.46` existe encore, ou le cache DNS n'a pas expiré. Revérifie l'étape 2a et attends. Lance aussi `ipconfig /flushdns`. |
| *DNS check unsuccessful* sur GitHub | Il manque un enregistrement A, ou le CNAME `www` a une faute. Compare avec le tableau de l'étape 2b. |
| *Enforce HTTPS* reste grisé | Le certificat est en cours de création. Attends jusqu'à 1 heure. Si ça bloque, vide le champ Custom domain, enregistre, puis remets `nocturneclient.fr`. |
| Erreur 404 GitHub sur `nocturneclient.fr` | Le Custom domain n'est pas renseigné dans les réglages Pages du dépôt (étape 4). |
| Les e-mails `@nocturneclient.fr` ne marchent plus | Un MX ou le TXT SPF a été supprimé par erreur. Recrée-les avec les valeurs fournies par IONOS. |

## Plus tard : le backend sur api.nocturneclient.fr

Quand le backend Nocturne sera hébergé, ajoute chez IONOS :

| Type | Nom d'hôte | Valeur |
|---|---|---|
| A | `api` | l'adresse IP de ton serveur |

Ensuite :

- Suis `launcher/backend/README.md`, partie déploiement avec Caddy, pour le HTTPS.
- Build le launcher avec `SWIFT_BACKEND_URL=https://api.nocturneclient.fr`.

Le site sur `nocturneclient.fr` n'est pas affecté par ce changement.
