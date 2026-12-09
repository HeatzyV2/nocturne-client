# Mettre le site sur nocturneclient.fr (version simple)

**L'idée :** ton nom de domaine est chez IONOS. Aujourd'hui, il envoie les visiteurs vers une page
d'attente IONOS. On va lui dire de les envoyer vers ton site GitHub.

Tu fais seulement **la partie IONOS**. Le reste est fait côté GitHub (par Claude ou par toi, étape 5).

---

## Étape 1 : ouvrir la page DNS

1. Va sur **https://my.ionos.fr** et connecte-toi.
2. Clique **Domaines & SSL**.
3. Sur la ligne **nocturneclient.fr**, clique la petite roue ⚙ à droite, puis **DNS**.

Tu vois alors un tableau d'enregistrements : chaque ligne a un **Type** (A, AAAA, MX, TXT…),
un **Nom d'hôte** et une **Valeur**.

## Étape 2 : supprimer 2 lignes

Supprime avec la corbeille 🗑 **seulement** ces deux lignes :

- la ligne de type **A** avec la valeur `217.160.0.46`
- la ligne de type **AAAA** avec la valeur `2001:8d8:100f:f000::200`

⚠️ Ne supprime **rien d'autre**. Les lignes **MX** et **TXT** servent aux e-mails.

> Si IONOS refuse la suppression : retourne dans **Domaines & SSL**, clique ⚙ → **Modifier la destination**,
> choisis **Utilisation personnalisée** (ou « Aucune »), puis recommence l'étape 2.

## Étape 3 : ajouter 5 lignes

Clique **Ajouter un enregistrement**, choisis le type, remplis, puis valide. Recommence pour chaque ligne :

| N° | Type | Nom d'hôte | Valeur |
|---|---|---|---|
| 1 | **A** | `@` | `185.199.108.153` |
| 2 | **A** | `@` | `185.199.109.153` |
| 3 | **A** | `@` | `185.199.110.153` |
| 4 | **A** | `@` | `185.199.111.153` |
| 5 | **CNAME** | `www` | `heatzyv2.github.io` |

- `@` veut dire « le domaine lui-même » (`nocturneclient.fr`).
- Laisse le **TTL** tel qu'il est.
- Si IONOS te propose une redirection ou une page de parking, refuse.

C'est tout pour IONOS.

## Étape 4 : attendre et vérifier

Attends environ **30 minutes**. Ensuite, colle cette commande dans PowerShell :

```powershell
Resolve-DnsName nocturneclient.fr -Type A -Server 1.1.1.1
```

- ✅ Tu vois des adresses qui commencent par **185.199.** : c'est bon, passe à l'étape 5.
- ❌ Tu vois encore **217.160.0.46** : attends encore un peu, ou vérifie l'étape 2.

## Étape 5 : brancher le domaine côté GitHub

**Option facile :** dis à Claude « DNS fait », il s'en occupe.

**Pour le faire toi-même :**

1. Va sur https://github.com/HeatzyV2/nocturne-client/settings/pages
2. Dans **Custom domain**, écris `nocturneclient.fr`, puis **Save**.
3. Attends que GitHub affiche **DNS check successful** en vert.
4. Dans l'heure qui suit, coche **Enforce HTTPS** dès que la case devient cliquable.

Ensuite, **https://nocturneclient.fr** affiche le site, et **www.nocturneclient.fr** redirige dessus.

---

### Bonus (facultatif)

- Pour l'**IPv6**, ajoute 4 lignes **AAAA** avec le nom `@` et ces valeurs :
  - `2606:50c0:8000::153`
  - `2606:50c0:8001::153`
  - `2606:50c0:8002::153`
  - `2606:50c0:8003::153`
- Pour **protéger le domaine** : sur https://github.com/settings/pages, clique **Add a domain**. GitHub donne
  une ligne **TXT** à ajouter chez IONOS ; ajoute-la, puis clique **Verify**.
- **Plus tard, pour le backend :** ajoute une ligne **A** avec le nom `api` et l'adresse IP de ton serveur.
